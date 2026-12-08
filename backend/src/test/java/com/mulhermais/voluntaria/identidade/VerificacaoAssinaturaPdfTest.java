package com.mulhermais.voluntaria.identidade;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.security.cert.TrustAnchor;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VerificacaoAssinaturaPdfTest {

    private static final AssinaturaTeste AC = new AssinaturaTeste("AC Teste Mulher+");
    private static final String CODIGO = "MM-ABCD-2345";

    private final VerificacaoAssinaturaPdf verificador =
            new VerificacaoAssinaturaPdf(Set.of(new TrustAnchor(AC.raiz(), null)), List.of());

    private static byte[] termo(String codigo) {
        return TermoVoluntariadoPdf.gerar(new TermoVoluntariadoPdf.Dados("Maria Teste da Silva", "maria@teste.example",
                "Atendimento médico", "CRM", "123456", "RS", codigo, LocalDate.of(2026, 12, 8)));
    }

    @Test
    void termoAssinadoPorAutoridadeConfiavel() {
        byte[] assinado = AC.assinar(termo(CODIGO), "MARIA TESTE DA SILVA:12345678900");
        var r = verificador.verificar(assinado, CODIGO);
        assertThat(r.motivo()).isNull();
        assertThat(r.valida()).isTrue();
        assertThat(r.nomeAssinante()).isEqualTo("MARIA TESTE DA SILVA");
        assertThat(r.emissor()).isEqualTo("AC Teste Mulher+");
    }

    @Test
    void autoridadeDesconhecidaERecusada() {
        AssinaturaTeste falsa = new AssinaturaTeste("AC Falsa");
        var r = verificador.verificar(falsa.assinar(termo(CODIGO), "MARIA TESTE DA SILVA"), CODIGO);
        assertThat(r.valida()).isFalse();
        assertThat(r.motivo()).contains("gov.br");
    }

    @Test
    void pdfDeOutroCadastroERecusado() {
        var r = verificador.verificar(AC.assinar(termo("MM-ZZZZ-9999"), "MARIA TESTE DA SILVA"), CODIGO);
        assertThat(r.valida()).isFalse();
        assertThat(r.motivo()).contains("não é o termo");
    }

    @Test
    void semAssinaturaOuNaoPdf() {
        assertThat(verificador.verificar(termo(CODIGO), CODIGO).motivo()).contains("não tem assinatura");
        assertThat(verificador.verificar("ola".getBytes(), CODIGO).motivo()).contains("não é um PDF");
    }

    @Test
    void alteradoDepoisDeAssinadoERecusado() throws Exception {
        byte[] assinado = AC.assinar(termo(CODIGO), "MARIA TESTE DA SILVA");
        byte[] alterado;
        try (PDDocument doc = Loader.loadPDF(assinado); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDDocumentInformation info = doc.getDocumentInformation();
            info.setTitle("alterado");
            info.getCOSObject().setNeedToBeUpdated(true);
            doc.saveIncremental(out);
            alterado = out.toByteArray();
        }
        assertThat(alterado.length).isGreaterThan(assinado.length);
        var r = verificador.verificar(alterado, CODIGO);
        assertThat(r.valida()).isFalse();
        assertThat(r.motivo()).contains("alterado");
    }

    @Test
    void bytesTrocadosQuebramAAssinatura() {
        byte[] assinado = AC.assinar(termo(CODIGO), "MARIA TESTE DA SILVA");
        // Byte do comentário binário do cabeçalho: o PDF continua legível, mas o conteúdo assinado mudou.
        assinado[11] = (byte) (assinado[11] ^ 0x01);
        var r = verificador.verificar(assinado, CODIGO);
        assertThat(r.valida()).isFalse();
        assertThat(r.motivo()).contains("não confere");
    }

    @Test
    void nomeDoCertificadoSemCpf() {
        assertThat(VerificacaoAssinaturaPdf.nomeDoCertificado(
                new javax.security.auth.x500.X500Principal("CN=ANA DE SOUZA:01234567890, O=ICP-Brasil").getEncoded()))
                .isEqualTo("ANA DE SOUZA");
    }
}
