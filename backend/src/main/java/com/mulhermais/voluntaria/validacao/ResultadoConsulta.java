package com.mulhermais.voluntaria.validacao;

/**
 * O que a consulta pública do conselho devolveu.
 *
 * @param disponivel  false quando não foi possível consultar (sem configuração, erro, timeout)
 * @param encontrado  o registro existe na consulta
 * @param nome        nome da profissional segundo o conselho
 * @param situacao    situação do registro segundo o conselho (ex.: ATIVO)
 * @param ativo       a situação conta como registro ativo
 * @param detalhe     explicação para a equipe quando algo deu errado
 */
public record ResultadoConsulta(boolean disponivel, boolean encontrado, String nome, String situacao,
                                boolean ativo, String detalhe) {

    public static ResultadoConsulta indisponivel(String detalhe) {
        return new ResultadoConsulta(false, false, null, null, false, detalhe);
    }

    public static ResultadoConsulta naoEncontrado() {
        return new ResultadoConsulta(true, false, null, null, false, "Registro não encontrado na consulta oficial.");
    }

    public static ResultadoConsulta encontrado(String nome, String situacao, boolean ativo) {
        return new ResultadoConsulta(true, true, nome, situacao, ativo, null);
    }
}
