package com.mulhermais.voluntaria.admin;

import com.mulhermais.config.MulherMaisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pessoas da equipe com acesso ao painel, cada uma com a sua chave
 * ({@code mulhermais.admin.tokens = Nome:chave,Nome:chave}).
 *
 * <p>As chaves ficam na memória só como resumo SHA-256, e a comparação leva o mesmo tempo
 * para qualquer chave (não dá para descobrir uma chave medindo o tempo de resposta).</p>
 */
@Component
public class Administradores {

    private static final Logger log = LoggerFactory.getLogger(Administradores.class);
    private static final int TAMANHO_RECOMENDADO = 20;

    private record Pessoa(String nome, byte[] resumoChave) {
    }

    private final List<Pessoa> pessoas;

    public Administradores(MulherMaisProperties props) {
        this.pessoas = List.copyOf(ler(props.getAdmin().getTokens(), props.getAdmin().getToken()));
        if (pessoas.isEmpty()) {
            log.warn("Nenhuma chave da equipe configurada (ADMIN_TOKENS): o painel da equipe fica bloqueado.");
        } else {
            log.info("Painel da equipe: {} pessoa(s) com acesso: {}.", pessoas.size(),
                    pessoas.stream().map(Pessoa::nome).toList());
        }
    }

    public boolean isConfigurado() {
        return !pessoas.isEmpty();
    }

    /** Nome da pessoa dona da chave, ou vazio se a chave não é de ninguém. */
    public Optional<String> identificar(String chave) {
        if (chave == null || chave.isBlank()) {
            return Optional.empty();
        }
        byte[] resumo = resumo(chave.trim());
        String encontrado = null;
        // Percorre todas as chaves sempre, para o tempo não depender de qual delas confere.
        for (Pessoa p : pessoas) {
            if (MessageDigest.isEqual(p.resumoChave(), resumo) && encontrado == null) {
                encontrado = p.nome();
            }
        }
        return Optional.ofNullable(encontrado);
    }

    static List<Pessoa> ler(String tokens, String tokenUnico) {
        List<Pessoa> lista = new ArrayList<>();
        Set<String> nomes = new HashSet<>();
        Set<String> chaves = new HashSet<>();
        if (tokens != null) {
            for (String item : tokens.split(",")) {
                if (item.isBlank()) {
                    continue;
                }
                int separador = item.indexOf(':');
                if (separador <= 0 || separador == item.length() - 1) {
                    throw new IllegalStateException("ADMIN_TOKENS inválido: use o formato Nome:chave,Nome:chave.");
                }
                String nome = item.substring(0, separador).trim();
                String chave = item.substring(separador + 1).trim();
                adicionar(lista, nomes, chaves, nome, chave);
            }
        }
        if (tokenUnico != null && !tokenUnico.isBlank()) {
            log.warn("ADMIN_TOKEN (chave única) está em uso; prefira uma chave por pessoa em ADMIN_TOKENS.");
            adicionar(lista, nomes, chaves, "Equipe", tokenUnico.trim());
        }
        return lista;
    }

    private static void adicionar(List<Pessoa> lista, Set<String> nomes, Set<String> chaves, String nome,
                                  String chave) {
        if (nome.isEmpty() || chave.isEmpty()) {
            throw new IllegalStateException("ADMIN_TOKENS inválido: nome ou chave vazios.");
        }
        if (!nomes.add(nome.toLowerCase())) {
            throw new IllegalStateException("ADMIN_TOKENS: o nome " + nome + " aparece duas vezes.");
        }
        if (!chaves.add(chave)) {
            throw new IllegalStateException("ADMIN_TOKENS: duas pessoas estão com a mesma chave.");
        }
        if (chave.length() < TAMANHO_RECOMENDADO) {
            log.warn("A chave de {} é curta ({} caracteres). Use pelo menos {} caracteres aleatórios.",
                    nome, chave.length(), TAMANHO_RECOMENDADO);
        }
        lista.add(new Pessoa(nome, resumo(chave)));
    }

    private static byte[] resumo(String chave) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(chave.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
