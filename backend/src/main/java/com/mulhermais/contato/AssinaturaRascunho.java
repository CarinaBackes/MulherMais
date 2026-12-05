package com.mulhermais.contato;

import com.mulhermais.config.MulherMaisProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * Assina o rascunho mostrado à usuária. No envio, a API confere a assinatura: assim o e-mail
 * enviado é exatamente o texto que a usuária leu e confirmou, e a API não precisa guardar o
 * texto em lugar nenhum enquanto espera a confirmação.
 */
@Component
public class AssinaturaRascunho {

    private static final String ALGORITMO = "HmacSHA256";

    private final byte[] segredo;

    public AssinaturaRascunho(MulherMaisProperties props) {
        String configurado = props.getContato().getSegredoAssinatura();
        if (configurado == null || configurado.isBlank()) {
            // Sem segredo configurado, gera um aleatório: rascunhos abertos antes de um
            // reinício da API deixam de valer (a usuária só precisa gerar de novo).
            byte[] aleatorio = new byte[32];
            new SecureRandom().nextBytes(aleatorio);
            this.segredo = aleatorio;
        } else {
            this.segredo = configurado.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String assinar(Instant expiraEm, String... campos) {
        long exp = expiraEm.getEpochSecond();
        return exp + "." + mac(exp, campos);
    }

    /** true se o token foi gerado para exatamente estes campos e ainda não expirou. */
    public boolean confere(String token, Instant agora, String... campos) {
        if (token == null) {
            return false;
        }
        int ponto = token.indexOf('.');
        if (ponto <= 0) {
            return false;
        }
        long exp;
        try {
            exp = Long.parseLong(token.substring(0, ponto));
        } catch (NumberFormatException e) {
            return false;
        }
        if (agora.getEpochSecond() > exp) {
            return false;
        }
        byte[] esperado = mac(exp, campos).getBytes(StandardCharsets.UTF_8);
        byte[] recebido = token.substring(ponto + 1).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(esperado, recebido);
    }

    private String mac(long exp, String... campos) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(segredo, ALGORITMO));
            mac.update(Long.toString(exp).getBytes(StandardCharsets.UTF_8));
            for (String campo : campos) {
                mac.update((byte) 0);
                mac.update((campo == null ? "" : campo).getBytes(StandardCharsets.UTF_8));
            }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC indisponível", e);
        }
    }
}
