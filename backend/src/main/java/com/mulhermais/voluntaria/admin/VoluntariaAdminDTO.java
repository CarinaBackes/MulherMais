package com.mulhermais.voluntaria.admin;

import com.mulhermais.voluntaria.Area;
import com.mulhermais.voluntaria.Conselho;
import com.mulhermais.voluntaria.StatusAprovacao;
import com.mulhermais.voluntaria.StatusValidacao;

import io.swagger.v3.oas.annotations.media.Schema;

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
        List<Registro> registros,
        @Schema(description = "Quem tomou a última decisão (aprovação ou reprovação)", nullable = true)
        String decididoPor,
        @Schema(description = "Ações da equipe sobre este cadastro, da mais recente para a mais antiga")
        List<Acao> historico) {

    /** Uma ação registrada no histórico: quem fez, o quê e quando. */
    public record Acao(String administrador, HistoricoEquipe.Acao acao, String observacao, LocalDateTime data) {
    }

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
