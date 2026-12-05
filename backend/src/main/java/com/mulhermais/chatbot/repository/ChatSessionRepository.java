package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ChatSessionRepository extends JpaRepository<ChatSession, String> {

    @Modifying
    @Query("delete from ChatSession s where s.updatedAt < :limite")
    int deleteOlderThan(@Param("limite") LocalDateTime limite);
}
