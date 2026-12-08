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

### Verificação da voluntária: pessoa real e dona do registro

A conferência do registro diz se o número existe e está ativo, mas não prova que quem está se
cadastrando é a dona dele: alguém poderia copiar o nome e o CRM de uma médica real e criar um
e-mail falso. Por isso o cadastro passa por mais três barreiras:

1. **Proteção contra robôs** (antes de salvar):
   - campo-armadilha invisível (`website`), que pessoas não veem e robôs costumam preencher;
   - limite de cadastros por endereço IP (`CADASTRO_LIMITE_POR_HORA`, 5 por hora);
   - verificação "não sou um robô" do Cloudflare Turnstile, ligada quando `TURNSTILE_SITE_KEY` e
     `TURNSTILE_SECRET` estão preenchidos. Ligada, ela também recusa o cadastro se a Cloudflare
     não responder.
2. **Confirmação do e-mail:** a API manda um código de 6 dígitos para o e-mail informado, e a
   voluntária digita esse código no site.
   - O código vale 30 minutos e aceita 5 tentativas erradas.
   - Um código novo só sai depois de 1 minuto.
   - O banco guarda só um HMAC do código, nunca o código em si.
   - Sem SMTP configurado, o cadastro fica indisponível (503), porque nenhum cadastro poderia
     ser confirmado.
3. **Identidade pelo gov.br:** depois de confirmar o e-mail, a voluntária baixa o termo de
   voluntariado em PDF, que traz um código único do cadastro (ex.: `MM-7K3P-Q9XA`). Ela assina o
   termo no [assinador do gov.br](https://assinador.iti.br/), que exige conta prata ou ouro, ou
   seja, identidade conferida pelo governo. Depois envia o PDF assinado. A API confere
   automaticamente se:
   - a assinatura digital é válida e cobre o documento inteiro, sem nada acrescentado depois;
   - o certificado foi emitido pela autoridade certificadora do gov.br e estava válido na data;
   - o PDF é o termo **deste** cadastro (tem o código único);
   - o nome do certificado é o mesmo nome do cadastro. Se o termo foi assinado por outra pessoa,
     é recusado com a explicação.

   Quem usa o registro de outra pessoa não consegue passar daqui sem entrar na conta gov.br
   dela. O termo também avisa que isso é crime (art. 307 do Código Penal).

A voluntária pode parar no meio e voltar depois: em "Continuar meu cadastro", informa o e-mail e
recebe um código novo.

**Certificados aceitos.** Os certificados da autoridade certificadora do gov.br ficam em
`backend/src/main/resources/assinatura/certificados/` (arquivos `.cer`, `.crt` ou `.pem`). Sem
nenhum certificado ali, a API não aceita termos assinados. O painel e o formulário avisam isso.
Dá para aceitar também certificados ICP-Brasil (e-CPF, certificado da OAB ou do CRM) apontando os
arquivos em `mulhermais.assinatura.certificados-extras`.

### Conferência do registro profissional

Ao receber o cadastro, a API tenta conferir o registro:

- registro **ativo** e **nome igual** ao informado → `VALIDADO`;
- qualquer outro caso (não encontrado, nome diferente, situação inativa, consulta fora do ar) → `PENDENTE`, para a equipe conferir.

**CRM pelo webservice do CFM.** O CFM oferece um webservice de consulta de médicos para instituições
conveniadas, com chave de acesso. Com `CFM_WS_CHAVE` preenchida, o CRM passa a ser conferido por
ele automaticamente. URL, operação e nomes dos campos ficam em `mulhermais.validacao-cfm` e devem
ser conferidos no manual que o CFM envia junto com a chave.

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

Site: `/#equipe` (pede o token `ADMIN_TOKEN`) · API: `/api/v1/admin/voluntarias` (cabeçalho `X-Admin-Token`)

- lista os cadastros por status (aguardando, aprovadas, reprovadas);
- mostra o registro, o resultado da consulta e o link da consulta oficial;
- mostra se o e-mail foi confirmado e quem assinou o termo pelo gov.br (ou por que a última tentativa foi recusada);
- avisa quando o nome no conselho é diferente do nome do certificado gov.br;
- marca o registro como `VALIDADO` ou `INVALIDO`, ou consulta de novo;
- aprova ou reprova o cadastro. O botão **Aprovar** só libera quando não há pendências, e a API
  também recusa: precisa de e-mail confirmado, identidade confirmada pelo gov.br, registro
  `VALIDADO` e, quando a consulta oficial trouxe o nome, o mesmo nome do certificado.

**Só aparecem no chatbot as voluntárias com e-mail e identidade confirmados, cadastro `APROVADO` e
registro `VALIDADO`.** Na conferência manual, a equipe confere se o nome no site do conselho é
exatamente o nome do certificado gov.br mostrado no painel.

## 2. "Quero que uma voluntária entre em contato comigo"

Site: no fim do chat, depois da lista de voluntárias · API: `POST /api/v1/contato/rascunho` e `POST /api/v1/contato/envio`

1. A usuária escolhe a voluntária, informa um **contato seguro** (e-mail ou telefone que só ela
   acessa) e, se quiser, um **resumo curto** (até 500 caracteres), e autoriza o envio.
2. A API redige o e-mail só com esses dados (nada da conversa com o chatbot é usado). Com a
   `ANTHROPIC_API_KEY` configurada, quem redige é um modelo de IA; sem a chave, ou se a resposta
   da IA não passar nas conferências (contato intacto, tamanho, sem lacunas), usa-se um texto padrão.
3. A usuária lê o texto completo e confirma.
4. O e-mail é enviado por SMTP para a voluntária, **exatamente** como foi exibido: a prévia é
   assinada (HMAC) e qualquer alteração ou atraso maior que 30 minutos invalida o envio.
5. Fica registrado apenas que houve um pedido (voluntária, área, data, status do envio e se a IA
   redigiu). **O texto do e-mail, o contato e o resumo não são guardados.**

Proteções contra abuso: no máximo 3 pedidos por conversa e 10 envios por hora por endereço IP.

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
