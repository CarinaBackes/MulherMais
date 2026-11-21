package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatSessionRepository extends JpaRepository<ChatSession, String> {
}
