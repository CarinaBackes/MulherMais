package com.mulhermais.voluntaria;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Voluntária cadastrada (tb_voluntarios). */
@Entity
@Table(name = "tb_voluntarios")
@Getter
@Setter
@NoArgsConstructor
public class Voluntaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_voluntario")
    private Integer id;

    @Column(name = "nm_voluntario", nullable = false, length = 500)
    private String nome;

    @Column(name = "ds_voluntario", length = 500)
    private String descricao;

    @Column(name = "email", nullable = false, length = 300)
    private String email;

    @Column(name = "telefone", length = 30)
    private String telefone;

    @Column(name = "fl_aceite_termo", nullable = false)
    private boolean aceiteTermo;

    @Column(name = "dt_aceite_termo")
    private LocalDateTime dataAceiteTermo;

    @Column(name = "dt_cadastro", nullable = false)
    private LocalDateTime dataCadastro;

    @Enumerated(EnumType.STRING)
    @Column(name = "st_aprovacao", nullable = false, length = 20)
    private StatusAprovacao statusAprovacao = StatusAprovacao.AGUARDANDO;

    @Column(name = "dt_aprovacao")
    private LocalDateTime dataAprovacao;

    @Column(name = "ds_observacao_equipe", length = 500)
    private String observacaoEquipe;

    /** A voluntária digitou o código enviado ao e-mail informado (prova que o e-mail é dela). */
    @Column(name = "fl_email_confirmado", nullable = false)
    private boolean emailConfirmado;

    @Column(name = "dt_email_confirmado")
    private LocalDateTime dataEmailConfirmado;

    /** HMAC do código de confirmação em vigor (o código em si não é guardado). */
    @Column(name = "ds_codigo_confirmacao", length = 64)
    private String codigoConfirmacao;

    @Column(name = "dt_codigo_enviado")
    private LocalDateTime dataCodigoEnviado;

    @Column(name = "nr_tentativas_codigo", nullable = false)
    private int tentativasCodigo;

    /** Código impresso no termo em PDF; o termo assinado precisa conter este código. */
    @Column(name = "ds_codigo_termo", length = 20)
    private String codigoTermo;

    /** O termo foi assinado pelo gov.br (ou certificado ICP-Brasil) com o nome do cadastro. */
    @Column(name = "fl_identidade_confirmada", nullable = false)
    private boolean identidadeConfirmada;

    @Column(name = "dt_identidade_confirmada")
    private LocalDateTime dataIdentidadeConfirmada;

    @Column(name = "nm_assinante", length = 300)
    private String nomeAssinante;

    @Column(name = "ds_emissor_assinatura", length = 300)
    private String emissorAssinatura;

    @Column(name = "ds_resultado_assinatura", length = 500)
    private String resultadoAssinatura;

    @OneToMany(mappedBy = "voluntaria")
    @OrderBy("id")
    private List<RegistroProfissional> registros = new ArrayList<>();

    @PrePersist
    void antesDeInserir() {
        if (dataCadastro == null) {
            dataCadastro = LocalDateTime.now();
        }
    }

    /**
     * Aparece no chatbot: e-mail e identidade confirmados, aprovada pela equipe e com registro
     * profissional validado.
     */
    public boolean isVisivelNoChatbot() {
        return emailConfirmado
                && identidadeConfirmada
                && statusAprovacao == StatusAprovacao.APROVADO
                && registros.stream().anyMatch(r -> r.getStatusValidacao() == StatusValidacao.VALIDADO);
    }
}
