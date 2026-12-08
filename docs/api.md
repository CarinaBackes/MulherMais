# API do Mulher+

Respostas reais capturadas com a API rodando no perfil `dev` (dados de exemplo fictícios).

Com a API no perfil `dev`, a documentação interativa fica em
`http://localhost:8080/swagger-ui.html` (especificação em `/v3/api-docs`). Fora do perfil `dev`
o Swagger fica desligado.

## Endpoints

| Método e caminho | Para quê |
|---|---|
| `GET /api/v1/chatbot/start` | Começa uma conversa e devolve o `sessionId` e a primeira pergunta. |
| `POST /api/v1/chatbot/process` | Envia a resposta: `optionId` quando `inputType = OPTION`, `payloadText` quando `TEXT`. |
| `POST /api/v1/contato/rascunho` | Pede o e-mail para a voluntária (conversa já finalizada). Devolve o texto para a usuária ler. |
| `POST /api/v1/contato/envio` | Confirma e envia o e-mail exatamente como no rascunho. |
| `GET /api/v1/voluntarias/cadastro/config` | Chave pública do captcha (vazia = desligado) e se a conferência de assinaturas está configurada. |
| `POST /api/v1/voluntarias` | Formulário "Seja voluntária". Envia o código de confirmação para o e-mail. |
| `POST /api/v1/voluntarias/confirmacao` | Confirma o e-mail: `{"email","codigo"}`. Devolve a `chaveAcesso` (vale 2 horas). |
| `POST /api/v1/voluntarias/confirmacao/reenvio` | Novo código (também para continuar o cadastro depois): `{"email"}`. |
| `GET /api/v1/voluntarias/termo` | Termo em PDF para assinar no gov.br. Cabeçalho `X-Chave-Acesso`. |
| `POST /api/v1/voluntarias/termo-assinado` | Envia o termo assinado (multipart, campo `arquivo`). Cabeçalho `X-Chave-Acesso`. |
| `GET /api/v1/localidades/estados` | Os 27 estados. |
| `GET /api/v1/localidades/estados/{uf}/cidades` | Cidades já cadastradas no estado. |
| `GET /api/v1/admin/voluntarias?status=` | Painel da equipe: lista cadastros (`AGUARDANDO`, `APROVADO`, `REPROVADO`). |
| `POST /api/v1/admin/voluntarias/{id}/validacao` | Conferência manual do registro: `{"status":"VALIDADO"\|"INVALIDO","observacao":"..."}`. |
| `POST /api/v1/admin/voluntarias/{id}/reconsulta` | Consulta o registro de novo no serviço configurado. |
| `POST /api/v1/admin/voluntarias/{id}/aprovacao` | Decisão: `{"status":"APROVADO"\|"REPROVADO","observacao":"..."}`. |

Os endpoints `/admin` exigem o cabeçalho `X-Admin-Token` (variável `ADMIN_TOKEN`; no perfil `dev`, `dev`).

### Ids das opções do chatbot

1 denúncia · 2 não sei · 3 psicológica · 4 jurídico · 12 médico · 5 voltar ao menu ·
6 online · 7 presencial · 8/10 procurar novamente · 9/11 procurar no online.

### Erros

Todos os erros têm o formato `{"timestamp", "status", "error", "message"}`, com a mensagem pronta
para mostrar na tela.

| Status | Quando |
|---|---|
| 400 | Dado inválido, opção que não vale nesta etapa, conversa já finalizada, rascunho alterado ou vencido. |
| 403 | Token da equipe ausente ou errado. |
| 404 | Sessão inexistente ou expirada (6 h), voluntária fora da lista desta conversa. |
| 409 | E-mail ou registro profissional já cadastrado. |
| 429 | Limite de pedidos de contato (3 por conversa, 10 por hora por IP). |
| 503 | Envio de e-mail não configurado (SMTP). |

## Exemplo: chatbot (jurídico, presencial)

```text
GET /api/v1/chatbot/start
200 {
  "sessionId": "a14535db-6013-4e98-8c7d-44e530ba5f87",
  "step": "ROOT",
  "inputType": "OPTION",
  "message": "No que podemos ajudar?",
  "options": [
    { "id": 1, "label": "Preciso fazer uma denúncia" },
    { "id": 2, "label": "Não sei" },
    { "id": 3, "label": "Preciso de ajuda psicológica" },
    { "id": 4, "label": "Preciso de auxílio jurídico" },
    { "id": 12, "label": "Preciso de atendimento médico" }
  ],
  "volunteers": [],
  "links": [],
  "finished": false
}

POST /api/v1/chatbot/process {"sessionId":"a14535db-…","optionId":4}
200 { "step": "MODALITY", "inputType": "OPTION", "message": "Como você prefere ser atendida?",
      "options": [ { "id": 6, "label": "Online" }, { "id": 7, "label": "Presencial" } ], … }

POST /api/v1/chatbot/process {"sessionId":"a14535db-…","optionId":7}
200 { "step": "STATE", "inputType": "TEXT",
      "message": "Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.", … }

POST /api/v1/chatbot/process {"sessionId":"a14535db-…","payloadText":"São Paulo"}
200 { "step": "CITY", "inputType": "TEXT", "message": "Qual é o nome da sua cidade?", … }

POST /api/v1/chatbot/process {"sessionId":"a14535db-…","payloadText":"sao paulo"}
200 {
  "sessionId": "a14535db-6013-4e98-8c7d-44e530ba5f87",
  "step": "DONE",
  "inputType": "NONE",
  "message": "Estas são as voluntárias disponíveis em São Paulo:",
  "options": [],
  "volunteers": [
    {
      "id": 4,
      "name": "Dra. Paula Ribeiro (exemplo)",
      "description": "Assistência jurídica presencial.",
      "email": "paula.ribeiro@voluntarias.example",
      "phone": "(11) 90000-0004",
      "city": "São Paulo"
    }
  ],
  "links": [],
  "finished": true
}
```

## Exemplo: pedido de contato

```text
POST /api/v1/contato/rascunho
{
  "sessionId": "a14535db-6013-4e98-8c7d-44e530ba5f87",
  "voluntariaId": 4,
  "contato": "contato.seguro@exemplo.example",
  "resumo": "Preciso de orientação sobre medida protetiva.",
  "autorizaEnvio": true
}
200 {
  "voluntariaId": 4,
  "nomeVoluntaria": "Dra. Paula Ribeiro (exemplo)",
  "contato": "contato.seguro@exemplo.example",
  "assunto": "Mulher+: pedido de contato (auxílio jurídico)",
  "corpo": "Olá, Dra. Paula Ribeiro (exemplo)!\n\nUma usuária do chatbot do Mulher+ pediu que você entre em contato com ela para auxílio jurídico.\n\nContato seguro informado por ela: contato.seguro@exemplo.example\n\nNas palavras dela, o que ela precisa: \"Preciso de orientação sobre medida protetiva.\"\n\nPor segurança, use somente esse contato e seja discreta: ela pode estar em situação de risco.\n\nObrigada pelo seu trabalho voluntário!\nEquipe Mulher+\n\n—\nMensagem enviada pelo Mulher+ a pedido da usuária, que leu e confirmou este texto. O Mulher+ não guarda o conteúdo desta mensagem.",
  "redigidoPorIa": false,
  "expiraEm": "2026-12-05T16:29:47.965737200Z",
  "token": "1796488187.ntjEaDg3ORfuvP-3k0NtmiMAvJRDTvARa_AGTLVNS1k"
}

POST /api/v1/contato/envio
{ "sessionId": "a14535db-…", "voluntariaId": 4, "contato": "…", "assunto": "…", "corpo": "…",
  "redigidoPorIa": false, "token": "1796488187.ntjE…" }
200 { "status": "SIMULADO", "mensagem": "Modo de teste: o envio foi simulado e nenhum e-mail saiu do servidor." }

POST /api/v1/contato/envio   (mesmo pedido, com o corpo alterado)
400 { "status": 400, "error": "Bad Request",
      "message": "Esta mensagem expirou ou foi alterada. Gere a mensagem de novo para enviar." }
```

Em produção, com SMTP configurado, o `status` é `ENVIADO` (ou `FALHOU`, se o provedor recusar).

## Exemplo: cadastro de voluntária

```text
POST /api/v1/voluntarias
{
  "nome": "Joana Prado Silva",
  "email": "joana.prado@voluntarias.example",
  "telefone": "(51) 90000-1000",
  "area": "JURIDICA",
  "numeroRegistro": "123456",
  "ufRegistro": "RS",
  "modalidades": ["ONLINE", "PRESENCIAL"],
  "cidades": [{ "uf": "RS", "cidade": "Pelotas" }],
  "descricao": "Advogada da família.",
  "aceiteTermo": true,
  "website": null,          (campo-armadilha: precisa vir vazio)
  "captchaToken": null      (token do Turnstile, quando ligado)
}
201 {
  "id": 9,
  "statusValidacao": "PENDENTE",
  "statusAprovacao": "AGUARDANDO",
  "mensagem": "Cadastro recebido! Enviamos um código de 6 dígitos para joana.prado@voluntarias.example. ...",
  "email": "joana.prado@voluntarias.example",
  "codigoEnviado": true,
  "validadeCodigoMinutos": 30,
  "codigoTeste": "384570"   (só no perfil dev, com envio de e-mail simulado)
}

POST /api/v1/voluntarias/confirmacao
{ "email": "joana.prado@voluntarias.example", "codigo": "000000" }
400 { "status": 400, "message": "Código incorreto. Restam 4 tentativas." }

POST /api/v1/voluntarias/confirmacao
{ "email": "joana.prado@voluntarias.example", "codigo": "384570" }
200 { "mensagem": "E-mail confirmado! Agora assine o termo de voluntariado pelo gov.br.",
      "chaveAcesso": "9.1796710000.Xy...", "identidadeConfirmada": false }

GET /api/v1/voluntarias/termo                X-Chave-Acesso: 9.1796710000.Xy...
200 (application/pdf) termo-voluntariado-mulhermais.pdf

POST /api/v1/voluntarias/termo-assinado      X-Chave-Acesso: ...   (multipart: arquivo=termo assinado)
400 { "message": "O termo foi assinado por FULANA DE TAL, mas o cadastro está no nome de Joana Prado Silva. ..." }
200 { "identidadeConfirmada": true, "nomeAssinante": "JOANA PRADO SILVA",
      "mensagem": "Identidade confirmada! O termo foi assinado por JOANA PRADO SILVA. ..." }

POST /api/v1/voluntarias   (mesmo e-mail de novo)
409 { "status": 409, "error": "Conflict", "message": "Já existe um cadastro com este e-mail." }
```

## Exemplo: painel da equipe

```text
GET /api/v1/admin/voluntarias?status=AGUARDANDO          (sem token)
403 { "status": 403, "error": "Forbidden", "message": "Token da equipe inválido." }

GET /api/v1/admin/voluntarias?status=AGUARDANDO          X-Admin-Token: dev
200 [
  {
    "id": 9,
    "nome": "Joana Prado Silva",
    "email": "joana.prado@voluntarias.example",
    "telefone": "(51) 90000-1000",
    "descricao": "Advogada da família.",
    "dataCadastro": "2026-12-05T12:59:48.184738",
    "statusAprovacao": "AGUARDANDO",
    "observacaoEquipe": null,
    "visivelNoChatbot": false,
    "areas": ["JURIDICA"],
    "online": true,
    "cidades": ["Pelotas/RS"],
    "registros": [
      {
        "id": 9,
        "conselho": "OAB",
        "numero": "123456",
        "uf": "RS",
        "statusValidacao": "PENDENTE",
        "nomeConsulta": null,
        "situacaoConsulta": null,
        "resultado": "Consulta automática à OAB não configurada: conferir manualmente em https://cna.oab.org.br/",
        "dataConsulta": null,
        "consultaOficial": "Cadastro Nacional dos Advogados — OAB",
        "urlConsultaOficial": "https://cna.oab.org.br/",
        "nomeConfereComAssinatura": null
      }
    ],
    "emailConfirmado": true,
    "dataEmailConfirmado": "2026-12-05T13:01:02.112",
    "identidadeConfirmada": false,
    "dataIdentidadeConfirmada": null,
    "nomeAssinante": null,
    "emissorAssinatura": null,
    "resultadoAssinatura": null,
    "podeAprovar": false,
    "pendenciasAprovacao": [
      "A identidade ainda não foi confirmada (termo não assinado pelo gov.br).",
      "O registro profissional ainda não foi validado."
    ]
  }
]

POST /api/v1/admin/voluntarias/9/aprovacao   X-Admin-Token: dev   {"status":"APROVADO"}
400 { "message": "Ainda não dá para aprovar: A identidade ainda não foi confirmada (termo não assinado pelo gov.br). O registro profissional ainda não foi validado." }
```
