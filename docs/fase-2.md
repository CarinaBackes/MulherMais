# Fase 2: o que mudou

Resumo do que foi implementado a partir do documento de continuidade da fase 2.

## 1. Página "Seja voluntária"

Site: `/#voluntaria` · API: `POST /api/v1/voluntarias`

O formulário pede nome completo, e-mail, telefone (opcional), área de atuação, número do
registro e UF, modalidades (online e/ou presencial), cidades atendidas (se presencial), uma
apresentação curta (opcional) e o aceite do termo de voluntariado.

| Área | Conselho | Consulta oficial |
|---|---|---|
| Ajuda psicológica | CRP | [Cadastro Nacional do CFP](https://cadastro.cfp.org.br/) |
| Auxílio jurídico | OAB | [CNA da OAB](https://cna.oab.org.br/) |
| Atendimento médico | CRM | [Busca por Médicos do CFM](https://portal.cfm.org.br/busca-medicos/) |

Todo cadastro novo entra como `AGUARDANDO` aprovação.

### Conferência do registro profissional

Ao receber o cadastro, a API tenta conferir o registro:

- registro **ativo** e **nome igual** ao informado → `VALIDADO`;
- qualquer outro caso (não encontrado, nome diferente, situação inativa, consulta fora do ar) → `PENDENTE`, para a equipe conferir.

As páginas públicas do CFP, do CFM e da OAB são feitas para pessoas (têm captcha) e não oferecem
API aberta. Por isso a consulta automática é **configurável**: quando o projeto conseguir acesso a
um serviço de consulta (convênio com o conselho, webservice com chave etc.), basta informar a URL
e os campos da resposta em `mulhermais.validacao.<CRP|OAB|CRM>` no `application.yml`:

```yaml
mulhermais:
  validacao:
    CRM:
      url: https://servico.exemplo/crm?numero={numero}&uf={uf}
      autorizacao: Bearer ${CRM_API_TOKEN}
      campo-nome: dados.nome          # caminho do campo no JSON de resposta
      campo-situacao: dados.situacao
      situacoes-ativas: [ATIVO, REGULAR]
```

Sem essa configuração, todo registro fica `PENDENTE` e a equipe confere manualmente no site
oficial (o painel mostra o link) e marca o resultado.

### Painel da equipe

Site: `/#equipe` (pede a chave da pessoa) · API: `/api/v1/admin/voluntarias` (cabeçalho `X-Admin-Token`)

O site não tem login. Cada pessoa da equipe tem a **própria chave**, definida no servidor:

```text
ADMIN_TOKENS=Maria:<chave da Maria>,Andre:<chave do Andre>,Carina:<chave da Carina>
```

- o painel mostra quem entrou ("Entrou como Andre");
- cada conferência, aprovação ou reprovação fica gravada em `tb_historico_equipe` com o nome e a hora;
- 5 chaves erradas seguidas bloqueiam o endereço por 15 minutos;
- sem uso por 30 minutos, o painel sai sozinho;
- para tirar o acesso de alguém, apague a parte `Nome:chave` dela e reinicie a API.

Gerar uma chave (PowerShell), uma vez para cada pessoa:

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b).TrimEnd('=').Replace('+','-').Replace('/','_')
```

No perfil `dev` as chaves são `dev-maria`, `dev-andre` e `dev-carina` (só para testar no computador).

- lista os cadastros por status (aguardando, aprovadas, reprovadas);
- mostra o registro, o resultado da consulta e o link da consulta oficial;
- marca o registro como `VALIDADO` ou `INVALIDO`, ou consulta de novo;
- aprova ou reprova o cadastro;
- mostra quem aprovou ou reprovou e o histórico de ações da equipe.

**Só aparecem no chatbot as voluntárias com cadastro `APROVADO` e registro `VALIDADO`.**

## 2. "Quero que uma voluntária entre em contato comigo"

Site: no fim do chat, depois da lista de voluntárias · API: `POST /api/v1/contato/rascunho` e `POST /api/v1/contato/envio`

1. A usuária escolhe a voluntária, informa um **contato seguro** (e-mail ou telefone que só ela
   acessa) e, se quiser, um **resumo curto** (até 500 caracteres), e autoriza incluí-los na mensagem.
2. A API redige o e-mail só com esses dados (nada da conversa com o chatbot é usado). Com a
   `ANTHROPIC_API_KEY` configurada, quem redige é um modelo de IA; sem a chave, ou se a resposta
   da IA não passar nas conferências (contato intacto, tamanho, sem lacunas), usa-se um texto padrão.
3. A usuária lê o texto completo e confirma.
4. O site abre o **e-mail da própria usuária** já preenchido (destinatário, assunto e texto), com
   os botões "Abrir no Gmail", "Abrir no Outlook" e "Outro app de e-mail". Ela clica em Enviar e a
   mensagem sai do endereço dela direto para a voluntária, que responde para ela. O servidor
   **não envia e-mails** (não precisa de SMTP). A prévia é assinada (HMAC): texto alterado ou
   confirmado depois de 30 minutos é recusado.
5. Fica registrado apenas que houve um pedido (voluntária, área, data, status `ABERTO_NO_EMAIL` e
   se a IA redigiu). **O texto do e-mail, o contato e o resumo não são guardados.**

Proteções contra abuso: no máximo 3 pedidos por conversa e 10 por hora por endereço IP.

## 3. Banco de dados em PostgreSQL

Antes, a API usava H2 em memória e perdia tudo a cada reinício. Agora:

- PostgreSQL em produção e em desenvolvimento (`docker compose up -d`);
- tabelas criadas e versionadas pelo Flyway a partir de `database/migrations`;
- a tabela `tb_registros_profissionais` (CRP/OAB/CRM + UF, ligada à voluntária), criada pela
  equipe no `script.sql`, ganhou chave primária e o resultado da conferência; nova tabela
  `tb_solicitacao_contato`; perguntas, opções e sessões do chatbot também passaram para o banco;
- H2 continua disponível só para testes e para rodar rápido (`-Dspring-boot.run.profiles=dev,h2`).

Detalhes em [database/README.md](../database/README.md).

## 4. Atendimento médico no chatbot

Nova opção "Preciso de atendimento médico" (id 12) no menu inicial, com o mesmo fluxo
online/presencial das outras áreas.

## 5. "Quem somos" e "Projetos"

As seções deixaram de ser "em breve" e descrevem o que a plataforma faz hoje (chat, rede de
voluntárias conferidas, guia do boletim de ocorrência) e seus princípios (sigilo, profissionais
conferidas, gratuidade). Histórico e equipe do projeto ainda precisam ser escritos por quem
conhece essa história.

## Segurança da usuária

- O chat não guarda o que a usuária digita, e o pedido de contato só envia o que ela autorizou.
- No site publicado, se a API estiver fora do ar, o chat avisa e mostra os telefones 190 e 180,
  em vez de mostrar voluntárias de exemplo.

## Correções feitas na revisão

- Senha, usuário e endereço do banco estavam em `consultas.sql`. Foram removidos do arquivo, mas
  **continuam no histórico do Git: troque essa senha**.
- `script.sql`: cidades inseridas com o id fixo 21 (dependia da ordem de inserção dos estados) e um `SELECT` de conferência no meio do script.
- O tamanho do texto no chat era conferido antes de remover os espaços das pontas.
- Sessões do chat nunca expiravam; agora expiram em 6 horas e são apagadas.
- O perfil `dev` (Swagger aberto, dados de exemplo) era o padrão também em produção; agora só vale
  no `spring-boot:run`.
- A API não tinha CORS configurado para o site.
- Imagem quebrada no README e arquivo CSS sem uso no front-end.
- Faltava o arquivo de configuração do Maven Wrapper (`backend/.mvn/wrapper/maven-wrapper.properties`),
  então `./mvnw` não funcionava; também faltavam os `.gitignore`.
- O texto da página inicial citava "abrigo", que o chat não oferece.
