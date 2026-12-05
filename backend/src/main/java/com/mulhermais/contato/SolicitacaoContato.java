package com.mulhermais.contato;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Registro de um e-mail enviado a uma voluntária pelo chatbot (tb_solicitacao_contato).
 * Não guarda o texto da mensagem nem o contato da usuária.
 */
@Entity
@Table(name = "tb_solicitacao_contato")
@Getter
@NoArgsConstructor
public class SolicitacaoContato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitacao")
    private Integer id;

    @Column(name = "id_voluntario", nullable = false)
    private Integer voluntariaId;

    @Column(name = "id_auxilio", nullable = false)
    private Integer auxilioId;

    @Column(name = "dt_solicitacao", nullable = false)
    private LocalDateTime data;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_envio", nullable = false, length = 20)
    private StatusEnvio status;

    @Column(name = "fl_redigido_por_ia", nullable = false)
    private boolean redigidoPorIa;

    public SolicitacaoContato(Integer voluntariaId, Integer auxilioId, StatusEnvio status, boolean redigidoPorIa) {
        this.voluntariaId = voluntariaId;
        this.auxilioId = auxilioId;
        this.status = status;
        this.redigidoPorIa = redigidoPorIa;
        this.data = LocalDateTime.now();
    }
}
