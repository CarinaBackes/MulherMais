package com.mulhermais.voluntaria.admin;

import com.mulhermais.voluntaria.Area;
import com.mulhermais.voluntaria.Conselho;
import com.mulhermais.voluntaria.StatusAprovacao;
import com.mulhermais.voluntaria.StatusValidacao;

import java.time.LocalDateTime;
import java.util.List;

/** Cadastro como a equipe vê no painel. */
public record VoluntariaAdminDTO(
        Integer id,
        String nome,
        String email,
        String telefone,
        String descricao,
        LocalDateTime dataCadastro,
        StatusAprovacao statusAprovacao,
        String observacaoEquipe,
        boolean visivelNoChatbot,
        List<Area> areas,
        boolean online,
        List<String> cidades,
        List<Registro> registros) {

    public record Registro(
            Integer id,
            Conselho conselho,
            String numero,
            String uf,
            StatusValidacao statusValidacao,
            String nomeConsulta,
            String situacaoConsulta,
            String resultado,
            LocalDateTime dataConsulta,
            String consultaOficial,
            String urlConsultaOficial) {
    }
}
