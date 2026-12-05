package com.mulhermais;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atalhos para conversar com o chatbot nos testes de integração. */
public final class TestSupport {

    private TestSupport() {
    }

    public static String start(MockMvc mvc) throws Exception {
        String body = mvc.perform(get("/api/v1/chatbot/start")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.sessionId");
    }

    public static ResultActions send(MockMvc mvc, String sid, Object optionId, String text) throws Exception {
        String json = "{\"sessionId\":\"%s\",\"optionId\":%s,\"payloadText\":%s}".formatted(sid, optionId,
                text == null ? "null" : "\"" + text + "\"");
        return mvc.perform(post("/api/v1/chatbot/process").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public static ResultActions postJson(MockMvc mvc, String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
