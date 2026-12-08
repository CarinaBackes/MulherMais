package com.mulhermais.contato;

import com.jayway.jsonpath.JsonPath;
import com.mulhermais.TestSupport;
import net.minidev.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "h2"})
class ContatoFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    SolicitacaoContatoRepository solicitacoes;

    /** Conversa de ajuda psicológica online, finalizada; devolve [sessionId, id da Dra. Ana]. */
    private Object[] conversaFinalizada() throws Exception {
        String sid = TestSupport.start(mvc);
        TestSupport.send(mvc, sid, 3, null);
        String body = TestSupport.send(mvc, sid, 6, null).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.volunteers[0].id");
        return new Object[]{sid, id};
    }

    private static String rascunho(Object sid, Object id, String contato, String resumo, boolean autoriza) {
        return JSONObject.toJSONString(Map.of("sessionId", sid, "voluntariaId", id, "contato", contato,
                "resumo", resumo, "autorizaEnvio", autoriza));
    }

    @Test
    void confirmadoAbreOEmailDaUsuariaSemGuardarTexto() throws Exception {
        Object[] c = conversaFinalizada();
        long antes = solicitacoes.count();

        String body = TestSupport.postJson(mvc, "/api/v1/contato/rascunho",
                        rascunho(c[0], c[1], "maria.segura@email.example", "Preciso de apoio, prefiro à noite.", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeVoluntaria").value("Dra. Ana Souza (exemplo)"))
                .andExpect(jsonPath("$.emailVoluntaria").value(containsString("@")))
                .andExpect(jsonPath("$.corpo").value(containsString("maria.segura@email.example")))
                .andExpect(jsonPath("$.corpo").value(containsString("Preciso de apoio, prefiro à noite.")))
                .andExpect(jsonPath("$.redigidoPorIa").value(false)) // sem ANTHROPIC_API_KEY nos testes
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> envio = Map.of(
                "sessionId", c[0], "voluntariaId", c[1],
                "contato", JsonPath.read(body, "$.contato"),
                "assunto", JsonPath.read(body, "$.assunto"),
                "corpo", JsonPath.read(body, "$.corpo"),
                "redigidoPorIa", JsonPath.read(body, "$.redigidoPorIa"),
                "token", JsonPath.read(body, "$.token"));

        // Texto alterado depois da confirmação -> recusado.
        var alterado = new java.util.HashMap<>(envio);
        alterado.put("corpo", envio.get("corpo") + " P.S.: texto injetado");
        TestSupport.postJson(mvc, "/api/v1/contato/envio", JSONObject.toJSONString(alterado))
                .andExpect(status().isBadRequest());

        TestSupport.postJson(mvc, "/api/v1/contato/envio", JSONObject.toJSONString(envio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABERTO_NO_EMAIL"))
                // Dados para o site abrir o e-mail da própria usuária: o servidor não envia nada.
                .andExpect(jsonPath("$.para").value((String) JsonPath.read(body, "$.emailVoluntaria")))
                .andExpect(jsonPath("$.assunto").value((String) envio.get("assunto")))
                .andExpect(jsonPath("$.corpo").value((String) envio.get("corpo")));

        org.assertj.core.api.Assertions.assertThat(solicitacoes.count()).isEqualTo(antes + 1);
    }

    @Test
    void regrasDoPedidoDeContato() throws Exception {
        // Conversa não finalizada.
        String aberta = TestSupport.start(mvc);
        TestSupport.postJson(mvc, "/api/v1/contato/rascunho", rascunho(aberta, 1, "x@y.example", "", true))
                .andExpect(status().isBadRequest());

        Object[] c = conversaFinalizada();
        // Sem autorização.
        TestSupport.postJson(mvc, "/api/v1/contato/rascunho", rascunho(c[0], c[1], "x@y.example", "", false))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("autorizar")));
        // Voluntária que não está visível (Dra. Lúcia aguarda aprovação) ou de outra área.
        TestSupport.postJson(mvc, "/api/v1/contato/rascunho", rascunho(c[0], 99999, "x@y.example", "", true))
                .andExpect(status().isNotFound());
        // Sessão inexistente.
        TestSupport.postJson(mvc, "/api/v1/contato/rascunho", rascunho("nao-existe", c[1], "x@y.example", "", true))
                .andExpect(status().isNotFound());
    }

    @Test
    void limiteDeEnviosPorConversa() throws Exception {
        Object[] c = conversaFinalizada();
        for (int i = 0; i < 4; i++) {
            var resposta = TestSupport.postJson(mvc, "/api/v1/contato/rascunho",
                    rascunho(c[0], c[1], "tel (11) 9000" + i, "", true));
            if (i == 3) {
                resposta.andExpect(status().isTooManyRequests());
                return;
            }
            String body = resposta.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String envio = JSONObject.toJSONString(Map.of(
                    "sessionId", c[0], "voluntariaId", c[1], "contato", JsonPath.read(body, "$.contato"),
                    "assunto", JsonPath.read(body, "$.assunto"), "corpo", JsonPath.read(body, "$.corpo"),
                    "redigidoPorIa", false, "token", JsonPath.read(body, "$.token")));
            TestSupport.postJson(mvc, "/api/v1/contato/envio", envio).andExpect(status().isOk());
        }
    }
}
