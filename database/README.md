# Banco de dados

PostgreSQL. As tabelas são criadas e atualizadas pela própria API com o
[Flyway](https://documentation.red-gate.com/flyway) ao subir; ninguém precisa rodar script na mão.

| Pasta / arquivo | O que é |
|---|---|
| `migrations/` | Migrações versionadas (`V1__...`, `V2__...`). **Nunca altere uma migração já aplicada**: crie a próxima (`V5__...`). |
| `seeds/` | Dados de exemplo fictícios. Só entram no perfil `dev` da API. |
| `consultas.sql` | Consultas úteis para a equipe (voluntárias visíveis, fila de aprovação, pedidos de contato). |

## Migrações

| Versão | Conteúdo |
|---|---|
| `V1__estrutura_inicial` | Estrutura original: estados, cidades, tipos de auxílio, voluntárias, modalidades online/presencial e `tb_registros_profissionais`. |
| `V2__fase2_voluntarias` | Fase 2: área médica; dados do formulário "Seja voluntária" (telefone, aceite do termo, aprovação da equipe); `tb_registros_profissionais` ganha chave primária e o status da conferência (as colunas originais da equipe continuam com o mesmo nome); `tb_solicitacao_contato` (registro dos pedidos de contato, **sem** o texto). |
| `V3__chatbot` | Perguntas e opções do chatbot (antes ficavam em `data.sql`) e as sessões de conversa. |
| `V4__verificacao_voluntaria` | Verificação da voluntária. `tb_voluntarios` ganha colunas para a confirmação do e-mail por código (`fl_email_confirmado`, HMAC do código, tentativas) e para a identidade pelo termo assinado no gov.br (`ds_codigo_termo`, `fl_identidade_confirmada`, `nm_assinante`, `ds_emissor_assinatura`, `ds_resultado_assinatura`). Só acrescenta colunas. |

### Regra de visibilidade

Uma voluntária só aparece no chatbot quando o cadastro está `APROVADO` **e** ela tem um
registro profissional `VALIDADO` em `tb_registros_profissionais`.

### Banco que já existia antes da fase 2

Se o banco foi criado com o `script.sql` da fase 1, ele já tem a estrutura da `V1`. Na primeira
vez que a API subir nele, marque a `V1` como aplicada para o Flyway rodar só da `V2` em diante.

1. Faça um backup (`pg_dump`).
2. Gere o pacote da API e rode **sem o perfil `dev`** (o perfil `dev` carrega as voluntárias de
   exemplo, que são fictícias e já aparecem no chat):

   ```bash
   cd backend
   ./mvnw -DskipTests package
   java -jar target/backend-0.2.0-SNAPSHOT.jar --spring.flyway.baseline-on-migrate=true --spring.flyway.baseline-version=1
   ```

   Com as variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` apontando para o banco. Se as tabelas
   estão no schema `mulhermais` (e não no `public`), acrescente `?currentSchema=mulhermais` ao `DB_URL`.

Depois disso as opções `baseline` não são mais necessárias.

O que acontece com os dados: voluntárias já cadastradas ficam `AGUARDANDO` e os registros
profissionais ficam `PENDENTE`, então ninguém aparece no chat até a equipe conferir e aprovar.
Estados, cidades e tipos de auxílio são mantidos.

A `V2` só falha se `tb_registros_profissionais` já tiver dados fora do padrão: o conselho tem
que ser `CRP`, `OAB` ou `CRM` (maiúsculas e espaços são ajustados sozinhos), o número com até
20 caracteres, e sem o mesmo registro repetido. No PostgreSQL a migração é desfeita por inteiro
se falhar; corrija os dados e rode de novo.

## Diagrama

<img width="1320" height="769" alt="Diagrama do banco" src="https://github.com/user-attachments/assets/0db72e67-41e8-4284-a418-e86ba3e257c0" />

O diagrama mostra a estrutura da V1, já com `tb_registros_profissionais`. A fase 2 acrescenta
as colunas de conferência nessa tabela, `tb_solicitacao_contato` (N:1 com `tb_voluntarios` e
`tb_auxilio`) e as tabelas do chatbot.
