package com.mulhermais.voluntaria.identidade;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.text.PDFTextStripper;
import org.bouncycastle.asn1.ASN1Encodable;
import org.bouncycastle.asn1.ASN1InputStream;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.cms.ContentInfo;
import org.bouncycastle.asn1.ASN1String;
import org.bouncycastle.asn1.cms.Attribute;
import org.bouncycastle.asn1.cms.AttributeTable;
import org.bouncycastle.asn1.cms.CMSAttributes;
import org.bouncycastle.asn1.cms.Time;
import org.bouncycastle.asn1.x500.RDN;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.bouncycastle.asn1.x500.style.IETFUtils;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.operator.OperatorCreationException;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.cert.CertPathBuilder;
import java.security.cert.CertPathBuilderException;
import java.security.cert.CertStore;
import java.security.cert.CollectionCertStoreParameters;
import java.security.cert.PKIXBuilderParameters;
import java.security.cert.TrustAnchor;
import java.security.cert.X509CertSelector;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Confere um PDF assinado digitalmente (padrão PAdES, como o assinador do gov.br gera):
 *
 * <ol>
 *   <li>o arquivo tem uma assinatura que cobre o documento inteiro (nada foi acrescentado depois);</li>
 *   <li>a assinatura é matematicamente válida (o conteúdo não foi alterado);</li>
 *   <li>o certificado foi emitido por uma autoridade confiável (gov.br; opcionalmente ICP-Brasil)
 *       e estava válido na data da assinatura;</li>
 *   <li>o texto do documento contém o código do termo deste cadastro.</li>
 * </ol>
 *
 * <p>Devolve o nome de quem assinou, lido do certificado, para comparar com o cadastro.
 * Não consulta listas de revogação (exigiria acesso à rede das autoridades certificadoras).</p>
 */
public class VerificacaoAssinaturaPdf {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(VerificacaoAssinaturaPdf.class);

    /** Resultado da conferência. Quando {@code valida} é false, {@code motivo} explica o problema. */
    public record Resultado(boolean valida, String nomeAssinante, String emissor, Instant dataAssinatura,
                            String motivo) {

        static Resultado invalida(String motivo) {
            return new Resultado(false, null, null, null, motivo);
        }
    }

    private static final Set<String> SUBFILTROS = Set.of("adbe.pkcs7.detached", "ETSI.CAdES.detached");

    private final Set<TrustAnchor> raizes;
    private final List<X509Certificate> intermediarios;

    public VerificacaoAssinaturaPdf(Set<TrustAnchor> raizes, List<X509Certificate> intermediarios) {
        this.raizes = raizes;
        this.intermediarios = intermediarios;
    }

    public Resultado verificar(byte[] pdf, String codigoTermo) {
        if (pdf == null || pdf.length < 5 || !new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
            return Resultado.invalida("O arquivo enviado não é um PDF.");
        }
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDSignature assinatura = assinaturaDoDocumentoInteiro(doc, pdf);
            if (assinatura == null) {
                return doc.getSignatureDictionaries().isEmpty()
                        ? Resultado.invalida("O PDF não tem assinatura digital. Assine o termo pelo gov.br e envie o arquivo assinado.")
                        : Resultado.invalida("O PDF foi alterado depois de assinado. Envie o arquivo exatamente como o assinador gerou.");
            }
            if (assinatura.getSubFilter() == null || !SUBFILTROS.contains(assinatura.getSubFilter())) {
                return Resultado.invalida("Tipo de assinatura digital não suportado (" + assinatura.getSubFilter() + ").");
            }

            // O campo /Contents vem completado com zeros depois da estrutura CMS: lê só o primeiro objeto.
            ASN1Primitive estrutura;
            try (ASN1InputStream in = new ASN1InputStream(assinatura.getContents(pdf))) {
                estrutura = in.readObject();
            }
            if (estrutura == null) {
                return Resultado.invalida("A assinatura digital do PDF está vazia.");
            }
            CMSSignedData cms = new CMSSignedData(new CMSProcessableByteArray(assinatura.getSignedContent(pdf)),
                    ContentInfo.getInstance(estrutura));
            Collection<SignerInformation> signatarios = cms.getSignerInfos().getSigners();
            if (signatarios.size() != 1) {
                return Resultado.invalida("A assinatura digital do PDF está em um formato inesperado.");
            }
            SignerInformation signatario = signatarios.iterator().next();
            @SuppressWarnings("unchecked")
            Collection<X509CertificateHolder> achados = cms.getCertificates().getMatches(signatario.getSID());
            if (achados.isEmpty()) {
                return Resultado.invalida("A assinatura não traz o certificado de quem assinou.");
            }
            JcaX509CertificateConverter conversor = new JcaX509CertificateConverter();
            X509Certificate certificado = conversor.getCertificate(achados.iterator().next());

            boolean integra;
            try {
                integra = signatario.verify(new JcaSimpleSignerInfoVerifierBuilder().build(certificado));
            } catch (CMSException e) {
                integra = false;
            }
            if (!integra) {
                return Resultado.invalida("A assinatura digital não confere: o documento foi alterado ou a assinatura está corrompida.");
            }

            Instant data = dataAssinatura(signatario);
            List<X509Certificate> cadeia = new ArrayList<>(intermediarios);
            for (Object h : cms.getCertificates().getMatches(null)) {
                cadeia.add(conversor.getCertificate((X509CertificateHolder) h));
            }
            if (!cadeiaConfiavel(certificado, cadeia, data)) {
                return Resultado.invalida("O certificado que assinou o termo não é do gov.br (nem de outra autoridade "
                        + "aceita) ou não estava válido na data da assinatura.");
            }

            String texto = new PDFTextStripper().getText(doc);
            if (codigoTermo == null || !semEspacos(texto).contains(semEspacos(codigoTermo))) {
                return Resultado.invalida("Este PDF não é o termo do seu cadastro. Baixe o termo na página do "
                        + "cadastro, assine esse arquivo e envie.");
            }

            String nome = nomeDoCertificado(certificado);
            if (nome == null || nome.isBlank()) {
                return Resultado.invalida("Não foi possível ler o nome de quem assinou no certificado.");
            }
            return new Resultado(true, nome, nomeDoCertificado(certificado.getIssuerX500Principal().getEncoded()),
                    data, null);
        } catch (IOException e) {
            return Resultado.invalida("Não foi possível ler o PDF. Envie o arquivo gerado pelo assinador.");
        } catch (CMSException | GeneralSecurityException | OperatorCreationException | RuntimeException e) {
            log.warn("Falha ao conferir PDF assinado: {}", e.toString());
            return Resultado.invalida("A assinatura digital do PDF não pôde ser conferida.");
        }
    }

    /**
     * A assinatura que vai até o fim do arquivo. Se depois dela houver qualquer coisa além de
     * espaços (outra revisão do PDF, texto acrescentado), o documento é considerado alterado.
     */
    private static PDSignature assinaturaDoDocumentoInteiro(PDDocument doc, byte[] pdf) throws IOException {
        for (PDSignature s : doc.getSignatureDictionaries()) {
            int[] faixa = s.getByteRange();
            if (faixa == null || faixa.length != 4 || faixa[0] != 0) {
                continue;
            }
            long fim = (long) faixa[2] + faixa[3];
            if (fim > pdf.length || fim < pdf.length - 64) {
                continue;
            }
            boolean resto = true;
            for (long i = fim; i < pdf.length; i++) {
                byte b = pdf[(int) i];
                if (b != '\n' && b != '\r' && b != ' ' && b != '\t' && b != 0) {
                    resto = false;
                    break;
                }
            }
            if (resto) {
                return s;
            }
        }
        return null;
    }

    private boolean cadeiaConfiavel(X509Certificate certificado, List<X509Certificate> cadeia, Instant data)
            throws GeneralSecurityException {
        if (raizes.isEmpty()) {
            return false;
        }
        X509CertSelector alvo = new X509CertSelector();
        alvo.setCertificate(certificado);
        PKIXBuilderParameters params = new PKIXBuilderParameters(raizes, alvo);
        params.addCertStore(CertStore.getInstance("Collection", new CollectionCertStoreParameters(cadeia)));
        params.setRevocationEnabled(false);
        params.setDate(Date.from(data));
        try {
            CertPathBuilder.getInstance("PKIX").build(params);
            return true;
        } catch (CertPathBuilderException e) {
            return false;
        }
    }

    private static Instant dataAssinatura(SignerInformation signatario) {
        AttributeTable atributos = signatario.getSignedAttributes();
        Attribute hora = atributos == null ? null : atributos.get(CMSAttributes.signingTime);
        if (hora != null && hora.getAttrValues().size() > 0) {
            ASN1Encodable valor = hora.getAttrValues().getObjectAt(0);
            return Time.getInstance(valor).getDate().toInstant();
        }
        return Instant.now();
    }

    static String nomeDoCertificado(X509Certificate certificado) {
        return nomeDoCertificado(certificado.getSubjectX500Principal().getEncoded());
    }

    /** CN do certificado. Nos certificados de pessoa física o CN pode vir como "NOME:CPF"; o CPF é descartado. */
    static String nomeDoCertificado(byte[] x500) {
        RDN[] cns = X500Name.getInstance(x500).getRDNs(BCStyle.CN);
        if (cns.length == 0) {
            return null;
        }
        ASN1Encodable valor = cns[0].getFirst().getValue();
        String cn = valor instanceof ASN1String texto ? texto.getString() : IETFUtils.valueToString(valor);
        int doisPontos = cn.indexOf(':');
        return (doisPontos > 0 ? cn.substring(0, doisPontos) : cn).trim();
    }

    private static String semEspacos(String s) {
        return s.replaceAll("\\s+", "").toUpperCase(java.util.Locale.ROOT);
    }
}
