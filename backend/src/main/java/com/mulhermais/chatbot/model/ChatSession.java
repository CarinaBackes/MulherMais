package com.mulhermais.chatbot.model;

import com.mulhermais.voluntaria.Area;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Contexto de uma conversa em andamento (tb_chat_sessao). Guarda só a etapa e as escolhas
 * (área e estado); nada do que a usuária digita fica salvo.
 */
@Entity
@Table(name = "tb_chat_sessao")
@Getter
@Setter
@NoArgsConstructor
public class ChatSession {

    @Id
    @Column(name = "id_sessao", length = 36)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "cd_etapa", nullable = false, length = 20)
    private Step step = Step.ROOT;

    @Enumerated(EnumType.STRING)
    @Column(name = "cd_area", length = 20)
    private Area area;

    @Column(name = "id_estado")
    private Integer stateId;

    @Column(name = "nr_contatos_enviados", nullable = false)
    private int contactsSent;

    @Column(name = "dt_criacao", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "dt_atualizacao", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void beforeInsert() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void beforeUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void reset() {
        step = Step.ROOT;
        area = null;
        stateId = null;
    }
}
