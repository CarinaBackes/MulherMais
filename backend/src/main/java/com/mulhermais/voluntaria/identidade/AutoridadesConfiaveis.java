package com.mulhermais.voluntaria.identidade;

import com.mulhermais.config.MulherMaisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.TrustAnchor;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Certificados das autoridades certificadoras aceitas na assinatura do termo.
 *
 * <p>Lê os arquivos .cer/.crt/.pem de {@code src/main/resources/assinatura/certificados}
 * (cadeia do gov.br) e os listados em {@code mulhermais.assinatura.certificados-extras}.
 * Certificados autoassinados viram raízes confiáveis; os demais, intermediários.</p>
 */
@Component
public class AutoridadesConfiaveis {

    private static final Logger log = LoggerFactory.getLogger(AutoridadesConfiaveis.class);

    private final Set<TrustAnchor> raizes = new HashSet<>();
    private final List<X509Certificate> intermediarios = new ArrayList<>();

    public AutoridadesConfiaveis(MulherMaisProperties props) throws IOException, CertificateException {
        CertificateFactory fabrica = CertificateFactory.getInstance("X.509");
        var resolver = new PathMatchingResourcePatternResolver();
        for (String padrao : List.of("classpath*:assinatura/certificados/*.cer", "classpath*:assinatura/certificados/*.crt",
                "classpath*:assinatura/certificados/*.pem")) {
            for (Resource r : resolver.getResources(padrao)) {
                try (InputStream in = r.getInputStream()) {
                    adicionar(fabrica.generateCertificates(in), r.getFilename());
                }
            }
        }
        for (String caminho : props.getAssinatura().getCertificadosExtras()) {
            if (caminho == null || caminho.isBlank()) {
                continue;
            }
            try (InputStream in = Files.newInputStream(Path.of(caminho.trim()))) {
                adicionar(fabrica.generateCertificates(in), caminho);
            }
        }
        if (raizes.isEmpty()) {
            log.warn("Nenhuma autoridade certificadora confiável carregada: nenhum termo assinado será aceito.");
        } else {
            log.info("Assinatura do termo: {} raiz(es) e {} certificado(s) intermediário(s) carregados.",
                    raizes.size(), intermediarios.size());
        }
    }

    private void adicionar(Collection<? extends Certificate> certificados, String origem) {
        for (Certificate c : certificados) {
            if (!(c instanceof X509Certificate x)) {
                continue;
            }
            if (x.getSubjectX500Principal().equals(x.getIssuerX500Principal())) {
                raizes.add(new TrustAnchor(x, null));
            } else {
                intermediarios.add(x);
            }
            log.debug("Certificado carregado de {}: {}", origem, x.getSubjectX500Principal().getName());
        }
    }

    public VerificacaoAssinaturaPdf verificador() {
        return new VerificacaoAssinaturaPdf(Set.copyOf(raizes), List.copyOf(intermediarios));
    }

    public boolean isConfigurada() {
        return !raizes.isEmpty();
    }
}
