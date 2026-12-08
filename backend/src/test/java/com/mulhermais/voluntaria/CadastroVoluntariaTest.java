package com.mulhermais.voluntaria;

import com.jayway.jsonpath.JsonPath;
import com.mulhermais.TestSupport;
import com.mulhermais.voluntaria.identidade.AssinaturaTeste;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "h2"})
class CadastroVoluntariaTest {

    private static final String URL = "/api/v1/voluntarias";
    private static final String ADMIN = "/api/v1/admin/voluntarias";

    /** Autoridade certificadora de teste no lugar do gov.br. */
    private static final AssinaturaTeste AC = new AssinaturaTeste("AC Teste gov.br");

    @DynamicPropertySource
    static void confiarNaAcDeTeste(DynamicPropertyRegistry registry) throws IOException {
        Path pem = Files.createTempFile("ac-teste", ".pem");
        Files.writeString(pem, AC.raizPem(), StandardCharsets.US_ASCII);
        pem.toFile().deleteOnExit();
        registry.add("mulhermais.assinatura.certificados-extras[0]", pem::toString);
    }

    @Autowired
    MockMvc mvc;

    /** Cadastra e devolve [id, codigoTeste]. */
    private Object[] cadastrar(String json) throws Exception {
        String body = TestSupport.postJson(mvc, URL, json).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoEnviado").value(true))
                .andExpect(jsonPath("$.codigoTeste").isString())
                .andReturn().getResponse().getContentAsString();
        return new Object[]{JsonPath.read(body, "$.id"), JsonPath.read(body, "$.codigoTeste")};
    }

    /** Confirma o e-mail e devolve a chave de acesso. */
    private String confirmarEmail(String email, String codigo) throws Exception {
        String body = TestSupport.postJson(mvc, URL + "/confirmacao",
                        "{\"email\":\"%s\",\"codigo\":\"%s\"}".formatted(email, codigo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chaveAcesso").isString())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.chaveAcesso");
    }

    private byte[] baixarTermo(String chave) throws Exception {
        return mvc.perform(get(URL + "/termo").header("X-Chave-Acesso", chave))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
    }

    private org.springframework.test.web.servlet.ResultActions enviarTermo(String chave, byte[] pdf) throws Exception {
        return mvc.perform(multipart(URL + "/termo-assinado")
                .file(new MockMultipartFile("arquivo", "termo.pdf", "application/pdf", pdf))
                .header("X-Chave-Acesso", chave));
    }

    private org.springframework.test.web.servlet.ResultActions decidir(int id, String status) throws Exception {
        return mvc.perform(post(ADMIN + "/" + id + "/aprovacao").header("X-Admin-Token", "dev")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"));
    }

    private static String cadastro(String nome, String email, String area, String numero, String uf,
                                   String modalidades, String cidades, boolean aceite) {
        return """
                {"nome":"%s","email":"%s","telefone":"(53) 90000-1111","area":"%s","numeroRegistro":"%s",
                 "ufRegistro":"%s","modalidades":%s,"cidades":%s,"descricao":"Atendo mulheres.","aceiteTermo":%s}
                """.formatted(nome, email, area, numero, uf, modalidades, cidades, aceite);
    }

    @Test
    void cadastroSemConsultaConfiguradaFicaPendenteEAguardando() throws Exception {
        TestSupport.postJson(mvc, URL, cadastro("Joana Pereira da Silva", "joana@teste.example", "PSICOLOGICA",
                        "07 / 1234-5", "rs", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.statusValidacao").value("PENDENTE"))
                .andExpect(jsonPath("$.statusAprovacao").value("AGUARDANDO"))
                .andExpect(jsonPath("$.mensagem").value(containsString("manualmente")))
                .andExpect(jsonPath("$.mensagem").value(containsString("código")))
                .andExpect(jsonPath("$.email").value("joana@teste.example"))
                .andExpect(jsonPath("$.codigoTeste").value(org.hamcrest.Matchers.matchesPattern("\\d{6}")));

        // mesmo e-mail (com outra caixa) -> 409
        TestSupport.postJson(mvc, URL, cadastro("Joana Pereira da Silva", "JOANA@teste.example", "PSICOLOGICA",
                        "07/99999", "RS", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isConflict());
        // mesmo registro (CRP normalizado para 07/12345) -> 409
        TestSupport.postJson(mvc, URL, cadastro("Outra Pessoa", "outra@teste.example", "PSICOLOGICA",
                        "0712345", "RS", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isConflict());
    }

    @Test
    void validacoesDoFormulario() throws Exception {
        TestSupport.postJson(mvc, URL, cadastro("Maria Souza", "m1@teste.example", "PSICOLOGICA",
                "ABC", "RS", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("CRP")));
        TestSupport.postJson(mvc, URL, cadastro("Maria Souza", "m2@teste.example", "JURIDICA",
                "12345", "RS", "[\"PRESENCIAL\"]", "[]", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("cidade")));
        TestSupport.postJson(mvc, URL, cadastro("Maria Souza", "m3@teste.example", "MEDICA",
                "12345", "RS", "[\"ONLINE\"]", "[]", false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("termo")));
        TestSupport.postJson(mvc, URL, cadastro("Maria", "m4@teste.example", "MEDICA",
                "12345", "RS", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("sobrenome")));
        TestSupport.postJson(mvc, URL, cadastro("Maria Souza", "m5@teste.example", "MEDICA",
                "12345", "XX", "[\"ONLINE\"]", "[]", true))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fluxoCompletoEmailAssinaturaGovBrEAprovacao() throws Exception {
        Object[] c = cadastrar(cadastro("Rita Moraes Lopes", "rita@teste.example", "MEDICA",
                "445566", "RS", "[\"PRESENCIAL\"]",
                "[{\"uf\":\"RS\",\"cidade\":\"Pelotas\"},{\"uf\":\"rs\",\"cidade\":\" pelotas \"}]", true));
        int id = (int) c[0];
        String codigo = (String) c[1];
        assertPelotasMedica(false);

        // Painel sem token -> 403; com token errado -> 403.
        mvc.perform(get(ADMIN)).andExpect(status().isForbidden());
        mvc.perform(get(ADMIN).header("X-Admin-Token", "errado")).andExpect(status().isForbidden());

        mvc.perform(get(ADMIN).param("status", "AGUARDANDO").header("X-Admin-Token", "dev"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'rita@teste.example')].emailConfirmado").value(hasItem(false)))
                .andExpect(jsonPath("$[?(@.email == 'rita@teste.example')].podeAprovar").value(hasItem(false)));

        // Sem e-mail confirmado, sem identidade e sem registro validado: aprovação recusada.
        decidir(id, "APROVADO").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("e-mail")))
                .andExpect(jsonPath("$.message").value(containsString("gov.br")))
                .andExpect(jsonPath("$.message").value(containsString("registro")));

        // Termo só com a chave de acesso.
        mvc.perform(get(URL + "/termo").header("X-Chave-Acesso", "1.9999999999.falsa"))
                .andExpect(status().isForbidden());

        String chave = confirmarEmail("RITA@teste.example", codigo);
        byte[] termo = baixarTermo(chave);
        String texto = new String(termo, StandardCharsets.ISO_8859_1);
        org.assertj.core.api.Assertions.assertThat(texto).startsWith("%PDF-");

        // Assinado por outra pessoa: recusado e registrado para a equipe.
        enviarTermo(chave, AC.assinar(termo, "FULANA DE TAL:11111111111"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("FULANA DE TAL")));
        // Sem assinatura: recusado.
        enviarTermo(chave, termo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("assinatura")));

        // Assinado pela própria profissional (nome completo no certificado).
        enviarTermo(chave, AC.assinar(termo, "RITA MORAES LOPES:22222222222"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identidadeConfirmada").value(true))
                .andExpect(jsonPath("$.nomeAssinante").value("RITA MORAES LOPES"));

        // Ainda falta o registro: aprovação recusada só por ele.
        decidir(id, "APROVADO").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("registro")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(containsString("gov.br"))));

        mvc.perform(post(ADMIN + "/" + id + "/validacao").header("X-Admin-Token", "dev")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VALIDADO\",\"observacao\":\"Conferido no portal do CFM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeAprovar").value(true))
                .andExpect(jsonPath("$.visivelNoChatbot").value(false));

        decidir(id, "APROVADO").andExpect(status().isOk())
                .andExpect(jsonPath("$.visivelNoChatbot").value(true))
                .andExpect(jsonPath("$.emailConfirmado").value(true))
                .andExpect(jsonPath("$.identidadeConfirmada").value(true))
                .andExpect(jsonPath("$.cidades[0]").value("Pelotas/RS"))
                .andExpect(jsonPath("$.registros[0].urlConsultaOficial").value("https://portal.cfm.org.br/busca-medicos/"));
        assertPelotasMedica(true);

        // Reprovar tira do chatbot de novo.
        decidir(id, "REPROVADO").andExpect(jsonPath("$.visivelNoChatbot").value(false));
        assertPelotasMedica(false);
    }

    @Test
    void codigoErradoEsgotaTentativasEReenvioGeraOutro() throws Exception {
        Object[] c = cadastrar(cadastro("Clara Nunes Rocha", "clara@teste.example", "JURIDICA",
                "778899", "SP", "[\"ONLINE\"]", "[]", true));
        String certo = (String) c[1];
        String errado = certo.equals("000000") ? "111111" : "000000";
        for (int restantes = 4; restantes >= 1; restantes--) {
            TestSupport.postJson(mvc, URL + "/confirmacao", "{\"email\":\"clara@teste.example\",\"codigo\":\"" + errado + "\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(containsString("incorreto")));
        }
        TestSupport.postJson(mvc, URL + "/confirmacao", "{\"email\":\"clara@teste.example\",\"codigo\":\"" + errado + "\"}")
                .andExpect(status().isBadRequest());
        // Depois de 5 erros, nem o código certo vale mais.
        TestSupport.postJson(mvc, URL + "/confirmacao", "{\"email\":\"clara@teste.example\",\"codigo\":\"" + certo + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Muitas tentativas")));

        // Reenvio logo em seguida: precisa esperar.
        TestSupport.postJson(mvc, URL + "/confirmacao/reenvio", "{\"email\":\"clara@teste.example\"}")
                .andExpect(status().isTooManyRequests());
        // E-mail sem cadastro: mesma resposta genérica, sem código.
        TestSupport.postJson(mvc, URL + "/confirmacao/reenvio", "{\"email\":\"ninguem@teste.example\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem").value(containsString("Se houver")))
                .andExpect(jsonPath("$.codigoTeste").doesNotExist());
    }

    @Test
    void robosSaoBarrados() throws Exception {
        String comArmadilha = cadastro("Robo da Silva", "robo@teste.example", "MEDICA", "99887766", "RS",
                "[\"ONLINE\"]", "[]", true).replace("\"aceiteTermo\"", "\"website\":\"http://spam.example\",\"aceiteTermo\"");
        TestSupport.postJson(mvc, URL, comArmadilha).andExpect(status().isBadRequest());
        mvc.perform(get(URL + "/cadastro/config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.captchaSiteKey").value(""))
                .andExpect(jsonPath("$.assinaturaConfigurada").value(true));
    }

    private void assertPelotasMedica(boolean visivel) throws Exception {
        String sid = TestSupport.start(mvc);
        TestSupport.send(mvc, sid, 12, null);
        TestSupport.send(mvc, sid, 7, null);
        TestSupport.send(mvc, sid, null, "RS");
        if (visivel) {
            TestSupport.send(mvc, sid, null, "Pelotas")
                    .andExpect(jsonPath("$.volunteers[0].name").value("Rita Moraes Lopes"));
        } else {
            TestSupport.send(mvc, sid, null, "Pelotas").andExpect(jsonPath("$.step").value("CITY_RETRY"));
        }
    }

    @Test
    void localidades() throws Exception {
        mvc.perform(get("/api/v1/localidades/estados")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(27));
        mvc.perform(get("/api/v1/localidades/estados/rs/cidades")).andExpect(status().isOk())
                .andExpect(jsonPath("$").value(hasItem("Porto Alegre")));
    }
}
