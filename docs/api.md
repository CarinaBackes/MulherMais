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
| `POST /api/v1/voluntarias` | Formulário "Seja voluntária". |
| `GET /api/v1/localidades/estados` | Os 27 estados. |
| `GET /api/v1/localidades/estados/{uf}/cidades` | Cidades já cadastradas no estado. |
| `GET /api/v1/admin/voluntarias/sessao` | Diz de quem é a chave: `{"nome":"Andre"}`. |
| `GET /api/v1/admin/voluntarias?status=` | Painel da equipe: lista cadastros (`AGUARDANDO`, `APROVADO`, `REPROVADO`). |
| `POST /api/v1/admin/voluntarias/{id}/validacao` | Conferência manual do registro: `{"status":"VALIDADO"\|"INVALIDO","observacao":"..."}`. |
| `POST /api/v1/admin/voluntarias/{id}/reconsulta` | Consulta o registro de novo no serviço configurado. |
| `POST /api/v1/admin/voluntarias/{id}/aprovacao` | Decisão: `{"status":"APROVADO"\|"REPROVADO","observacao":"..."}`. |

Os endpoints `/admin` exigem o cabeçalho `X-Admin-Token` com a chave de uma pessoa da equipe (variável `ADMIN_TOKENS`; no perfil `dev`, `dev-maria`, `dev-andre` ou `dev-carina`). Depois de 5 chaves erradas seguidas, o endereço fica bloqueado por 15 minutos (`429`).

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
  "emailVoluntaria": "paula.ribeiro@voluntarias.example",
  "contato": "contato.seguro@exemplo.example",
  "assunto": "Mulher+: pedido de contato (auxílio jurídico)",
  "corpo": "Olá, Dra. Paula Ribeiro (exemplo)!\n\nUma usuária do chatbot do Mulher+ pediu que você entre em contato com ela para auxílio jurídico.\n\nContato seguro informado por ela: contato.seguro@exemplo.example\n\nNas palavras dela, o que ela precisa: \"Preciso de orientação sobre medida protetiva.\"\n\nPor segurança, use somente esse contato e seja discreta: ela pode estar em situação de risco.\n\nObrigada pelo seu trabalho voluntário!\nEquipe Mulher+\n\n—\nMensagem preparada pelo Mulher+ e enviada pela própria usuária, do e-mail dela. O Mulher+ não guarda o conteúdo desta mensagem.",
  "redigidoPorIa": false,
  "expiraEm": "2026-12-05T16:29:47.965737200Z",
  "token": "1796488187.ntjEaDg3ORfuvP-3k0NtmiMAvJRDTvARa_AGTLVNS1k"
}

POST /api/v1/contato/envio
{ "sessionId": "a14535db-…", "voluntariaId": 4, "contato": "…", "assunto": "…", "corpo": "…",
  "redigidoPorIa": false, "token": "1796488187.ntjE…" }
200 {
  "status": "ABERTO_NO_EMAIL",
  "mensagem": "Assim que você enviar pelo seu e-mail, Dra. Paula Ribeiro (exemplo) recebe a mensagem e vai falar com você pelo contato que você informou.",
  "para": "paula.ribeiro@voluntarias.example",
  "assunto": "Mulher+: pedido de contato (auxílio jurídico)",
  "corpo": "Olá, Dra. Paula Ribeiro (exemplo)! …"
}

POST /api/v1/contato/envio   (mesmo pedido, com o corpo alterado)
400 { "status": 400, "error": "Bad Request",
      "message": "Esta mensagem expirou ou foi alterada. Gere a mensagem de novo para enviar." }
```

O servidor não envia e-mails. Com a resposta do `/envio`, o site mostra os botões "Abrir no Gmail",
"Abrir no Outlook" e "Outro app de e-mail", já preenchidos, e a usuária envia da própria conta.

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
  "aceiteTermo": true
}
201 {
  "id": 9,
  "statusValidacao": "PENDENTE",
  "statusAprovacao": "AGUARDANDO",
  "mensagem": "Cadastro recebido! Não conseguimos conferir seu registro automaticamente, então a equipe Mulher+ vai conferir manualmente na consulta oficial (Cadastro Nacional dos Advogados — OAB) antes de aprovar. Você passa a aparecer no chatbot depois dessa conferência."
}

POST /api/v1/voluntarias   (mesmo e-mail de novo)
409 { "status": 409, "error": "Conflict", "message": "Já existe um cadastro com este e-mail." }
```

## Exemplo: painel da equipe

```text
GET /api/v1/admin/voluntarias?status=AGUARDANDO          (sem token)
403 { "status": 403, "error": "Forbidden", "message": "Chave da equipe inválida." }

GET /api/v1/admin/voluntarias?status=AGUARDANDO          X-Admin-Token: dev-andre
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
        "urlConsultaOficial": "https://cna.oab.org.br/"
      }
    ]
  }
]
```
