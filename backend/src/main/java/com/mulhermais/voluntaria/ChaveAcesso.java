package com.mulhermais.voluntaria;

import com.mulhermais.common.ForbiddenException;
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
 * Chave temporária entregue à voluntária depois que ela digita o código do e-mail. Libera o
 * download do termo e o envio do termo assinado, sem precisar de senha. Formato:
 * {@code <id>.<expira em (segundos)>.<HMAC>}.
 */
@Component
public class ChaveAcesso {

    private final MulherMaisProperties props;
    private final byte[] segredo;

    public ChaveAcesso(MulherMaisProperties props) {
        this.props = props;
        String configurado = props.getCadastro().getSegredoCodigo();
        if (configurado == null || configurado.isBlank()) {
            byte[] aleatorio = new byte[32];
            new SecureRandom().nextBytes(aleatorio);
            this.segredo = aleatorio;
        } else {
            this.segredo = ("chave-acesso:" + configurado).getBytes(StandardCharsets.UTF_8);
        }
    }

    public String emitir(int voluntariaId) {
        long expira = Instant.now().plus(props.getCadastro().getValidadeChaveAcesso()).getEpochSecond();
        String base = voluntariaId + "." + expira;
        return base + "." + assinar(base);
    }

    /** @return id da voluntária; 403 se a chave for inválida ou tiver expirado. */
    public int validar(String chave) {
        String[] partes = chave == null ? new String[0] : chave.trim().split("\\.");
        if (partes.length == 3) {
            String base = partes[0] + "." + partes[1];
            boolean confere = MessageDigest.isEqual(assinar(base).getBytes(StandardCharsets.US_ASCII),
                    partes[2].getBytes(StandardCharsets.US_ASCII));
            try {
                if (confere && Long.parseLong(partes[1]) > Instant.now().getEpochSecond()) {
                    return Integer.parseInt(partes[0]);
                }
            } catch (NumberFormatException e) {
                // cai no erro abaixo
            }
        }
        throw new ForbiddenException("Sua sessão expirou. Confirme seu e-mail de novo para continuar o cadastro.");
    }

    private String assinar(String base) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(base.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
