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

    @OneToMany(mappedBy = "voluntaria")
    @OrderBy("id")
    private List<RegistroProfissional> registros = new ArrayList<>();

    @PrePersist
    void antesDeInserir() {
        if (dataCadastro == null) {
            dataCadastro = LocalDateTime.now();
        }
    }

    /** Aparece no chatbot: aprovada pela equipe e com registro profissional validado. */
    public boolean isVisivelNoChatbot() {
        return statusAprovacao == StatusAprovacao.APROVADO
                && registros.stream().anyMatch(r -> r.getStatusValidacao() == StatusValidacao.VALIDADO);
    }
}
