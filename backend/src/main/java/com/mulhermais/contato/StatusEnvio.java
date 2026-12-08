package com.mulhermais.contato;

/**
 * Resultado do pedido de contato.
 * ABERTO_NO_EMAIL: a usuária confirmou e o site abriu o e-mail dela para ela mesma enviar (atual).
 * ENVIADO, FALHOU e SIMULADO ficam para os registros da época em que o servidor enviava por SMTP.
 */
public enum StatusEnvio {
    ENVIADO, FALHOU, SIMULADO, ABERTO_NO_EMAIL
}
