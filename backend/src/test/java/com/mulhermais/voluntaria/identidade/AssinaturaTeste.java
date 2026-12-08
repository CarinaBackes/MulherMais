package com.mulhermais.voluntaria.identidade;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Autoridade certificadora de TESTE: emite certificados de pessoa física e assina PDFs no
 * padrão PAdES, como o assinador do gov.br. Só existe nos testes.
 */
public final class AssinaturaTeste {

    private static final AtomicLong SERIAL = new AtomicLong(System.currentTimeMillis());

    private final KeyPair chaveRaiz;
    private final X509Certificate raiz;

    public AssinaturaTeste(String nomeRaiz) {
        try {
            chaveRaiz = novaChave();
            JcaX509v3CertificateBuilder b = new JcaX509v3CertificateBuilder(cn(nomeRaiz),
                    BigInteger.valueOf(SERIAL.incrementAndGet()), Date.from(Instant.now().minus(1, ChronoUnit.DAYS)),
                    Date.from(Instant.now().plus(365, ChronoUnit.DAYS)), cn(nomeRaiz),
                    chaveRaiz.getPublic());
            b.addExtension(Extension.basicConstraints, true, new BasicConstraints(true));
            b.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.keyCertSign | KeyUsage.cRLSign));
            raiz = converter(b.build(new JcaContentSignerBuilder("SHA256withRSA").build(chaveRaiz.getPrivate())));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public X509Certificate raiz() {
        return raiz;
    }

    public String raizPem() {
        try {
            return "-----BEGIN CERTIFICATE-----\n"
                    + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(raiz.getEncoded())
                    + "\n-----END CERTIFICATE-----\n";
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Assina o PDF com um certificado emitido para {@code cn} (ex.: "MARIA DA SILVA:12345678900"). */
    public byte[] assinar(byte[] pdf, String cn) {
        try {
            KeyPair chave = novaChave();
            JcaX509v3CertificateBuilder b = new JcaX509v3CertificateBuilder(raiz,
                    BigInteger.valueOf(SERIAL.incrementAndGet()), Date.from(Instant.now().minus(1, ChronoUnit.DAYS)),
                    Date.from(Instant.now().plus(30, ChronoUnit.DAYS)), cn(cn), chave.getPublic());
            b.addExtension(Extension.basicConstraints, false, new BasicConstraints(false));
            b.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.digitalSignature | KeyUsage.nonRepudiation));
            X509Certificate cert = converter(b.build(new JcaContentSignerBuilder("SHA256withRSA")
                    .build(chaveRaiz.getPrivate())));
            return assinarCom(pdf, cert, chave.getPrivate());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] assinarCom(byte[] pdf, X509Certificate cert, PrivateKey chave) throws Exception {
        try (PDDocument doc = Loader.loadPDF(pdf); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDSignature sig = new PDSignature();
            sig.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            sig.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            sig.setSignDate(Calendar.getInstance());
            doc.addSignature(sig, conteudo -> {
                try {
                    byte[] dados = conteudo.readAllBytes();
                    CMSSignedDataGenerator gen = new CMSSignedDataGenerator();
                    gen.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(
                            new JcaDigestCalculatorProviderBuilder().build())
                            .build(new JcaContentSignerBuilder("SHA256withRSA").build(chave), cert));
                    gen.addCertificates(new JcaCertStore(List.of(cert)));
                    return gen.generate(new CMSProcessableByteArray(dados), false).getEncoded();
                } catch (Exception e) {
                    throw new java.io.IOException(e);
                }
            });
            doc.saveIncremental(out);
            return out.toByteArray();
        }
    }

    private static X500Name cn(String valor) {
        return new org.bouncycastle.asn1.x500.X500NameBuilder(org.bouncycastle.asn1.x500.style.BCStyle.INSTANCE)
                .addRDN(org.bouncycastle.asn1.x500.style.BCStyle.CN, valor).build();
    }

    private static KeyPair novaChave() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        return g.generateKeyPair();
    }

    private static X509Certificate converter(org.bouncycastle.cert.X509CertificateHolder h) throws Exception {
        return new JcaX509CertificateConverter().getCertificate(h);
    }
}
