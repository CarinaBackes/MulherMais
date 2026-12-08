package com.mulhermais.voluntaria.admin;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Uma ação da equipe sobre um cadastro: quem fez, o quê e quando (tb_historico_equipe). */
@Entity
@Table(name = "tb_historico_equipe")
@Getter
@NoArgsConstructor
public class HistoricoEquipe {

    /** O que a pessoa da equipe fez. */
    public enum Acao {
        APROVADO, REPROVADO, REGISTRO_VALIDADO, REGISTRO_INVALIDO, RECONSULTA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historico")
    private Integer id;

    @Column(name = "id_voluntario", nullable = false)
    private Integer voluntariaId;

    @Column(name = "nm_administrador", nullable = false, length = 100)
    private String administrador;

    @Enumerated(EnumType.STRING)
    @Column(name = "ds_acao", nullable = false, length = 30)
    private Acao acao;

    @Column(name = "ds_observacao", length = 500)
    private String observacao;

    @Column(name = "dt_acao", nullable = false)
    private LocalDateTime data;

    public HistoricoEquipe(Integer voluntariaId, String administrador, Acao acao, String observacao) {
        this.voluntariaId = voluntariaId;
        this.administrador = administrador;
        this.acao = acao;
        this.observacao = observacao;
        this.data = LocalDateTime.now();
    }
}
