package com.mulhermais.config;

import com.mulhermais.voluntaria.Conselho;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Configurações próprias do Mulher+ (prefixo {@code mulhermais} no application.yml). */
@Data
@ConfigurationProperties("mulhermais")
public class MulherMaisProperties {

    private Cors cors = new Cors();
    private Admin admin = new Admin();
    private Chatbot chatbot = new Chatbot();
    private Ia ia = new Ia();
    private Contato contato = new Contato();
    /** Consulta automática do registro profissional, por conselho (CRP, OAB, CRM). */
    private Map<Conselho, ConsultaConselho> validacao = new EnumMap<>(Conselho.class);

    @Data
    public static class Cors {
        /** Origens do front-end autorizadas a chamar a API (ex.: https://mulhermais.org). */
        private List<String> origensPermitidas = new ArrayList<>();
    }

    @Data
    public static class Admin {
        /**
         * Chave individual de cada pessoa da equipe, no formato {@code Nome:chave,Nome:chave}
         * (ex.: {@code Maria:...,Andre:...,Carina:...}). Enviada no cabeçalho X-Admin-Token.
         * Vazio (e sem {@link #token}) = painel desligado.
         */
        private String tokens = "";
        /** Formato antigo: uma chave só para toda a equipe (aparece como "Equipe"). Prefira {@link #tokens}. */
        private String token = "";
        /** Tentativas com chave errada, por endereço IP, antes do bloqueio. */
        private int maxTentativas = 5;
        /** Por quanto tempo o endereço fica bloqueado depois de errar a chave demais. */
        private Duration bloqueio = Duration.ofMinutes(15);
    }

    @Data
    public static class Chatbot {
        /** Conversas paradas há mais tempo que isto são apagadas. */
        private Duration sessaoExpiraEm = Duration.ofHours(6);
    }

    @Data
    public static class Ia {
        /** Chave da API da Anthropic. Vazia = o e-mail é montado por um modelo de texto fixo. */
        private String apiKey = "";
        private String modelo = "claude-opus-5-5";
        private Duration timeout = Duration.ofSeconds(60);
    }

    @Data
    public static class Contato {
        /** Remetente dos e-mails enviados às voluntárias. */
        private String remetente = "";
        /** Sem SMTP configurado, registra o envio como SIMULADO em vez de falhar (só desenvolvimento). */
        private boolean simularEnvio = false;
        /** Segredo HMAC que garante que o texto enviado é o mesmo que a usuária viu. Vazio = gerado ao iniciar. */
        private String segredoAssinatura = "";
        /** Validade do rascunho mostrado à usuária. */
        private Duration validadeRascunho = Duration.ofMinutes(30);
        /** Máximo de e-mails por conversa do chatbot. */
        private int limitePorSessao = 3;
        /** Máximo de e-mails por endereço IP em uma hora. */
        private int limitePorHora = 10;
    }

    /**
     * Endpoint JSON de consulta de um conselho profissional.
     * Ex.: url = https://api.exemplo/registro?numero={numero}&uf={uf}, campoNome = dados.nome.
     */
    @Data
    public static class ConsultaConselho {
        private String url = "";
        /** Cabeçalho Authorization enviado na consulta (opcional). */
        private String autorizacao = "";
        /** Caminho (separado por pontos) do nome da profissional na resposta JSON. */
        private String campoNome = "nome";
        /** Caminho (separado por pontos) da situação do registro na resposta JSON. */
        private String campoSituacao = "situacao";
        /** Valores de situação que contam como registro ativo (sem diferenciar maiúsculas). */
        private List<String> situacoesAtivas = new ArrayList<>(List.of("ATIVO", "ATIVA", "REGULAR"));
        private Duration timeout = Duration.ofSeconds(10);
    }
}
