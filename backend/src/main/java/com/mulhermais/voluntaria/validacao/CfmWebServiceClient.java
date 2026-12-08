package com.mulhermais.voluntaria.validacao;

import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.config.MulherMaisProperties.ValidacaoCfm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Consulta de CRM pelo webservice oficial do CFM (SOAP). O CFM fornece a chave de acesso por
 * convênio; com {@code mulhermais.validacao-cfm.chave} preenchida, o CRM passa a ser conferido
 * automaticamente. Operação, namespace e nomes dos campos são configuráveis: confira-os no
 * manual que o CFM envia junto com a chave.
 */
@Component
public class CfmWebServiceClient {

    private static final Logger log = LoggerFactory.getLogger(CfmWebServiceClient.class);

    private final MulherMaisProperties props;
    private final RestClient.Builder builder;
    private final boolean aplicarTempoLimite;

    @Autowired
    public CfmWebServiceClient(MulherMaisProperties props) {
        this(props, RestClient.builder(), true);
    }

    /** Usado nos testes para ligar um servidor HTTP simulado. */
    CfmWebServiceClient(MulherMaisProperties props, RestClient.Builder builder) {
        this(props, builder, false);
    }

    private CfmWebServiceClient(MulherMaisProperties props, RestClient.Builder builder, boolean aplicarTempoLimite) {
        this.props = props;
        this.builder = builder;
        this.aplicarTempoLimite = aplicarTempoLimite;
    }

    public boolean isConfigurado() {
        String chave = props.getValidacaoCfm().getChave();
        return chave != null && !chave.isBlank();
    }

    public ResultadoConsulta consultar(String numero, String uf) {
        ValidacaoCfm cfg = props.getValidacaoCfm();
        String corpo = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ser="%s">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <ser:%s>
                      <crm>%s</crm>
                      <uf>%s</uf>
                      <chave>%s</chave>
                    </ser:%s>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(xml(cfg.getNamespace()), cfg.getOperacao(), xml(numero), xml(uf), xml(cfg.getChave()),
                cfg.getOperacao());
        try {
            String resposta = cliente(cfg).post().uri(cfg.getUrl())
                    .contentType(new MediaType("text", "xml", StandardCharsets.UTF_8))
                    .header("SOAPAction", "\"\"")
                    .body(corpo)
                    .retrieve()
                    .body(String.class);
            return interpretar(resposta, cfg);
        } catch (RestClientException e) {
            log.warn("Webservice do CFM indisponível: {}", e.getMessage());
            return ResultadoConsulta.indisponivel("Webservice do CFM indisponível no momento.");
        }
    }

    static ResultadoConsulta interpretar(String xml, ValidacaoCfm cfg) {
        if (xml == null || xml.isBlank()) {
            return ResultadoConsulta.indisponivel("Webservice do CFM não respondeu.");
        }
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            // Sem DTD nem entidades externas (proteção contra XXE).
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            Document doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            if (primeiro(doc, "Fault") != null) {
                String motivo = primeiro(doc, "faultstring");
                return ResultadoConsulta.indisponivel("O webservice do CFM recusou a consulta"
                        + (motivo == null ? "." : ": " + motivo));
            }
            String nome = primeiro(doc, cfg.getCampoNome());
            if (nome == null || nome.isBlank()) {
                return ResultadoConsulta.naoEncontrado();
            }
            String situacao = primeiro(doc, cfg.getCampoSituacao());
            String sit = situacao == null ? "" : situacao.trim();
            boolean ativo = cfg.getSituacoesAtivas().stream()
                    .anyMatch(s -> s.trim().toUpperCase(Locale.ROOT).equals(sit.toUpperCase(Locale.ROOT)));
            return ResultadoConsulta.encontrado(nome.trim(), sit.isEmpty() ? null : sit, ativo);
        } catch (Exception e) {
            log.warn("Resposta do webservice do CFM em formato inesperado: {}", e.getMessage());
            return ResultadoConsulta.indisponivel("Resposta do webservice do CFM em formato inesperado.");
        }
    }

    /** Texto do primeiro elemento com esse nome local (ignora o prefixo de namespace). */
    private static String primeiro(Document doc, String nomeLocal) {
        NodeList nos = doc.getElementsByTagNameNS("*", nomeLocal);
        if (nos.getLength() == 0) {
            return null;
        }
        Node n = nos.item(0);
        return n.getTextContent();
    }

    private RestClient cliente(ValidacaoCfm cfg) {
        if (!aplicarTempoLimite) {
            return builder.build();
        }
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(cfg.getTimeout());
        fabrica.setReadTimeout(cfg.getTimeout());
        return builder.clone().requestFactory(fabrica).build();
    }

    private static String xml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
