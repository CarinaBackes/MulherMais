package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Integer> {
    Optional<Question> findByCode(String code);
}
