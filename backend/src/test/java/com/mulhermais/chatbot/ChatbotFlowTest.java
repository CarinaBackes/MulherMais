package com.mulhermais.chatbot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "h2"})
class ChatbotFlowTest {

    @Autowired
    MockMvc mvc;

    private String start() throws Exception {
        String body = mvc.perform(get("/api/v1/chatbot/start")).andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("No que podemos ajudar?"))
                .andExpect(jsonPath("$.options.length()").value(5))
                .andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.sessionId");
    }

    private ResultActions send(String sid, Object optionId, String text) throws Exception {
        return com.mulhermais.TestSupport.send(mvc, sid, optionId, text);
    }

    @Test
    void report() throws Exception {
        String sid = start();
        send(sid, 1, null).andExpect(status().isOk()).andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.links[0].url").exists());
    }

    @Test
    void unsureThenBackToMenu() throws Exception {
        String sid = start();
        send(sid, 2, null).andExpect(jsonPath("$.step").value("INFO"));
        send(sid, 5, null).andExpect(jsonPath("$.step").value("ROOT")).andExpect(jsonPath("$.options.length()").value(5));
    }

    @Test
    void onlineLegal() throws Exception {
        String sid = start();
        send(sid, 4, null).andExpect(jsonPath("$.step").value("MODALITY"));
        send(sid, 6, null).andExpect(status().isOk()).andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.volunteers[0].name").value("Dra. Helena Costa (exemplo)"))
                .andExpect(jsonPath("$.volunteers[0].id").isNumber());
    }

    @Test
    void onlinePsychologicalHidesVolunteerAwaitingApproval() throws Exception {
        String sid = start();
        send(sid, 3, null);
        send(sid, 6, null).andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.volunteers[*].name").value(hasItem("Dra. Ana Souza (exemplo)")))
                .andExpect(jsonPath("$.volunteers[*].name").value(not(hasItem("Dra. Lúcia Teixeira (exemplo)"))));
    }

    @Test
    void medicalInPersonByStateName() throws Exception {
        String sid = start();
        send(sid, 12, null).andExpect(jsonPath("$.step").value("MODALITY"));
        send(sid, 7, null);
        send(sid, null, "Rio Grande do Sul").andExpect(jsonPath("$.step").value("CITY"));
        send(sid, null, "porto alegre").andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.message").value(containsString("Porto Alegre")))
                .andExpect(jsonPath("$.volunteers[0].name").value("Dra. Carla Mendes (exemplo)"))
                .andExpect(jsonPath("$.volunteers[0].city").value("Porto Alegre"));
    }

    @Test
    void inPersonCityFoundIgnoringAccents() throws Exception {
        String sid = start();
        send(sid, 3, null);
        send(sid, 7, null).andExpect(jsonPath("$.step").value("STATE"));
        send(sid, null, "sp").andExpect(jsonPath("$.step").value("CITY"));
        send(sid, null, "sao paulo").andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.volunteers[0].name").value("Dra. Marina Alves (exemplo)"));
    }

    @Test
    void cityNotFoundRetryThenSwitchOnline() throws Exception {
        String sid = start();
        send(sid, 3, null);
        send(sid, 7, null);
        send(sid, null, "São Paulo");
        send(sid, null, "Xyz").andExpect(status().isOk()).andExpect(jsonPath("$.step").value("CITY_RETRY"))
                .andExpect(jsonPath("$.options.length()").value(2));
        send(sid, 8, null).andExpect(jsonPath("$.step").value("CITY"));
        send(sid, null, "Xyz").andExpect(jsonPath("$.step").value("CITY_RETRY"));
        send(sid, 9, null).andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.volunteers[0].name").value("Dra. Ana Souza (exemplo)"));
    }

    @Test
    void cityWithoutVolunteersOffersFallback() throws Exception {
        String sid = start();
        send(sid, 3, null);
        send(sid, 7, null);
        send(sid, null, "Bahia");
        send(sid, null, "Salvador").andExpect(jsonPath("$.step").value("CITY_RETRY"))
                .andExpect(jsonPath("$.message").value(containsString("Ainda não temos")));
    }

    @Test
    void textIsTrimmedBeforeLengthCheck() throws Exception {
        String sid = start();
        send(sid, 3, null);
        send(sid, 7, null);
        send(sid, null, "   SP" + " ".repeat(120)).andExpect(status().isOk())
                .andExpect(jsonPath("$.step").value("CITY"));
    }

    @Test
    void errors() throws Exception {
        String sid = start();
        send(sid, 99, null).andExpect(status().isBadRequest());
        send(sid, null, null).andExpect(status().isBadRequest());
        send(sid, 6, null).andExpect(status().isBadRequest()); // opção de outra etapa
        send("nao-existe", 1, null).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/chatbot/process").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        send(sid, 3, null);
        send(sid, 7, null);
        send(sid, null, "  ").andExpect(status().isBadRequest());
        send(sid, null, "ZZ").andExpect(status().isBadRequest());
        send(sid, null, "RJ").andExpect(status().isOk());
        send(sid, null, "").andExpect(status().isBadRequest());

        send(sid, null, "Niterói").andExpect(status().isOk()); // sem voluntárias -> retry menu
        send(sid, 9, null).andExpect(jsonPath("$.finished").value(true));
        send(sid, 1, null).andExpect(status().isBadRequest()); // fluxo encerrado
    }
}
