package com.mulhermais.contato;

import com.mulhermais.common.TooManyRequestsException;
import com.mulhermais.config.MulherMaisProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Limite simples, em memória, de e-mails por endereço IP por hora (evita uso como disparador). */
@Component
public class LimiteDeTaxa {

    private static final Duration JANELA = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> usos = new ConcurrentHashMap<>();
    private final MulherMaisProperties props;

    public LimiteDeTaxa(MulherMaisProperties props) {
        this.props = props;
    }

    public void registrar(String chave) {
        Instant agora = Instant.now();
        int limite = props.getContato().getLimitePorHora();
        usos.compute(chave, (k, fila) -> {
            Deque<Instant> f = fila == null ? new ArrayDeque<>() : fila;
            while (!f.isEmpty() && f.peekFirst().isBefore(agora.minus(JANELA))) {
                f.pollFirst();
            }
            if (f.size() >= limite) {
                throw new TooManyRequestsException("Muitos pedidos de contato em pouco tempo. Tente mais tarde.");
            }
            f.addLast(agora);
            return f;
        });
        if (usos.size() > 10_000) {
            usos.entrySet().removeIf(e -> e.getValue().isEmpty()
                    || e.getValue().peekLast().isBefore(agora.minus(JANELA)));
        }
    }
}
