package com.mulhermais.contato;

import com.mulhermais.common.ServiceUnavailableException;
import com.mulhermais.config.MulherMaisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/** Envia o e-mail por SMTP (spring.mail.*). Sem SMTP, simula o envio se permitido. */
@Component
public class EnvioEmail {

    private static final Logger log = LoggerFactory.getLogger(EnvioEmail.class);
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MulherMaisProperties props;

    public EnvioEmail(ObjectProvider<JavaMailSender> mailSender, MulherMaisProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    /** Há SMTP configurado ou o envio simulado (desenvolvimento) está ligado. */
    public boolean isDisponivel() {
        boolean smtp = mailSender.getIfAvailable() != null && !props.getContato().getRemetente().isBlank();
        return smtp || props.getContato().isSimularEnvio();
    }

    /** Confere a configuração antes de gerar o rascunho, para não pedir confirmação em vão. */
    public void verificarDisponivel() {
        if (!isDisponivel()) {
            throw new ServiceUnavailableException(
                    "O envio de e-mails ainda não está configurado. Use os contatos da voluntária mostrados acima.");
        }
    }

    /**
     * @return ENVIADO ou SIMULADO
     * @throws MailException quando o servidor SMTP recusa ou não responde
     */
    public StatusEnvio enviar(String para, String responderPara, String assunto, String corpo) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String remetente = props.getContato().getRemetente();
        if (sender == null || remetente.isBlank()) {
            verificarDisponivel();
            // Só metadados no log: o texto do e-mail não é registrado.
            log.info("Envio SIMULADO de e-mail (SMTP não configurado).");
            return StatusEnvio.SIMULADO;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(remetente);
        msg.setTo(para);
        if (responderPara != null && EMAIL.matcher(responderPara).matches()) {
            msg.setReplyTo(responderPara);
        }
        msg.setSubject(assunto);
        msg.setText(corpo);
        sender.send(msg);
        return StatusEnvio.ENVIADO;
    }
}
