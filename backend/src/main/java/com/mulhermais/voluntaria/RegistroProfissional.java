package com.mulhermais.voluntaria;

import com.mulhermais.localidade.Estado;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Registro no conselho profissional (CRP, OAB ou CRM) e o resultado da conferência. */
@Entity
@Table(name = "tb_registros_profissionais")
@Getter
@Setter
@NoArgsConstructor
public class RegistroProfissional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_registro_profissional")
    private Integer id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_voluntario")
    private Voluntaria voluntaria;

    @Enumerated(EnumType.STRING)
    @Column(name = "nm__registro_profissional", nullable = false, length = 100)
    private Conselho conselho;

    @Column(name = "num__registro_profissional", nullable = false, length = 50)
    private String numero;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_estado")
    private Estado estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_validacao", nullable = false, length = 20)
    private StatusValidacao statusValidacao = StatusValidacao.PENDENTE;

    /** Nome devolvido pela consulta oficial. */
    @Column(name = "nm_consulta", length = 500)
    private String nomeConsulta;

    /** Situação devolvida pela consulta oficial (ex.: ATIVO). */
    @Column(name = "ds_situacao_consulta", length = 100)
    private String situacaoConsulta;

    /** Explicação do status (ex.: "Nome não confere"). */
    @Column(name = "ds_resultado", length = 500)
    private String resultado;

    @Column(name = "dt_consulta")
    private LocalDateTime dataConsulta;
}
