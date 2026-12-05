package com.mulhermais.config;

import com.mulhermais.voluntaria.admin.AdminAuth;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Token do painel da equipe e CORS para quando o front-end é publicado em outro domínio (VITE_API_URL).
 * Em desenvolvimento o Vite repassa /api para a API, então o CORS nem é usado.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final MulherMaisProperties props;
    private final AdminAuth adminAuth;

    public WebConfig(MulherMaisProperties props, AdminAuth adminAuth) {
        this.props = props;
        this.adminAuth = adminAuth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuth).addPathPatterns("/api/v1/admin/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        var origens = props.getCors().getOrigensPermitidas().stream()
                .map(String::trim).filter(o -> !o.isEmpty()).toArray(String[]::new);
        if (origens.length == 0) {
            return;
        }
        registry.addMapping("/api/**")
                .allowedOrigins(origens)
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type", "X-Admin-Token")
                .maxAge(3600);
    }
}
