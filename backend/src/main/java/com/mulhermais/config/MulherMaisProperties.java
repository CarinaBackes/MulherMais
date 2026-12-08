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
    private CadastroVoluntaria cadastro = new CadastroVoluntaria();
    private Captcha captcha = new Captcha();
    private ValidacaoCfm validacaoCfm = new ValidacaoCfm();
    private Assinatura assinatura = new Assinatura();
    /** Consulta automática do registro profissional, por conselho (CRP, OAB, CRM). */
    private Map<Conselho, ConsultaConselho> validacao = new EnumMap<>(Conselho.class);

    @Data
    public static class Cors {
        /** Origens do front-end autorizadas a chamar a API (ex.: https://mulhermais.org). */
        private List<String> origensPermitidas = new ArrayList<>();
    }

    @Data
    public static class Admin {
        /** Token do painel da equipe (cabeçalho X-Admin-Token). Vazio = painel desligado. */
        private String token = "";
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

    /** Regras do cadastro "Seja voluntária": confirmação do e-mail e limites contra abuso. */
    @Data
    public static class CadastroVoluntaria {
        /** Segredo HMAC do código de confirmação do e-mail. Vazio = gerado ao iniciar. */
        private String segredoCodigo = "";
        /** Por quanto tempo o código enviado por e-mail vale. */
        private Duration validadeCodigo = Duration.ofMinutes(30);
        /** Tentativas erradas aceitas por código; depois é preciso pedir outro. */
        private int maxTentativasCodigo = 5;
        /** Intervalo mínimo entre dois envios de código para o mesmo cadastro. */
        private Duration intervaloReenvio = Duration.ofSeconds(60);
        /** Máximo de cadastros por endereço IP em uma hora. */
        private int limiteCadastrosPorHora = 5;
        /** Máximo de tentativas de confirmação e pedidos de reenvio por endereço IP em uma hora. */
        private int limiteConfirmacoesPorHora = 30;
        /** Validade da chave que libera o termo para a voluntária depois de confirmar o e-mail. */
        private Duration validadeChaveAcesso = Duration.ofHours(2);
    }

    /**
     * Conferência do termo de voluntariado assinado digitalmente. As autoridades certificadoras
     * confiáveis (gov.br) vêm em src/main/resources/assinatura/raizes; outras (ex.: ICP-Brasil)
     * podem ser acrescentadas aqui, como caminhos de arquivos .cer/.crt/.pem.
     */
    @Data
    public static class Assinatura {
        private List<String> certificadosExtras = new ArrayList<>();
        /** Tamanho máximo do PDF assinado. */
        private long tamanhoMaximoBytes = 10L * 1024 * 1024;
    }

    /** Cloudflare Turnstile (verificação "não sou um robô"). Sem segredo, fica desligado. */
    @Data
    public static class Captcha {
        /** Chave pública mostrada no site. */
        private String turnstileSiteKey = "";
        /** Chave secreta usada pela API para conferir o token. */
        private String turnstileSegredo = "";
        private String urlVerificacao = "https://challenges.cloudflare.com/turnstile/v0/siteverify";
        private Duration timeout = Duration.ofSeconds(10);
    }

    /**
     * Webservice de consulta de médicos do CFM (SOAP, exige chave fornecida pelo CFM mediante
     * convênio). Com a chave preenchida, o CRM é conferido por aqui. Confira os nomes da operação
     * e dos campos no manual que o CFM envia junto com a chave.
     */
    @Data
    public static class ValidacaoCfm {
        private String chave = "";
        private String url = "https://ws.cfm.org.br:8080/WebServiceConsultaMedicos/ServicoConsultaMedicos";
        private String namespace = "http://servico.cfm.org.br/";
        private String operacao = "Consultar";
        private String campoNome = "nome";
        private String campoSituacao = "situacao";
        private List<String> situacoesAtivas = new ArrayList<>(List.of("REGULAR", "ATIVO", "ATIVA"));
        private Duration timeout = Duration.ofSeconds(10);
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
