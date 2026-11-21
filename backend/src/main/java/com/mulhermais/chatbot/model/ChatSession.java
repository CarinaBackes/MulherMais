package com.mulhermais.chatbot.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Contexto de uma conversa em andamento. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class ChatSession {

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Step step = Step.ROOT;

    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    private Long stateId;

    public void reset() {
        step = Step.ROOT;
        serviceType = null;
        stateId = null;
    }
}
