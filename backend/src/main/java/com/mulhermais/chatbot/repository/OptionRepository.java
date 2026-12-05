package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.Option;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OptionRepository extends JpaRepository<Option, Integer> {
}
