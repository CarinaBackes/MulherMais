package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "chat_option")
@Getter
@Setter
@NoArgsConstructor
public class Option {

    @Id
    private Long id;

    @ManyToOne(optional = false)
    private Question question;

    @Column(nullable = false)
    private String label;

    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OptionAction action;
}
