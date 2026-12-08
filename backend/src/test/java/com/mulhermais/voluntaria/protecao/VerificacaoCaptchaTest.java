package com.mulhermais.voluntaria.protecao;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ServiceUnavailableException;
import com.mulhermais.config.MulherMaisProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class VerificacaoCaptchaTest {

    private static final String URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    @Test
    void semSegredoFicaDesligado() {
        assertThatCode(() -> new VerificacaoCaptcha(new MulherMaisProperties()).verificar(null, "1.2.3.4"))
                .doesNotThrowAnyException();
    }

    @Test
    void confereOTokenNaCloudflare() {
        var props = new MulherMaisProperties();
        props.getCaptcha().setTurnstileSegredo("segredo");
        props.getCaptcha().setTurnstileSiteKey("site");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("secret=segredo")))
                .andExpect(content().string(containsString("response=bom")))
                .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL))
                .andRespond(withSuccess("{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(URL)).andRespond(withServerError());

        var captcha = new VerificacaoCaptcha(props, builder);
        assertThatThrownBy(() -> captcha.verificar(" ", "1.2.3.4")).isInstanceOf(InvalidInputException.class);
        assertThatCode(() -> captcha.verificar("bom", "1.2.3.4")).doesNotThrowAnyException();
        assertThatThrownBy(() -> captcha.verificar("ruim", "1.2.3.4")).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> captcha.verificar("qualquer", "1.2.3.4"))
                .isInstanceOf(ServiceUnavailableException.class);
        server.verify();
    }
}
