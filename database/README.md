# Banco de dados

PostgreSQL. As tabelas são criadas e atualizadas pela própria API com o
[Flyway](https://documentation.red-gate.com/flyway) ao subir; ninguém precisa rodar script na mão.

| Pasta / arquivo | O que é |
|---|---|
| `migrations/` | Migrações versionadas (`V1__...`, `V2__...`). **Nunca altere uma migração já aplicada**: crie a próxima (`V4__...`). |
| `seeds/` | Dados de exemplo fictícios. Só entram no perfil `dev` da API. |
| `consultas.sql` | Consultas úteis para a equipe (voluntárias visíveis, fila de aprovação, pedidos de contato). |

## Migrações

| Versão | Conteúdo |
|---|---|
| `V1__estrutura_inicial` | Estrutura original: estados, cidades, tipos de auxílio, voluntárias, modalidades online/presencial e `tb_registros_profissionais`. |
| `V2__fase2_voluntarias` | Fase 2: área médica; dados do formulário "Seja voluntária" (telefone, aceite do termo, aprovação da equipe); `tb_registros_profissionais` ganha chave primária, nomes de coluna padronizados e o status da conferência; `tb_solicitacao_contato` (registro dos pedidos de contato, **sem** o texto). |
| `V3__chatbot` | Perguntas e opções do chatbot (antes ficavam em `data.sql`) e as sessões de conversa. |

### Regra de visibilidade

Uma voluntária só aparece no chatbot quando o cadastro está `APROVADO` **e** ela tem um
registro profissional `VALIDADO` em `tb_registros_profissionais`.

### Banco que já existia antes da fase 2

Se o banco foi criado com o antigo `script.sql` (igual ao `V1`), marque essa versão como
aplicada na primeira vez que a API subir e o Flyway aplica só o `V2` em diante:

```bash
SPRING_FLYWAY_BASELINE_ON_MIGRATE=true SPRING_FLYWAY_BASELINE_VERSION=1 ./mvnw spring-boot:run
```

Se as tabelas antigas estão no schema `mulhermais` (e não no `public`), acrescente
`?currentSchema=mulhermais` ao `DB_URL`. Faça um backup antes (`pg_dump`). Voluntárias antigas ficam como `AGUARDANDO` e os registros já cadastrados ficam `PENDENTE`; a
equipe confere e aprova antes de elas voltarem a aparecer. O conselho de cada registro antigo
precisa estar escrito como `CRP`, `OAB` ou `CRM`, senão a V2 falha (corrija e rode de novo).

## Diagrama

<img width="1320" height="769" alt="Diagrama do banco" src="https://github.com/user-attachments/assets/0db72e67-41e8-4284-a418-e86ba3e257c0" />

O diagrama mostra a estrutura da V1, já com `tb_registros_profissionais`. A fase 2 acrescenta
as colunas de conferência nessa tabela, `tb_solicitacao_contato` (N:1 com `tb_voluntarios` e
`tb_auxilio`) e as tabelas do chatbot.
