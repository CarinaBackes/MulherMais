package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Opção clicável de uma pergunta (tb_chat_opcao). */
@Entity
@Table(name = "tb_chat_opcao")
@Getter
@NoArgsConstructor
public class Option {

    @Id
    @Column(name = "id_opcao")
    private Integer id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pergunta")
    private Question question;

    @Column(name = "ds_rotulo", nullable = false, length = 200)
    private String label;

    @Column(name = "nr_ordem", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "cd_acao", nullable = false, length = 30)
    private OptionAction action;
}
