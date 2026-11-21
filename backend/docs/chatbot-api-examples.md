# Exemplos da API do chatbot

Respostas reais capturadas com o app rodando (`./mvnw spring-boot:run`). Dados de voluntárias são fictícios.

## Documentação interativa (Swagger)

Com o app rodando no perfil `dev` (o padrão), a documentação fica disponível em:

| O quê | Endereço |
|---|---|
| Swagger UI (página interativa, com "Try it out") | http://localhost:8080/swagger-ui.html |
| Especificação OpenAPI em JSON | http://localhost:8080/v3/api-docs |

A página explica o passo a passo do fluxo, as etapas (`step`), os campos de requisição e resposta e os erros 400/404. Para testar: abra `GET /api/v1/chatbot/start`, clique em **Try it out → Execute**, copie o `sessionId` e use-o em `POST /api/v1/chatbot/process` com `optionId` (quando `inputType = OPTION`) ou `payloadText` (quando `TEXT`).

O Swagger fica **desligado** fora do perfil `dev` (por exemplo, `--spring.profiles.active=prod`); nesse caso os endereços acima retornam 404.

## Exemplos de requisição e resposta

Ids de opção (seed): 1 denúncia · 2 não sei · 3 psicológica · 4 jurídico · 5 voltar ao menu · 6 online · 7 presencial · 8/10 procurar novamente · 9/11 migrar para online.

Sequência abaixo: start → denúncia (fim) → "não sei" e voltar ao menu → psicológica + online → jurídico + presencial (UF inválida 400 → SP → cidade inexistente → procurar novamente → Campinas) → fluxo encerrado 400 → sessão inexistente 404 → opção inválida 400.

```text
### GET /start
{
    "sessionId": "6ffab2d8-bbac-4831-b722-4ad1b54b2adb",
    "step": "ROOT",
    "inputType": "OPTION",
    "message": "No que podemos ajudar?",
    "options": [
        {
            "id": 1,
            "label": "Preciso fazer uma denúncia"
        },
        {
            "id": 2,
            "label": "Não sei"
        },
        {
            "id": 3,
            "label": "Preciso de ajuda psicológica"
        },
        {
            "id": 4,
            "label": "Preciso de auxílio jurídico"
        }
    ],
    "volunteers": [],
    "links": [],
    "finished": false
}
### POST {"sessionId":"8abc31d0-8d98-4fcb-b3ef-07231d92c209","optionId":1}
{
  "sessionId": "8abc31d0-8d98-4fcb-b3ef-07231d92c209",
  "step": "DONE",
  "inputType": "NONE",
  "message": "Para denunciar, você pode registrar um boletim de ocorrência online na delegacia eletrônica do seu Estado. Em caso de perigo imediato, ligue para a Polícia: 190. Para orientação e denúncia de violência contra a mulher, ligue também para o 180. Veja o passo a passo no link abaixo.",
  "options": [],
  "volunteers": [],
  "links": [
    {
      "label": "Como funciona o boletim de ocorrência online",
      "url": "https://www.gov.br/pt-br/servicos/registrar-ocorrencia-policial-online"
    }
  ],
  "finished": true
}
[HTTP 200]
### POST {"sessionId":"54480c6f-4ef6-456f-bc0f-04c3613a0d5e","optionId":2}
{
  "sessionId": "54480c6f-4ef6-456f-bc0f-04c3613a0d5e",
  "step": "INFO",
  "inputType": "OPTION",
  "message": "O Mulher+ é um site que conecta mulheres a apoio e informação: você pode (1) fazer uma denúncia, com orientação para registrar boletim de ocorrência e telefones de emergência; (2) receber ajuda psicológica ou (3) auxílio jurídico, de forma online ou presencial, com voluntárias e entidades parceiras da sua cidade.",
  "options": [
    {
      "id": 5,
      "label": "Voltar ao menu principal"
    }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"54480c6f-4ef6-456f-bc0f-04c3613a0d5e","optionId":5}
{
  "sessionId": "54480c6f-4ef6-456f-bc0f-04c3613a0d5e",
  "step": "ROOT",
  "inputType": "OPTION",
  "message": "No que podemos ajudar?",
  "options": [
    {
      "id": 1,
      "label": "Preciso fazer uma denúncia"
    },
    {
      "id": 2,
      "label": "Não sei"
    },
    {
      "id": 3,
      "label": "Preciso de ajuda psicológica"
    },
    {
      "id": 4,
      "label": "Preciso de auxílio jurídico"
    }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"6560a8d8-b33b-4c58-a057-d3d0e919e0ac","optionId":3}
{
  "sessionId": "6560a8d8-b33b-4c58-a057-d3d0e919e0ac",
  "step": "MODALITY",
  "inputType": "OPTION",
  "message": "Como você prefere ser atendida?",
  "options": [
    {
      "id": 6,
      "label": "Online"
    },
    {
      "id": 7,
      "label": "Presencial"
    }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"6560a8d8-b33b-4c58-a057-d3d0e919e0ac","optionId":6}
{
  "sessionId": "6560a8d8-b33b-4c58-a057-d3d0e919e0ac",
  "step": "DONE",
  "inputType": "NONE",
  "message": "Estas são as voluntárias e entidades disponíveis para atendimento online:",
  "options": [],
  "volunteers": [
    {
      "name": "Dra. Ana Souza (exemplo)",
      "description": "Psicóloga voluntária, atendimento por vídeo.",
      "email": "ana.souza@exemplo.org",
      "phone": "(11) 90000-0001",
      "city": null
    }
  ],
  "links": [],
  "finished": true
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","optionId":4}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "MODALITY",
  "inputType": "OPTION",
  "message": "Como você prefere ser atendida?",
  "options": [
    {
      "id": 6,
      "label": "Online"
    },
    {
      "id": 7,
      "label": "Presencial"
    }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","optionId":7}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "STATE",
  "inputType": "TEXT",
  "message": "Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.",
  "options": [],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","payloadText":"XX"}
{
  "timestamp": "2026-11-03T00:03:30.920638758Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Estado inválido: \"XX\". Informe uma sigla (ex.: SP) ou o nome do Estado."
}
[HTTP 400]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","payloadText":"sp"}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "CITY",
  "inputType": "TEXT",
  "message": "Qual é o nome da sua cidade?",
  "options": [],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","payloadText":"Sorocaba"}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "CITY_RETRY",
  "inputType": "OPTION",
  "message": "Não encontramos essa cidade. Confira a grafia e tente novamente. Você também pode buscar em cidades vizinhas ou optar pelo atendimento online.",
  "options": [
    {
      "id": 8,
      "label": "Procurar novamente"
    },
    {
      "id": 9,
      "label": "Procurar por opções na modalidade à distância"
    }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","optionId":8}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "CITY",
  "inputType": "TEXT",
  "message": "Qual é o nome da sua cidade?",
  "options": [],
  "volunteers": [],
  "links": [],
  "finished": false
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","payloadText":"campinas"}
{
  "sessionId": "92f37464-55a4-4709-beb9-cb68ba3d504b",
  "step": "DONE",
  "inputType": "NONE",
  "message": "Estas são as voluntárias e entidades parceiras disponíveis em Campinas:",
  "options": [],
  "volunteers": [
    {
      "name": "Coletivo Justiça Para Elas (exemplo)",
      "description": "Atendimento jurídico presencial.",
      "email": "coletivo@justica.exemplo.org",
      "phone": "(19) 90000-0006",
      "city": "Campinas"
    }
  ],
  "links": [],
  "finished": true
}
[HTTP 200]
### POST {"sessionId":"92f37464-55a4-4709-beb9-cb68ba3d504b","optionId":1}
{
  "timestamp": "2026-11-03T00:03:31.150277118Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Este atendimento já foi finalizado. Chame GET /api/v1/chatbot/start para recomeçar."
}
[HTTP 400]
### POST {"sessionId":"inexistente","optionId":1}
{
  "timestamp": "2026-11-03T00:03:31.198313819Z",
  "status": 404,
  "error": "Not Found",
  "message": "Sessão não encontrada: inexistente"
}
[HTTP 404]
### POST {"sessionId":"5252baeb-b555-4bbb-9d75-8b43051671c6","optionId":99}
{
  "timestamp": "2026-11-03T00:03:31.298456066Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Opção inválida para esta etapa: 99"
}
[HTTP 400]
```
