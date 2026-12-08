package com.mulhermais.voluntaria.identidade;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Gera o termo de voluntariado em PDF, com o código único do cadastro, para ser assinado pelo gov.br. */
public final class TermoVoluntariadoPdf {

    /** Dados impressos no termo. */
    public record Dados(String nome, String email, String area, String conselho, String numeroRegistro,
                        String ufRegistro, String codigoTermo, LocalDate data) {
    }

    private static final float MARGEM = 56;
    private static final float LARGURA = PDRectangle.A4.getWidth() - 2 * MARGEM;

    private static final List<String> DECLARACOES = List.of(
            "as informações do meu cadastro são verdadeiras, sou a titular do registro profissional "
                    + "informado acima e ele está ativo;",
            "autorizo o Mulher+ a conferir meu registro nas consultas públicas do meu conselho e a mostrar "
                    + "meu nome, apresentação, e-mail e telefone às usuárias do chatbot;",
            "vou atender de forma gratuita, ética e sigilosa, usando apenas o contato que a usuária informar;",
            "estou ciente de que usar o registro profissional de outra pessoa é crime (falsa identidade, "
                    + "art. 307 do Código Penal);",
            "posso pedir para sair da rede a qualquer momento.");

    private TermoVoluntariadoPdf() {
    }

    public static byte[] gerar(Dados d) {
        PDType1Font normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDDocumentInformation info = doc.getDocumentInformation();
            info.setTitle("Termo de voluntariado Mulher+ " + d.codigoTermo());
            info.setAuthor("Mulher+");

            PDPage pagina = new PDPage(PDRectangle.A4);
            doc.addPage(pagina);
            try (PDPageContentStream cs = new PDPageContentStream(doc, pagina)) {
                Escrita e = new Escrita(cs, PDRectangle.A4.getHeight() - MARGEM);
                e.paragrafo(negrito, 16, "Termo de Voluntariado — Mulher+");
                e.espaco(6);
                e.paragrafo(negrito, 11, "Código do cadastro: " + d.codigoTermo());
                e.espaco(10);
                e.paragrafo(normal, 11, "Nome: " + d.nome());
                e.paragrafo(normal, 11, "E-mail: " + d.email());
                e.paragrafo(normal, 11, "Área: " + d.area());
                e.paragrafo(normal, 11, "Registro profissional: " + d.conselho() + " " + d.numeroRegistro()
                        + " / " + d.ufRegistro());
                e.espaco(12);
                e.paragrafo(normal, 11, "Ao assinar este termo como voluntária do Mulher+, declaro que:");
                e.espaco(4);
                for (String item : DECLARACOES) {
                    e.item(normal, 11, item);
                }
                e.espaco(12);
                e.paragrafo(normal, 11, "Data: " + d.data().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                e.espaco(18);
                e.paragrafo(negrito, 10, "Como assinar");
                e.paragrafo(normal, 10, "1. Acesse assinador.iti.br e entre com a sua conta gov.br (nível prata ou ouro).");
                e.paragrafo(normal, 10, "2. Envie este arquivo, assine e baixe o PDF assinado.");
                e.paragrafo(normal, 10, "3. Na página do cadastro Mulher+, envie o PDF assinado, sem alterá-lo.");
                e.espaco(6);
                e.paragrafo(normal, 9, "A assinatura precisa ser da própria profissional: o nome do certificado gov.br "
                        + "é conferido com o nome do cadastro e do conselho.");
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Escreve texto com quebra de linha automática, de cima para baixo. */
    private static final class Escrita {
        private final PDPageContentStream cs;
        private float y;

        Escrita(PDPageContentStream cs, float y) {
            this.cs = cs;
            this.y = y;
        }

        void espaco(float pontos) {
            y -= pontos;
        }

        void paragrafo(PDType1Font fonte, float tamanho, String texto) throws IOException {
            linhas(fonte, tamanho, texto, MARGEM, LARGURA);
        }

        void item(PDType1Font fonte, float tamanho, String texto) throws IOException {
            escrever(fonte, tamanho, "•", MARGEM + 4);
            linhas(fonte, tamanho, texto, MARGEM + 18, LARGURA - 18);
            y -= 3;
        }

        private void linhas(PDType1Font fonte, float tamanho, String texto, float x, float largura) throws IOException {
            for (String linha : quebrar(fonte, tamanho, seguro(fonte, texto), largura)) {
                escrever(fonte, tamanho, linha, x);
                y -= tamanho * 1.45f;
            }
        }

        private void escrever(PDType1Font fonte, float tamanho, String texto, float x) throws IOException {
            cs.beginText();
            cs.setFont(fonte, tamanho);
            cs.newLineAtOffset(x, y);
            cs.showText(texto);
            cs.endText();
        }

        private static List<String> quebrar(PDType1Font fonte, float tamanho, String texto, float largura)
                throws IOException {
            List<String> linhas = new ArrayList<>();
            StringBuilder atual = new StringBuilder();
            for (String palavra : texto.split(" ")) {
                String tentativa = atual.isEmpty() ? palavra : atual + " " + palavra;
                if (fonte.getStringWidth(tentativa) / 1000 * tamanho > largura && !atual.isEmpty()) {
                    linhas.add(atual.toString());
                    atual = new StringBuilder(palavra);
                } else {
                    atual = new StringBuilder(tentativa);
                }
            }
            if (!atual.isEmpty()) {
                linhas.add(atual.toString());
            }
            return linhas;
        }

        /** Troca caracteres que a fonte padrão do PDF não tem (ex.: alguns acentos raros) por "?". */
        private static String seguro(PDType1Font fonte, String texto) {
            StringBuilder sb = new StringBuilder();
            texto.codePoints().forEach(cp -> {
                String c = new String(Character.toChars(cp));
                try {
                    fonte.encode(c);
                    sb.append(c);
                } catch (IOException | IllegalArgumentException e) {
                    sb.append(Character.isWhitespace(cp) ? " " : "?");
                }
            });
            return sb.toString();
        }
    }
}
