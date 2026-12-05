package com.mulhermais.chatbot.service;

import com.mulhermais.chatbot.repository.ChatSessionRepository;
import com.mulhermais.config.MulherMaisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Apaga conversas paradas, para o banco não guardar sessões indefinidamente. */
@Component
public class ChatSessionCleanup {

    private static final Logger log = LoggerFactory.getLogger(ChatSessionCleanup.class);

    private final ChatSessionRepository sessions;
    private final MulherMaisProperties props;

    public ChatSessionCleanup(ChatSessionRepository sessions, MulherMaisProperties props) {
        this.sessions = sessions;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "PT30M", initialDelayString = "PT1M")
    @Transactional
    public void apagarSessoesAntigas() {
        int apagadas = sessions.deleteOlderThan(LocalDateTime.now().minus(props.getChatbot().getSessaoExpiraEm()));
        if (apagadas > 0) {
            log.info("{} conversas antigas do chatbot apagadas", apagadas);
        }
    }
}
