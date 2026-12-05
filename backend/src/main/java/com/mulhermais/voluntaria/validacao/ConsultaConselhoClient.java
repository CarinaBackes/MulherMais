package com.mulhermais.voluntaria.validacao;

import com.mulhermais.voluntaria.Conselho;

/** Consulta o registro de uma profissional na base oficial do conselho. */
public interface ConsultaConselhoClient {

    /**
     * @param numero número já normalizado (ex.: "06/12345" para CRP)
     * @param uf     sigla do estado do registro
     */
    ResultadoConsulta consultar(Conselho conselho, String numero, String uf);
}
