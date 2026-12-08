# Diagrama do banco do Mulher+

Como fica o banco depois das migrações V1 a V4. As tabelas da fase 1 mantêm os nomes de
tabela e de coluna originais; a fase 2 só acrescenta colunas, restrições e tabelas novas.

## Tabelas das voluntárias (fases 1 e 2)

```mermaid
erDiagram
    tb_estado {
        int id_estado PK
        varchar uf_estado UK "2"
        varchar nm_estado "fase 2"
    }
    tb_cidade {
        int id_cidade PK
        int id_estado FK
        varchar nm_cidade "300"
    }
    tb_auxilio {
        int id_auxilio PK
        varchar nm_auxilio UK "500"
        varchar ds_auxilio "500"
        varchar cd_auxilio UK "fase 2: PSICOLOGICA, JURIDICA, MEDICA"
    }
    tb_voluntarios {
        int id_voluntario PK
        varchar nm_voluntario "500"
        varchar ds_voluntario "500, opcional na fase 2"
        varchar email UK "300"
        varchar telefone "fase 2"
        boolean fl_aceite_termo "fase 2"
        timestamp dt_aceite_termo "fase 2"
        timestamp dt_cadastro "fase 2"
        varchar st_aprovacao "fase 2: AGUARDANDO, APROVADO, REPROVADO"
        timestamp dt_aprovacao "fase 2"
        varchar ds_observacao_equipe "fase 2"
        boolean fl_email_confirmado "V4: código por e-mail"
        timestamp dt_email_confirmado "V4"
        varchar ds_codigo_confirmacao "V4: HMAC do código"
        timestamp dt_codigo_enviado "V4"
        int nr_tentativas_codigo "V4"
        varchar ds_codigo_termo "V4: código impresso no termo"
        boolean fl_identidade_confirmada "V4: termo assinado no gov.br"
        timestamp dt_identidade_confirmada "V4"
        varchar nm_assinante "V4: nome do certificado"
        varchar ds_emissor_assinatura "V4"
        varchar ds_resultado_assinatura "V4"
    }
    tb_auxilio_voluntario {
        int id_auxilio PK, FK
        int id_voluntario PK, FK
    }
    tb_modalidade_online {
        int id_auxilio PK, FK
        int id_voluntario PK, FK
    }
    tb_modalidade_presencial {
        int id_auxilio PK, FK
        int id_voluntario PK, FK
        int id_cidade PK, FK
    }
    tb_registros_profissionais {
        int id_registro_profissional PK "PK criada na fase 2"
        varchar nm__registro_profissional "conselho: CRP, OAB ou CRM"
        varchar num__registro_profissional "número do registro"
        int id_estado FK "UF do registro"
        int id_voluntario FK
        varchar st_validacao "fase 2: PENDENTE, VALIDADO, INVALIDO"
        varchar nm_consulta "fase 2"
        varchar ds_situacao_consulta "fase 2"
        varchar ds_resultado "fase 2"
        timestamp dt_consulta "fase 2"
    }
    tb_solicitacao_contato {
        int id_solicitacao PK "fase 2"
        int id_voluntario FK
        int id_auxilio FK
        timestamp dt_solicitacao
        varchar st_envio "ENVIADO, FALHOU, SIMULADO"
        boolean fl_redigido_por_ia
    }

    tb_estado ||--o{ tb_cidade : "tem"
    tb_estado ||--o{ tb_registros_profissionais : "UF do registro"
    tb_voluntarios ||--o{ tb_registros_profissionais : "tem"
    tb_auxilio ||--o{ tb_auxilio_voluntario : ""
    tb_voluntarios ||--o{ tb_auxilio_voluntario : "oferece"
    tb_auxilio_voluntario ||--o| tb_modalidade_online : "atende online"
    tb_auxilio_voluntario ||--o{ tb_modalidade_presencial : "atende presencial"
    tb_cidade ||--o{ tb_modalidade_presencial : "em"
    tb_voluntarios ||--o{ tb_solicitacao_contato : "recebe"
    tb_auxilio ||--o{ tb_solicitacao_contato : "área"
```

## Tabelas do chatbot (V3)

```mermaid
erDiagram
    tb_chat_pergunta {
        int id_pergunta PK
        varchar cd_pergunta UK "ROOT, MODALITY, STATE..."
        varchar ds_mensagem "texto que o chat mostra"
        varchar ds_link_rotulo "opcional"
        varchar ds_link_url "opcional"
    }
    tb_chat_opcao {
        int id_opcao PK "id fixo, usado pelo site"
        int id_pergunta FK
        varchar ds_rotulo "texto do botão"
        int nr_ordem "ordem do botão"
        varchar cd_acao "o que a API faz ao clicar"
    }
    tb_chat_sessao {
        varchar id_sessao PK "UUID da conversa"
        varchar cd_etapa "em que ponto a conversa está"
        varchar cd_area "PSICOLOGICA, JURIDICA ou MEDICA"
        int id_estado "estado escolhido"
        int nr_contatos_enviados "limite de 3 pedidos"
        timestamp dt_criacao
        timestamp dt_atualizacao "apagada após 6 h"
    }
    tb_estado {
        int id_estado PK
    }

    tb_chat_pergunta ||--o{ tb_chat_opcao : "tem botões"
    tb_estado |o..o{ tb_chat_sessao : "id_estado (sem FK)"
```

## Caminho da conversa

Cada caixa é uma linha de `tb_chat_pergunta` (pelo `cd_pergunta`); cada seta com número é uma
linha de `tb_chat_opcao` (pelo `id_opcao`).

```mermaid
flowchart TD
    ROOT["ROOT<br/>No que podemos ajudar?"]
    REPORT["REPORT<br/>Como denunciar + link do B.O.<br/>(fim)"]
    UNSURE["UNSURE<br/>O que é o Mulher+"]
    MODALITY["MODALITY<br/>Online ou presencial?"]
    STATE["STATE<br/>Qual estado? (texto)"]
    CITY["CITY<br/>Qual cidade? (texto)"]
    CNF["CITY_NOT_FOUND<br/>Cidade não encontrada"]
    NOV["NO_VOLUNTEERS<br/>Sem voluntárias na cidade"]
    ONLINE["ONLINE_RESULT<br/>Lista de voluntárias online<br/>(fim)"]
    PRES["IN_PERSON_RESULT<br/>Lista de voluntárias da cidade<br/>(fim)"]

    ROOT -- "1 denúncia" --> REPORT
    ROOT -- "2 não sei" --> UNSURE
    UNSURE -- "5 voltar ao menu" --> ROOT
    ROOT -- "3 psicológica / 4 jurídico / 12 médico" --> MODALITY
    MODALITY -- "6 online" --> ONLINE
    MODALITY -- "7 presencial" --> STATE
    STATE --> CITY
    CITY -- "cidade com voluntárias" --> PRES
    CITY -- "cidade não existe" --> CNF
    CITY -- "cidade sem voluntárias" --> NOV
    CNF -- "8 procurar novamente" --> CITY
    CNF -- "9 online" --> ONLINE
    NOV -- "10 procurar novamente" --> CITY
    NOV -- "11 online" --> ONLINE
```

Nas listas finais só aparecem voluntárias com cadastro `APROVADO` e registro `VALIDADO` que
oferecem a área escolhida (e, no presencial, atendem a cidade).
