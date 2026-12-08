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

/**
 * Limite simples, em memória, de pedidos por chave (em geral, endereço IP) numa janela de tempo.
 * Usado no envio de e-mails às voluntárias e no cadastro "Seja voluntária" (contra robôs).
 */
@Component
public class LimiteDeTaxa {

    private static final Duration JANELA = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> usos = new ConcurrentHashMap<>();
    private final MulherMaisProperties props;

    public LimiteDeTaxa(MulherMaisProperties props) {
        this.props = props;
    }

    /** Pedido de contato (e-mail a uma voluntária) feito a partir de um endereço IP. */
    public void registrar(String chave) {
        registrar("contato:" + chave, props.getContato().getLimitePorHora(), JANELA,
                "Muitos pedidos de contato em pouco tempo. Tente mais tarde.");
    }

    /**
     * Conta um uso da chave e recusa (429) quando ela já passou do limite dentro da janela.
     * Use um prefixo na chave para separar os limites de cada funcionalidade.
     */
    public void registrar(String chave, int limite, Duration janela, String mensagem) {
        Instant agora = Instant.now();
        usos.compute(chave, (k, fila) -> {
            Deque<Instant> f = fila == null ? new ArrayDeque<>() : fila;
            while (!f.isEmpty() && f.peekFirst().isBefore(agora.minus(janela))) {
                f.pollFirst();
            }
            if (f.size() >= limite) {
                throw new TooManyRequestsException(mensagem);
            }
            f.addLast(agora);
            return f;
        });
        if (usos.size() > 10_000) {
            usos.entrySet().removeIf(e -> e.getValue().isEmpty()
                    || e.getValue().peekLast().isBefore(agora.minus(JANELA.multipliedBy(24))));
        }
    }
}
