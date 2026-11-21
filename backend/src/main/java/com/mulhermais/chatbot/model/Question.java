package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Mensagem/pergunta do bot, identificada por um código estável. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Question {

    @Id
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false, length = 2000)
    private String message;

    private String linkLabel;
    private String linkUrl;

    @OneToMany(mappedBy = "question")
    @OrderBy("sortOrder")
    private List<Option> options = new ArrayList<>();
}
