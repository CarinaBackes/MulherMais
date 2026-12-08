package com.mulhermais.voluntaria.validacao;

import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.voluntaria.Conselho;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CfmWebServiceClientTest {

    private static final String URL = "https://ws.cfm.example/ServicoConsultaMedicos";

    private static MulherMaisProperties props(String chave) {
        var props = new MulherMaisProperties();
        props.getValidacaoCfm().setChave(chave);
        props.getValidacaoCfm().setUrl(URL);
        return props;
    }

    private static String resposta(String corpo) {
        return """
                <S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/">
                  <S:Body><ns2:ConsultarResponse xmlns:ns2="http://servico.cfm.org.br/">%s</ns2:ConsultarResponse></S:Body>
                </S:Envelope>""".formatted(corpo);
    }

    @Test
    void consultaCrmPeloWebservice() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<crm>445566</crm>")))
                .andExpect(content().string(containsString("<uf>RS</uf>")))
                .andExpect(content().string(containsString("<chave>CHAVE&amp;1</chave>")))
                .andRespond(withSuccess(resposta("<dadosMedico><nome>CARLA MENDES</nome><situacao>Regular</situacao>"
                        + "</dadosMedico>"), MediaType.TEXT_XML));
        server.expect(requestTo(URL)).andRespond(withSuccess(resposta(""), MediaType.TEXT_XML));
        server.expect(requestTo(URL)).andRespond(withSuccess(resposta("<nome>JOANA</nome><situacao>Cancelado</situacao>"),
                MediaType.TEXT_XML));
        server.expect(requestTo(URL)).andRespond(withServerError());

        var cfm = new CfmWebServiceClient(props("CHAVE&1"), builder);
        var r = cfm.consultar("445566", "RS");
        assertThat(r.encontrado()).isTrue();
        assertThat(r.ativo()).isTrue();
        assertThat(r.nome()).isEqualTo("CARLA MENDES");

        assertThat(cfm.consultar("1", "RS").encontrado()).isFalse();
        var cancelado = cfm.consultar("2", "RS");
        assertThat(cancelado.encontrado()).isTrue();
        assertThat(cancelado.ativo()).isFalse();
        assertThat(cfm.consultar("3", "RS").disponivel()).isFalse();
        server.verify();
    }

    @Test
    void falhaSoapERespostaComDtdFicamIndisponiveis() {
        var cfg = props("x").getValidacaoCfm();
        var fault = CfmWebServiceClient.interpretar("""
                <S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/"><S:Body><S:Fault>
                <faultcode>S:Server</faultcode><faultstring>Chave invalida</faultstring></S:Fault></S:Body></S:Envelope>""",
                cfg);
        assertThat(fault.disponivel()).isFalse();
        assertThat(fault.detalhe()).contains("Chave invalida");

        var xxe = CfmWebServiceClient.interpretar("""
                <?xml version="1.0"?><!DOCTYPE x [<!ENTITY e SYSTEM "file:///etc/passwd">]><x><nome>&e;</nome></x>""", cfg);
        assertThat(xxe.disponivel()).isFalse();
    }

    @Test
    void roteadorUsaCfmSoComChaveESoParaCrm() {
        var semChave = new ConsultaConselhoRoteador(new CfmWebServiceClient(props("")),
                new HttpConsultaConselhoClient(new MulherMaisProperties()));
        assertThat(semChave.consultar(Conselho.CRM, "1", "RS").detalhe()).contains("não configurada");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL)).andRespond(withSuccess(resposta("<nome>ANA LIMA</nome><situacao>Regular</situacao>"),
                MediaType.TEXT_XML));
        var comChave = new ConsultaConselhoRoteador(new CfmWebServiceClient(props("k"), builder),
                new HttpConsultaConselhoClient(new MulherMaisProperties()));
        assertThat(comChave.consultar(Conselho.CRM, "1", "RS").nome()).isEqualTo("ANA LIMA");
        assertThat(comChave.consultar(Conselho.CRP, "06/1", "SP").disponivel()).isFalse();
        server.verify();
    }
}
