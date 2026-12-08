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
        @Schema(description = "A voluntária digitou o código enviado ao e-mail")
        boolean emailConfirmado,
        LocalDateTime dataEmailConfirmado,
        @Schema(description = "O termo foi assinado pelo gov.br com o nome do cadastro")
        boolean identidadeConfirmada,
        LocalDateTime dataIdentidadeConfirmada,
        @Schema(description = "Nome de quem assinou o termo, segundo o certificado digital")
        String nomeAssinante,
        String emissorAssinatura,
        String resultadoAssinatura,
        @Schema(description = "Tudo conferido: a equipe pode aprovar")
        boolean podeAprovar,
        @Schema(description = "O que ainda impede a aprovação")
        List<String> pendenciasAprovacao) {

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
            String urlConsultaOficial,
            @Schema(description = "Nome no conselho igual ao do certificado gov.br (null quando não há os dois)")
            Boolean nomeConfereComAssinatura) {
    }
}
