package com.mulhermais.voluntaria.admin;

import com.mulhermais.common.ForbiddenException;
import com.mulhermais.config.MulherMaisProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Exige o token da equipe (cabeçalho X-Admin-Token) em /api/v1/admin/**. */
@Component
public class AdminAuth implements HandlerInterceptor {

    public static final String HEADER = "X-Admin-Token";

    private final MulherMaisProperties props;

    public AdminAuth(MulherMaisProperties props) {
        this.props = props;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true; // pré-requisição CORS
        }
        verificar(request.getHeader(HEADER));
        return true;
    }

    void verificar(String token) {
        String esperado = props.getAdmin().getToken();
        if (esperado == null || esperado.isBlank()) {
            throw new ForbiddenException("Painel da equipe desativado: defina ADMIN_TOKEN no servidor.");
        }
        if (token == null || !MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("Token da equipe inválido.");
        }
    }
}
