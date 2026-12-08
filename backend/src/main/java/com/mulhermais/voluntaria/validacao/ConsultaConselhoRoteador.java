package com.mulhermais.voluntaria.validacao;

import com.mulhermais.voluntaria.Conselho;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Escolhe a fonte da consulta: CRM pelo webservice do CFM quando há chave configurada; nos demais
 * casos, o endpoint JSON configurado em {@code mulhermais.validacao.<CONSELHO>}.
 */
@Primary
@Component
public class ConsultaConselhoRoteador implements ConsultaConselhoClient {

    private final CfmWebServiceClient cfm;
    private final HttpConsultaConselhoClient http;

    public ConsultaConselhoRoteador(CfmWebServiceClient cfm, HttpConsultaConselhoClient http) {
        this.cfm = cfm;
        this.http = http;
    }

    @Override
    public ResultadoConsulta consultar(Conselho conselho, String numero, String uf) {
        if (conselho == Conselho.CRM && cfm.isConfigurado()) {
            return cfm.consultar(numero, uf);
        }
        return http.consultar(conselho, numero, uf);
    }
}
