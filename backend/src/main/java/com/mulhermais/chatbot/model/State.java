package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "states")
@Getter
@Setter
@NoArgsConstructor
public class State {

    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 2)
    private String uf;

    @Column(nullable = false)
    private String name;
}
