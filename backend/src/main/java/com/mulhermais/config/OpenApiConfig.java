package com.mulhermais.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mulherMaisOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Mulher+ — API do Chatbot")
                .version("v1")
                .description("""
                        API que conduz a conversa do chatbot do Mulher+. O **back-end controla o fluxo**; \
                        o front só desenha o que a API devolve e envia a resposta da usuária.

                        ## Como usar (passo a passo)
                        1. Chame `GET /api/v1/chatbot/start`. Guarde o `sessionId` devolvido.
                        2. Mostre o `message` e, conforme o `inputType`:
                           - `OPTION`: desenhe um botão por item de `options` e, ao clicar, envie o `id` em `optionId`;
                           - `TEXT`: mostre um campo de texto e envie o que a usuária digitou em `payloadText`;
                           - `NONE`: não há entrada (fim do fluxo).
                        3. Chame `POST /api/v1/chatbot/process` com `sessionId` + `optionId` **ou** `payloadText`.
                        4. Repita o passo 2 com a nova resposta até `finished = true`. \
                        Para recomeçar, chame `/start` de novo.

                        Quando houver, mostre também `volunteers` (voluntárias) e `links`.

                        ## Etapas (`step`)
                        `ROOT` (menu inicial) → `INFO` (explicação, volta ao menu) ou `MODALITY` (online/presencial) \
                        → `STATE` (UF) → `CITY` (cidade) → `CITY_RETRY` (cidade não encontrada ou sem voluntárias) \
                        → `DONE` (fim). A denúncia e o atendimento online também terminam em `DONE`.

                        ## Erros
                        Todos seguem o formato `{timestamp, status, error, message}`. \
                        `400`: entrada inválida (mostre o `message` à usuária) ou fluxo já encerrado; \
                        `404`: `sessionId` inexistente (chame `/start`).
                        """));
    }
}
