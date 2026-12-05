package com.mulhermais.voluntaria;

/** Área de atuação da voluntária. O valor é o cd_auxilio de tb_auxilio. */
public enum Area {
    PSICOLOGICA(Conselho.CRP, "Ajuda psicológica"),
    JURIDICA(Conselho.OAB, "Auxílio jurídico"),
    MEDICA(Conselho.CRM, "Atendimento médico");

    private final Conselho conselho;
    private final String descricao;

    Area(Conselho conselho, String descricao) {
        this.conselho = conselho;
        this.descricao = descricao;
    }

    public Conselho getConselho() {
        return conselho;
    }

    public String getDescricao() {
        return descricao;
    }
}
