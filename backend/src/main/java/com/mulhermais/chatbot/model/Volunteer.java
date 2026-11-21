package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Voluntária/entidade parceira. Atende presencialmente se tiver cidade; online se {@code remote}. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Volunteer {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceType serviceType;

    private boolean remote;

    private String email;
    private String phone;
    private String description;

    @ManyToOne
    private City city;
}
