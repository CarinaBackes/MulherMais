package com.mulhermais.contato;

import com.mulhermais.chatbot.model.ChatSession;
import com.mulhermais.chatbot.model.Step;
import com.mulhermais.chatbot.repository.ChatSessionRepository;
import com.mulhermais.chatbot.service.ChatbotService;
import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ResourceNotFoundException;
import com.mulhermais.common.ServiceUnavailableException;
import com.mulhermais.common.Textos;
import com.mulhermais.common.TooManyRequestsException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.contato.dto.EnvioRequest;
import com.mulhermais.contato.dto.EnvioResponse;
import com.mulhermais.contato.dto.RascunhoRequest;
import com.mulhermais.contato.dto.RascunhoResponse;
import com.mulhermais.voluntaria.AuxilioRepository;
import com.mulhermais.voluntaria.Voluntaria;
import com.mulhermais.voluntaria.VoluntariaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * "Quero que uma voluntária entre em contato comigo":
 * 1) {@link #rascunho}: a IA redige o e-mail só com os dados autorizados; nada é salvo;
 * 2) a usuária lê o texto e confirma;
 * 3) {@link #enviar}: confere a assinatura, envia por SMTP e registra o envio
 *    (sem o texto e sem o contato da usuária).
 */
@Service
public class ContatoService {

    private static final Logger log = LoggerFactory.getLogger(ContatoService.class);

    private final ChatbotService chatbot;
    private final ChatSessionRepository sessions;
    private final VoluntariaRepository voluntarias;
    private final AuxilioRepository auxilios;
    private final RedatorEmail redator;
    private final AssinaturaRascunho assinatura;
    private final EnvioEmail envio;
    private final SolicitacaoContatoRepository solicitacoes;
    private final LimiteDeTaxa limite;
    private final MulherMaisProperties props;

    public ContatoService(ChatbotService chatbot, ChatSessionRepository sessions, VoluntariaRepository voluntarias,
                          AuxilioRepository auxilios, RedatorEmail redator, AssinaturaRascunho assinatura,
                          EnvioEmail envio, SolicitacaoContatoRepository solicitacoes, LimiteDeTaxa limite,
                          MulherMaisProperties props) {
        this.chatbot = chatbot;
        this.sessions = sessions;
        this.voluntarias = voluntarias;
        this.auxilios = auxilios;
        this.redator = redator;
        this.assinatura = assinatura;
        this.envio = envio;
        this.solicitacoes = solicitacoes;
        this.limite = limite;
        this.props = props;
    }

    public RascunhoResponse rascunho(RascunhoRequest req) {
        envio.verificarDisponivel();
        ChatSession sessao = sessaoFinalizada(req.sessionId());
        Voluntaria v = voluntariaDisponivel(req.voluntariaId(), sessao);
        String contato = Textos.limparOuNulo(req.contato());
        if (contato == null) {
            throw new InvalidInputException("Informe um contato seguro (e-mail ou telefone).");
        }

        var rascunho = redator.redigir(new DadosEmail(v.getNome(), sessao.getArea(), contato,
                Textos.limparOuNulo(req.resumo())));
        Instant expira = Instant.now().plus(props.getContato().getValidadeRascunho());
        String token = assinatura.assinar(expira, campos(sessao.getId(), v.getId(), contato,
                rascunho.assunto(), rascunho.corpo(), rascunho.redigidoPorIa()));
        return new RascunhoResponse(v.getId(), v.getNome(), contato, rascunho.assunto(), rascunho.corpo(),
                rascunho.redigidoPorIa(), expira, token);
    }

    public EnvioResponse enviar(EnvioRequest req, String ip) {
        if (!assinatura.confere(req.token(), Instant.now(), campos(req.sessionId(), req.voluntariaId(),
                req.contato(), req.assunto(), req.corpo(), req.redigidoPorIa()))) {
            throw new InvalidInputException(
                    "Esta mensagem expirou ou foi alterada. Gere a mensagem de novo para enviar.");
        }
        ChatSession sessao = sessaoFinalizada(req.sessionId());
        Voluntaria v = voluntariaDisponivel(req.voluntariaId(), sessao);
        limite.registrar(ip == null ? "?" : ip);
        int auxilioId = auxilios.findByArea(sessao.getArea()).orElseThrow().getId();

        StatusEnvio status;
        try {
            status = envio.enviar(v.getEmail(), req.contato(), req.assunto(), req.corpo());
        } catch (MailException e) {
            log.warn("Falha no envio SMTP para a voluntária {}: {}", v.getId(), e.getClass().getSimpleName());
            solicitacoes.save(new SolicitacaoContato(v.getId(), auxilioId, StatusEnvio.FALHOU, req.redigidoPorIa()));
            throw new ServiceUnavailableException(
                    "Não foi possível enviar o e-mail agora. Tente de novo em alguns minutos "
                            + "ou use os contatos da voluntária mostrados acima.");
        }
        solicitacoes.save(new SolicitacaoContato(v.getId(), auxilioId, status, req.redigidoPorIa()));
        sessao.setContactsSent(sessao.getContactsSent() + 1);
        sessions.save(sessao);

        String mensagem = status == StatusEnvio.ENVIADO
                ? "Pronto! Enviamos sua mensagem para " + v.getNome() + ". Ela vai falar com você pelo contato informado."
                : "Modo de teste: o envio foi simulado e nenhum e-mail saiu do servidor.";
        return new EnvioResponse(status, mensagem);
    }

    private ChatSession sessaoFinalizada(String sessionId) {
        ChatSession s = chatbot.findActiveSession(sessionId);
        if (s.getStep() != Step.DONE || s.getArea() == null) {
            throw new InvalidInputException(
                    "O pedido de contato fica disponível ao fim da busca por voluntárias no chatbot.");
        }
        if (s.getContactsSent() >= props.getContato().getLimitePorSessao()) {
            throw new TooManyRequestsException(
                    "Você já pediu contato a várias voluntárias nesta conversa. Aguarde o retorno delas.");
        }
        return s;
    }

    /** Só voluntárias visíveis no chatbot e que atendem a área escolhida na conversa. */
    private Voluntaria voluntariaDisponivel(Integer id, ChatSession sessao) {
        if (voluntarias.countVisivelComArea(id, sessao.getArea().name()) == 0) {
            throw new ResourceNotFoundException("Voluntária não disponível para este atendimento.");
        }
        return voluntarias.findById(id).orElseThrow();
    }

    private static String[] campos(String sessionId, Integer voluntariaId, String contato, String assunto,
                                   String corpo, boolean redigidoPorIa) {
        return new String[]{sessionId, String.valueOf(voluntariaId), contato, assunto, corpo,
                String.valueOf(redigidoPorIa)};
    }
}
