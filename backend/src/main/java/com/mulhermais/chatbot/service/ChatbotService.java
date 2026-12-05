package com.mulhermais.chatbot.service;

import com.mulhermais.chatbot.dto.*;
import com.mulhermais.chatbot.exception.InvalidInputException;
import com.mulhermais.chatbot.exception.ResourceNotFoundException;
import com.mulhermais.chatbot.model.*;
import com.mulhermais.chatbot.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Máquina de estados do fluxo do chatbot. */
@Service
@Transactional
public class ChatbotService {

    private static final int MAX_TEXT_LENGTH = 100;

    private final QuestionRepository questions;
    private final OptionRepository options;
    private final StateRepository states;
    private final CityRepository cities;
    private final VolunteerRepository volunteers;
    private final ChatSessionRepository sessions;

    public ChatbotService(QuestionRepository questions, OptionRepository options, StateRepository states,
                          CityRepository cities, VolunteerRepository volunteers, ChatSessionRepository sessions) {
        this.questions = questions;
        this.options = options;
        this.states = states;
        this.cities = cities;
        this.volunteers = volunteers;
        this.sessions = sessions;
    }

    public ChatbotResponseDTO start() {
        ChatSession session = new ChatSession();
        session.setId(UUID.randomUUID().toString());
        sessions.save(session);
        return ask(session, "ROOT", Step.ROOT, InputType.OPTION);
    }

    public ChatbotResponseDTO process(ChatbotRequestDTO req) {
        ChatSession session = sessions.findById(req.sessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Sessão não encontrada: " + req.sessionId()));

        return switch (session.getStep()) {
            case ROOT -> onRoot(session, option(req, Set.of(OptionAction.REPORT, OptionAction.UNSURE,
                    OptionAction.PSYCHOLOGICAL, OptionAction.LEGAL)));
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

    // ---------- transições ----------

    private ChatbotResponseDTO onRoot(ChatSession s, Option chosen) {
        switch (chosen.getAction()) {
            case REPORT:
                return finish(s, "REPORT");
            case UNSURE:
                s.setStep(Step.INFO);
                return ask(s, "UNSURE", Step.INFO, InputType.OPTION);
            case PSYCHOLOGICAL:
                s.setServiceType(ServiceType.PSYCHOLOGICAL);
                break;
            default:
                s.setServiceType(ServiceType.LEGAL);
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
        String wanted = normalize(input);
        State state = states.findAll().stream()
                .filter(st -> normalize(st.getUf()).equals(wanted) || normalize(st.getName()).equals(wanted))
                .findFirst()
                .orElseThrow(() -> new InvalidInputException(
                        "Estado inválido: \"" + input + "\". Informe uma sigla (ex.: SP) ou o nome do Estado."));
        s.setStateId(state.getId());
        s.setStep(Step.CITY);
        return ask(s, "CITY", Step.CITY, InputType.TEXT);
    }

    private ChatbotResponseDTO onCity(ChatSession s, String input) {
        String wanted = normalize(input);
        City city = cities.findByStateId(s.getStateId()).stream()
                .filter(c -> normalize(c.getName()).equals(wanted))
                .findFirst().orElse(null);

        if (city == null) {
            return retryMenu(s, "CITY_NOT_FOUND");
        }
        List<Volunteer> found = volunteers.findByServiceTypeAndCityIdOrderByName(s.getServiceType(), city.getId());
        if (found.isEmpty()) {
            return retryMenu(s, "NO_VOLUNTEERS");
        }
        Question q = question("IN_PERSON_RESULT");
        s.setStep(Step.DONE);
        return response(s, Step.DONE, InputType.NONE, q.getMessage().formatted(city.getName()), q,
                found.stream().map(this::toDto).toList(), true);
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
        List<Volunteer> found = volunteers.findByServiceTypeAndRemoteTrueOrderByName(s.getServiceType());
        Question q = question("ONLINE_RESULT");
        s.setStep(Step.DONE);
        String message = found.isEmpty()
                ? "No momento não há voluntárias disponíveis para atendimento online. Tente novamente mais tarde."
                : q.getMessage();
        return response(s, Step.DONE, InputType.NONE, message, q,
                found.stream().map(this::toDto).toList(), true);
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

    private VolunteerDTO toDto(Volunteer v) {
        return new VolunteerDTO(v.getName(), v.getDescription(), v.getEmail(), v.getPhone(),
                v.getCity() == null ? null : v.getCity().getName());
    }

    /** Ignora acentos, caixa e espaços extras ("São  Paulo" == "sao paulo"). */
    static String normalize(String s) {
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
