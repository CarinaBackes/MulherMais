package com.mulhermais.voluntaria;

import com.jayway.jsonpath.JsonPath;
import com.mulhermais.TestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "h2"})
class CadastroVoluntariaTest {

    private static final String URL = "/api/v1/voluntarias";
    private static final String ADMIN = "/api/v1/admin/voluntarias";

    @Autowired
    MockMvc mvc;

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
                .andExpect(jsonPath("$.mensagem").value(containsString("manualmente")));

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
    void equipeValidaEAprovaEAVoluntariaApareceNoChatbot() throws Exception {
        String body = TestSupport.postJson(mvc, URL, cadastro("Rita Moraes Lopes", "rita@teste.example", "MEDICA",
                        "445566", "RS", "[\"PRESENCIAL\"]",
                        "[{\"uf\":\"RS\",\"cidade\":\"Pelotas\"},{\"uf\":\"rs\",\"cidade\":\" pelotas \"}]", true))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");

        // Ainda não aparece no chatbot.
        assertPelotasMedica(false);

        // Painel sem chave -> 403; com chave errada -> 403; a chave antiga "dev" não vale mais.
        mvc.perform(get(ADMIN)).andExpect(status().isForbidden());
        mvc.perform(get(ADMIN).header("X-Admin-Token", "errado")).andExpect(status().isForbidden());
        mvc.perform(get(ADMIN).header("X-Admin-Token", "dev")).andExpect(status().isForbidden());

        // Cada pessoa da equipe entra com a própria chave.
        mvc.perform(get(ADMIN + "/sessao").header("X-Admin-Token", "dev-carina"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carina"));

        mvc.perform(get(ADMIN).param("status", "AGUARDANDO").header("X-Admin-Token", "dev-maria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email").value(hasItem("rita@teste.example")));

        // Aprovar sem registro validado ainda não basta.
        mvc.perform(post(ADMIN + "/" + id + "/aprovacao").header("X-Admin-Token", "dev-maria")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APROVADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visivelNoChatbot").value(false))
                .andExpect(jsonPath("$.decididoPor").value("Maria"))
                .andExpect(jsonPath("$.historico[0].administrador").value("Maria"))
                .andExpect(jsonPath("$.historico[0].acao").value("APROVADO"))
                .andExpect(jsonPath("$.cidades[0]").value("Pelotas/RS"))
                .andExpect(jsonPath("$.registros[0].urlConsultaOficial").value("https://portal.cfm.org.br/busca-medicos/"));
        assertPelotasMedica(false);

        mvc.perform(post(ADMIN + "/" + id + "/validacao").header("X-Admin-Token", "dev-andre")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VALIDADO\",\"observacao\":\"Conferido no portal do CFM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros[0].resultado").value(containsString("Andre")))
                .andExpect(jsonPath("$.historico[0].administrador").value("Andre"))
                .andExpect(jsonPath("$.historico[0].acao").value("REGISTRO_VALIDADO"))
                .andExpect(jsonPath("$.historico[1].administrador").value("Maria"))
                .andExpect(jsonPath("$.visivelNoChatbot").value(true))
                .andExpect(jsonPath("$.registros[0].statusValidacao").value("VALIDADO"));
        assertPelotasMedica(true);

        // Reprovar tira do chatbot de novo.
        mvc.perform(post(ADMIN + "/" + id + "/aprovacao").header("X-Admin-Token", "dev-carina")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REPROVADO\",\"observacao\":\"Teste\"}"))
                .andExpect(jsonPath("$.visivelNoChatbot").value(false))
                .andExpect(jsonPath("$.decididoPor").value("Carina"))
                .andExpect(jsonPath("$.historico.length()").value(3));
        assertPelotasMedica(false);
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
