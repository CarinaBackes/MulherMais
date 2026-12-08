package com.mulhermais.voluntaria;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ServiceUnavailableException;
import com.mulhermais.common.TooManyRequestsException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.contato.EnvioEmail;
import com.mulhermais.contato.StatusEnvio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Confirmação do e-mail da voluntária: um código de 6 dígitos é enviado ao e-mail informado no
 * cadastro e precisa ser digitado no site. Assim a equipe sabe que o e-mail existe e é de quem
 * se cadastrou; sem essa confirmação o cadastro não pode ser aprovado nem aparecer no chatbot.
 *
 * <p>O código não é guardado: o banco só tem um HMAC dele. Cada código vale
 * {@code validadeCodigo}, aceita {@code maxTentativasCodigo} erros e um novo só pode ser pedido
 * depois de {@code intervaloReenvio}.</p>
 */
@Service
public class ConfirmacaoEmailService {

    private static final Logger log = LoggerFactory.getLogger(ConfirmacaoEmailService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String INVALIDO = "Código inválido ou expirado. Peça um novo código.";

    /** Resultado do envio de um código. {@code codigoTeste} só é preenchido quando o envio foi simulado. */
    public record EnvioCodigo(boolean enviado, String codigoTeste) {
    }

    private enum Verificacao { CONFIRMADO, INVALIDO, EXPIRADO, BLOQUEADO, ERRADO }

    private record Tentativa(Verificacao resultado, int restantes, Integer voluntariaId) {
        Tentativa(Verificacao resultado, int restantes) {
            this(resultado, restantes, null);
        }
    }

    private final VoluntariaRepository voluntarias;
    private final EnvioEmail envio;
    private final MulherMaisProperties props;
    private final TransactionTemplate tx;
    private final byte[] segredo;

    public ConfirmacaoEmailService(VoluntariaRepository voluntarias, EnvioEmail envio,
                                   MulherMaisProperties props, TransactionTemplate tx) {
        this.voluntarias = voluntarias;
        this.envio = envio;
        this.props = props;
        this.tx = tx;
        String configurado = props.getCadastro().getSegredoCodigo();
        if (configurado == null || configurado.isBlank()) {
            // Sem segredo fixo, códigos enviados antes de reiniciar a API deixam de valer (basta pedir outro).
            byte[] aleatorio = new byte[32];
            RANDOM.nextBytes(aleatorio);
            this.segredo = aleatorio;
        } else {
            this.segredo = configurado.getBytes(StandardCharsets.UTF_8);
        }
    }

    /** Lança 503 se não há como enviar e-mails: sem isso o cadastro nunca poderia ser confirmado. */
    public void verificarEnvioDisponivel() {
        if (!envio.isDisponivel()) {
            throw new ServiceUnavailableException("O cadastro de voluntárias está temporariamente indisponível "
                    + "(envio de e-mail não configurado). Tente novamente mais tarde.");
        }
    }

    /** Gera um código novo (invalida o anterior) e envia ao e-mail do cadastro. */
    public EnvioCodigo enviarCodigo(Integer voluntariaId) {
        String codigo = "%06d".formatted(RANDOM.nextInt(1_000_000));
        Voluntaria v = tx.execute(status -> {
            Voluntaria atual = voluntarias.findById(voluntariaId).orElseThrow();
            atual.setCodigoConfirmacao(resumo(atual.getId(), codigo));
            atual.setDataCodigoEnviado(LocalDateTime.now());
            atual.setTentativasCodigo(0);
            return voluntarias.save(atual);
        });
        try {
            StatusEnvio status = envio.enviar(v.getEmail(), null, "Mulher+: código de confirmação do seu cadastro",
                    corpo(v.getNome(), codigo));
            return new EnvioCodigo(true, status == StatusEnvio.SIMULADO ? codigo : null);
        } catch (MailException | ServiceUnavailableException e) {
            log.warn("Não foi possível enviar o código de confirmação (cadastro {}): {}", voluntariaId, e.getMessage());
            return new EnvioCodigo(false, null);
        }
    }

    /**
     * Pedido de novo código pelo site (também serve para a voluntária voltar depois e continuar o
     * cadastro). Não revela se o e-mail tem ou não cadastro.
     */
    public EnvioCodigo reenviar(String email) {
        verificarEnvioDisponivel();
        Voluntaria v = voluntarias.findByEmailIgnoreCase(normalizar(email)).orElse(null);
        if (v == null || (v.isEmailConfirmado() && v.isIdentidadeConfirmada())) {
            return new EnvioCodigo(false, null);
        }
        LocalDateTime ultimo = v.getDataCodigoEnviado();
        Duration intervalo = props.getCadastro().getIntervaloReenvio();
        if (ultimo != null && ultimo.plus(intervalo).isAfter(LocalDateTime.now())) {
            throw new TooManyRequestsException("Aguarde um minuto antes de pedir outro código.");
        }
        return enviarCodigo(v.getId());
    }

    /**
     * Confere o código digitado e marca o e-mail como confirmado.
     *
     * @return id da voluntária
     * @throws InvalidInputException código errado, expirado ou bloqueado por tentativas
     */
    public int confirmar(String email, String codigo) {
        String digitado = codigo == null ? "" : codigo.replaceAll("\\D", "");
        // A tentativa errada precisa ficar gravada, então a exceção só é lançada depois do commit.
        Tentativa t = tx.execute(status -> {
            Voluntaria v = voluntarias.findByEmailIgnoreCase(normalizar(email)).orElse(null);
            if (v == null) {
                return new Tentativa(Verificacao.INVALIDO, 0);
            }
            if (v.getCodigoConfirmacao() == null || v.getDataCodigoEnviado() == null) {
                return new Tentativa(Verificacao.INVALIDO, 0);
            }
            if (v.getDataCodigoEnviado().plus(props.getCadastro().getValidadeCodigo()).isBefore(LocalDateTime.now())) {
                return new Tentativa(Verificacao.EXPIRADO, 0);
            }
            int max = props.getCadastro().getMaxTentativasCodigo();
            if (v.getTentativasCodigo() >= max) {
                return new Tentativa(Verificacao.BLOQUEADO, 0);
            }
            boolean confere = digitado.length() == 6 && MessageDigest.isEqual(
                    v.getCodigoConfirmacao().getBytes(StandardCharsets.US_ASCII),
                    resumo(v.getId(), digitado).getBytes(StandardCharsets.US_ASCII));
            if (!confere) {
                v.setTentativasCodigo(v.getTentativasCodigo() + 1);
                voluntarias.save(v);
                return new Tentativa(Verificacao.ERRADO, max - v.getTentativasCodigo());
            }
            if (!v.isEmailConfirmado()) {
                v.setEmailConfirmado(true);
                v.setDataEmailConfirmado(LocalDateTime.now());
            }
            v.setCodigoConfirmacao(null);
            v.setTentativasCodigo(0);
            voluntarias.save(v);
            return new Tentativa(Verificacao.CONFIRMADO, 0, v.getId());
        });

        return switch (t.resultado()) {
            case CONFIRMADO -> t.voluntariaId();
            case INVALIDO -> throw new InvalidInputException(INVALIDO);
            case EXPIRADO -> throw new InvalidInputException("Este código expirou. Peça um novo código.");
            case BLOQUEADO -> throw new InvalidInputException("Muitas tentativas erradas. Peça um novo código.");
            case ERRADO -> throw new InvalidInputException(t.restantes() > 0
                    ? "Código incorreto. " + (t.restantes() == 1 ? "Resta 1 tentativa." : "Restam " + t.restantes() + " tentativas.")
                    : "Código incorreto. Peça um novo código.");
        };
    }

    public long validadeEmMinutos() {
        return props.getCadastro().getValidadeCodigo().toMinutes();
    }

    private String corpo(String nome, String codigo) {
        return """
                Olá, %s.

                Recebemos seu cadastro como voluntária no Mulher+. Para confirmar que este e-mail é seu, \
                digite o código abaixo na página do cadastro:

                    %s

                O código vale por %d minutos. Em seguida, você assina o termo de voluntariado pelo gov.br \
                e a equipe Mulher+ confere o seu registro profissional antes de aprovar o cadastro.

                Se você não se cadastrou no Mulher+, ignore este e-mail: sem o código, o cadastro não é aprovado.

                Equipe Mulher+
                """.formatted(nome, codigo, validadeEmMinutos());
    }

    private String resumo(Integer voluntariaId, String codigo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo, "HmacSHA256"));
            byte[] h = mac.doFinal((voluntariaId + ":" + codigo).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
