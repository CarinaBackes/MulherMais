package com.mulhermais.chatbot.service;

import com.mulhermais.chatbot.dto.*;
import com.mulhermais.chatbot.model.*;
import com.mulhermais.chatbot.repository.ChatSessionRepository;
import com.mulhermais.chatbot.repository.OptionRepository;
import com.mulhermais.chatbot.repository.QuestionRepository;
import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ResourceNotFoundException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.localidade.Cidade;
import com.mulhermais.localidade.Estado;
import com.mulhermais.localidade.LocalidadeService;
import com.mulhermais.voluntaria.Voluntaria;
import com.mulhermais.voluntaria.VoluntariaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Máquina de estados do fluxo do chatbot. */
@Service
@Transactional
public class ChatbotService {

    private static final int MAX_TEXT_LENGTH = 100;

    private final QuestionRepository questions;
    private final OptionRepository options;
    private final ChatSessionRepository sessions;
    private final LocalidadeService localidades;
    private final VoluntariaRepository voluntarias;
    private final MulherMaisProperties props;

    public ChatbotService(QuestionRepository questions, OptionRepository options, ChatSessionRepository sessions,
                          LocalidadeService localidades, VoluntariaRepository voluntarias,
                          MulherMaisProperties props) {
        this.questions = questions;
        this.options = options;
        this.sessions = sessions;
        this.localidades = localidades;
        this.voluntarias = voluntarias;
        this.props = props;
    }

    public ChatbotResponseDTO start() {
        ChatSession session = new ChatSession();
        session.setId(UUID.randomUUID().toString());
        sessions.save(session);
        return ask(session, "ROOT", Step.ROOT, InputType.OPTION);
    }

    public ChatbotResponseDTO process(ChatbotRequestDTO req) {
        ChatSession session = findActiveSession(req.sessionId());

        return switch (session.getStep()) {
            case ROOT -> onRoot(session, option(req, Set.of(OptionAction.REPORT, OptionAction.UNSURE,
                    OptionAction.PSYCHOLOGICAL, OptionAction.LEGAL, OptionAction.MEDICAL)));
            case INFO -> onInfo(session, option(req, Set.of(OptionAction.BACK_TO_MENU)));
            case MODALITY -> onModality(session, option(req, Set.of(OptionAction.ONLINE, OptionAction.IN_PERSON)));
            case STATE -> onState(session, text(req, "Informe a sigla ou o nome do Estado."));
            case CITY -> onCity(session, text(req, "Informe o nome da cidade."));
            case CITY_RETRY -> onCityRetry(session, option(req, Set.of(OptionAction.SEARCH_AGAIN,
                    OptionAction.SWITCH_TO_ONLINE)));
            case DONE -> throw new InvalidInputException(
                    "Este atendimento já foi finalizado. Chame GET /api/v1/chatbot/start para recomeçar.");
        };
    }

    /** Sessão existente e ainda dentro do prazo (também usada pelo pedido de contato). */
    public ChatSession findActiveSession(String sessionId) {
        ChatSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sessão não encontrada: " + sessionId));
        LocalDateTime limite = LocalDateTime.now().minus(props.getChatbot().getSessaoExpiraEm());
        if (session.getUpdatedAt() != null && session.getUpdatedAt().isBefore(limite)) {
            // A limpeza periódica (ChatSessionCleanup) apaga a sessão expirada.
            throw new ResourceNotFoundException("Esta conversa expirou. Comece um novo atendimento.");
        }
        return session;
    }

    // ---------- transições ----------

    private ChatbotResponseDTO onRoot(ChatSession s, Option chosen) {
        switch (chosen.getAction()) {
            case REPORT:
                return finish(s, "REPORT");
            case UNSURE:
                s.setStep(Step.INFO);
                return ask(s, "UNSURE", Step.INFO, InputType.OPTION);
            default:
                s.setArea(chosen.getAction().area());
        }
        s.setStep(Step.MODALITY);
        return ask(s, "MODALITY", Step.MODALITY, InputType.OPTION);
    }

    private ChatbotResponseDTO onInfo(ChatSession s, Option chosen) {
        s.reset();
        return ask(s, "ROOT", Step.ROOT, InputType.OPTION);
    }

    private ChatbotResponseDTO onModality(ChatSession s, Option chosen) {
        if (chosen.getAction() == OptionAction.ONLINE) {
            return onlineResult(s);
        }
        s.setStep(Step.STATE);
        return ask(s, "STATE", Step.STATE, InputType.TEXT);
    }

    private ChatbotResponseDTO onState(ChatSession s, String input) {
        Estado state = localidades.buscarEstado(input)
                .orElseThrow(() -> new InvalidInputException(
                        "Estado inválido: \"" + input + "\". Informe uma sigla (ex.: SP) ou o nome do Estado."));
        s.setStateId(state.getId());
        s.setStep(Step.CITY);
        return ask(s, "CITY", Step.CITY, InputType.TEXT);
    }

    private ChatbotResponseDTO onCity(ChatSession s, String input) {
        Estado state = localidades.listarEstados().stream()
                .filter(e -> e.getId().equals(s.getStateId())).findFirst()
                .orElseThrow(() -> new IllegalStateException("Estado da sessão não encontrado"));
        Cidade city = localidades.buscarCidade(state, input).orElse(null);

        if (city == null) {
            return retryMenu(s, "CITY_NOT_FOUND");
        }
        List<Voluntaria> found = voluntarias.findVisiveisPresencial(s.getArea().name(), city.getId());
        if (found.isEmpty()) {
            return retryMenu(s, "NO_VOLUNTEERS");
        }
        Question q = question("IN_PERSON_RESULT");
        s.setStep(Step.DONE);
        String cityName = city.getNome();
        return response(s, Step.DONE, InputType.NONE, q.getMessage().replace("%s", cityName), q,
                found.stream().map(v -> toDto(v, cityName)).toList(), true);
    }

    private ChatbotResponseDTO onCityRetry(ChatSession s, Option chosen) {
        if (chosen.getAction() == OptionAction.SWITCH_TO_ONLINE) {
            return onlineResult(s);
        }
        s.setStep(Step.CITY);
        return ask(s, "CITY", Step.CITY, InputType.TEXT);
    }

    // ---------- respostas ----------

    private ChatbotResponseDTO onlineResult(ChatSession s) {
        List<Voluntaria> found = voluntarias.findVisiveisOnline(s.getArea().name());
        Question q = question("ONLINE_RESULT");
        s.setStep(Step.DONE);
        String message = found.isEmpty()
                ? "No momento não há voluntárias disponíveis para atendimento online. Tente novamente mais tarde."
                : q.getMessage();
        return response(s, Step.DONE, InputType.NONE, message, q,
                found.stream().map(v -> toDto(v, null)).toList(), true);
    }

    private ChatbotResponseDTO retryMenu(ChatSession s, String code) {
        s.setStep(Step.CITY_RETRY);
        return ask(s, code, Step.CITY_RETRY, InputType.OPTION);
    }

    private ChatbotResponseDTO finish(ChatSession s, String code) {
        s.setStep(Step.DONE);
        return ask(s, code, Step.DONE, InputType.NONE, true);
    }

    private ChatbotResponseDTO ask(ChatSession s, String code, Step step, InputType type) {
        return ask(s, code, step, type, false);
    }

    private ChatbotResponseDTO ask(ChatSession s, String code, Step step, InputType type, boolean finished) {
        Question q = question(code);
        return response(s, step, type, q.getMessage(), q, List.of(), finished);
    }

    private ChatbotResponseDTO response(ChatSession s, Step step, InputType type, String message, Question q,
                                        List<VolunteerDTO> vols, boolean finished) {
        List<OptionDTO> opts = q.getOptions().stream().map(o -> new OptionDTO(o.getId(), o.getLabel())).toList();
        List<LinkDTO> links = q.getLinkUrl() == null ? List.of()
                : List.of(new LinkDTO(q.getLinkLabel(), q.getLinkUrl()));
        return new ChatbotResponseDTO(s.getId(), step, type, message, opts, vols, links, finished);
    }

    // ---------- utilitários ----------

    private Option option(ChatbotRequestDTO req, Set<OptionAction> allowed) {
        if (req.optionId() == null) {
            throw new InvalidInputException("Selecione uma das opções (optionId é obrigatório nesta etapa).");
        }
        return options.findById(req.optionId())
                .filter(o -> allowed.contains(o.getAction()))
                .orElseThrow(() -> new InvalidInputException(
                        "Opção inválida para esta etapa: " + req.optionId()));
    }

    private String text(ChatbotRequestDTO req, String blankMessage) {
        String t = req.payloadText() == null ? "" : req.payloadText().trim();
        if (t.isEmpty()) {
            throw new InvalidInputException(blankMessage);
        }
        if (t.length() > MAX_TEXT_LENGTH) {
            throw new InvalidInputException("Texto muito longo (máximo " + MAX_TEXT_LENGTH + " caracteres).");
        }
        return t;
    }

    private Question question(String code) {
        return questions.findByCode(code)
                .orElseThrow(() -> new IllegalStateException("Pergunta não cadastrada: " + code));
    }

    private VolunteerDTO toDto(Voluntaria v, String city) {
        return new VolunteerDTO(v.getId(), v.getNome(), v.getDescricao(), v.getEmail(), v.getTelefone(), city);
    }
}
