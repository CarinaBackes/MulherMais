package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.State;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StateRepository extends JpaRepository<State, Long> {
}
