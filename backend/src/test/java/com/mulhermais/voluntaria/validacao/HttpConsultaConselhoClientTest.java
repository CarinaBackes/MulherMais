package com.mulhermais.voluntaria.validacao;

import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.voluntaria.Conselho;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpConsultaConselhoClientTest {

    @Test
    void semConfiguracaoFicaIndisponivel() {
        var client = new HttpConsultaConselhoClient(new MulherMaisProperties());
        var r = client.consultar(Conselho.CRP, "06/1", "SP");
        assertThat(r.disponivel()).isFalse();
        assertThat(r.detalhe()).contains("cadastro.cfp.org.br");
    }

    @Test
    void consultaEndpointConfigurado() {
        var props = new MulherMaisProperties();
        var cfg = new MulherMaisProperties.ConsultaConselho();
        cfg.setUrl("https://consulta.example/crm?numero={numero}&uf={uf}");
        cfg.setAutorizacao("Bearer abc");
        cfg.setCampoNome("dados.nome");
        cfg.setCampoSituacao("dados.situacao");
        props.getValidacao().put(Conselho.CRM, cfg);

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://consulta.example/crm?numero=123&uf=RS"))
                .andExpect(header("Authorization", "Bearer abc"))
                .andRespond(withSuccess("{\"dados\":[{\"nome\":\"Carla Mendes\",\"situacao\":\"Ativo\"}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://consulta.example/crm?numero=999&uf=RS"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        var client = new HttpConsultaConselhoClient(props, builder);
        var r = client.consultar(Conselho.CRM, "123", "RS");
        assertThat(r.encontrado()).isTrue();
        assertThat(r.ativo()).isTrue();
        assertThat(r.nome()).isEqualTo("Carla Mendes");

        var nao = client.consultar(Conselho.CRM, "999", "RS");
        assertThat(nao.disponivel()).isTrue();
        assertThat(nao.encontrado()).isFalse();
        server.verify();
    }

    @Test
    void leCaminhosAninhados() {
        Map<String, Object> json = Map.of("a", List.of(Map.of("b", Map.of("c", "ok"))));
        assertThat(HttpConsultaConselhoClient.ler(json, "a.b.c")).isEqualTo("ok");
        assertThat(HttpConsultaConselhoClient.ler(json, "a.x")).isNull();
        assertThat(HttpConsultaConselhoClient.ler(json, "")).isNull();
    }
}
