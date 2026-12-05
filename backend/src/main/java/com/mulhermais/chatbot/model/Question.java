package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Mensagem/pergunta do bot (tb_chat_pergunta), identificada por um código estável. */
@Entity
@Table(name = "tb_chat_pergunta")
@Getter
@NoArgsConstructor
public class Question {

    @Id
    @Column(name = "id_pergunta")
    private Integer id;

    @Column(name = "cd_pergunta", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "ds_mensagem", nullable = false, length = 2000)
    private String message;

    @Column(name = "ds_link_rotulo", length = 200)
    private String linkLabel;

    @Column(name = "ds_link_url", length = 500)
    private String linkUrl;

    @OneToMany(mappedBy = "question")
    @OrderBy("sortOrder")
    private List<Option> options = new ArrayList<>();
}
