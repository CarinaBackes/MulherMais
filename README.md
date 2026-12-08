# Mulher+

Plataforma que acolhe mulheres em situação de violência e as conecta a informação e a
profissionais voluntárias (psicólogas, advogadas e médicas) com registro profissional conferido.

## Como iniciar (jeito rápido)

1. Instale, se ainda não tiver:
   - **Java 21 (JDK)**: https://adoptium.net/ (no Windows: `winget install EclipseAdoptium.Temurin.21.JDK`);
   - **Node.js LTS**: https://nodejs.org/ (no Windows: `winget install OpenJS.NodeJS.LTS`).
2. Baixe o projeto (botão **Code → Download ZIP** no GitHub) e descompacte.
3. Dentro da pasta descompactada:
   - **Windows:** clique duas vezes em **`iniciar.bat`**. Se o Windows avisar que o arquivo veio
     da internet, clique em "Mais informações → Executar assim mesmo";
   - **Linux/macOS:** no terminal, `bash iniciar.sh`.

O script confere o Java e o Node, instala o que falta do site e abre duas janelas: a API e o site.
Quando tudo estiver pronto, o navegador abre em `http://localhost:5173`. **A primeira vez leva
alguns minutos** (precisa de internet para baixar as dependências); depois é rápido.

| Endereço | Página |
|---|---|
| `http://localhost:5173/#ajuda` | Chat de acolhimento |
| `http://localhost:5173/#voluntaria` | Cadastro "Seja voluntária" |
| `http://localhost:5173/#equipe` | Painel da equipe (chaves de teste: `dev-maria`, `dev-andre`, `dev-carina`) |

Esse é o **modo local de demonstração**: banco em memória com voluntárias fictícias (os dados
somem ao fechar), e-mails apenas simulados. Nada é gravado no banco real. Para parar, feche as
janelas "Mulher+ API" e "Mulher+ Site" (no Linux/macOS, `Ctrl+C`).

## Estrutura do repositório

| Pasta | O que tem |
|---|---|
| [`frontend/`](frontend) | Site em React + Vite: página inicial, chat de acolhimento, cadastro "Seja voluntária" e painel da equipe. |
| [`backend/`](backend) | API em Spring Boot (Java 17+): chatbot, cadastro e conferência de voluntárias, pedido de contato por e-mail. |
| [`database/`](database) | Migrações do PostgreSQL (Flyway), dados de exemplo e consultas úteis. Veja o [README do banco](database/README.md). |
| [`docs/`](docs) | [O que entrou na fase 2](docs/fase-2.md) e [exemplos da API](docs/api.md). |

## Como rodar em desenvolvimento

### 1. API (back-end)

Requer Java 17 ou mais novo. O jeito mais rápido usa um banco em memória (os dados somem ao parar):

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,h2
```

Para usar o PostgreSQL (os dados ficam salvos), suba o banco com Docker e rode no perfil `dev`:

```bash
docker compose up -d            # na raiz do repositório
cd backend
./mvnw spring-boot:run          # perfil dev, conecta em localhost:5432/mulhermais
```

A API sobe em `http://localhost:8080`, cria as tabelas sozinha e, no perfil `dev`:

- carrega voluntárias de exemplo (fictícias);
- abre a documentação interativa em `http://localhost:8080/swagger-ui.html`;
- **simula** o envio de e-mails (nada sai do servidor);
- aceita as chaves de teste `dev-maria`, `dev-andre` e `dev-carina` no painel da equipe.

> **Use o perfil `dev` só com o banco local (Docker ou H2), nunca no banco real:** ele cadastra
> voluntárias fictícias que aparecem no chat.

### 2. Site (front-end)

```bash
cd frontend
npm install
npm run dev
```

Abra `http://localhost:5173`. O Vite repassa as chamadas de `/api` para `http://localhost:8080`.
Se a API não estiver rodando, o chat entra em **modo demonstração** com os mesmos dados de exemplo
(só no `npm run dev`). No site publicado (`npm run build`), sem a API o chat mostra um aviso com os
telefones 190 e 180, e nunca voluntárias fictícias; para publicar uma versão de demonstração sem
API, gere o build com `VITE_MODO_DEMO=true`. Para usar outra URL de API, defina `VITE_API_URL`.

| Endereço | Página |
|---|---|
| `/#ajuda` | Chat de acolhimento |
| `/#voluntaria` | Cadastro "Seja voluntária" |
| `/#equipe` | Painel da equipe (conferência e aprovação das voluntárias) |

### Testes

```bash
cd backend && ./mvnw test      # inclui um teste em PostgreSQL real (sobe um servidor temporário, sem Docker)
cd frontend && npm run build
```

## Produção

1. Copie [`.env.example`](.env.example) para `.env` e preencha (tabela abaixo).
2. Clique duas vezes em `gerar-pacote.bat`. Ele monta a pasta `pacote/` com a API
   (`mulhermais.jar`), que também serve as páginas do site, o `.env` e os scripts para ligar.
3. Faça o backup do banco (`pg_dump`). Na primeira vez a API cria e atualiza as tabelas.
4. Na pasta `pacote/` (ou numa cópia dela no servidor), clique duas vezes em
   `iniciar-servidor.bat` (Linux: `bash iniciar-servidor.sh`). O site fica em
   `http://<servidor>:8080/` e o painel da equipe em `http://<servidor>:8080/#equipe`.
   Na internet, publique com HTTPS (por exemplo, atrás de um nginx).

O `iniciar-servidor` lê o `.env` da pasta do pacote; variáveis do sistema têm prioridade.
O modo de teste (`iniciar.bat`) nunca lê o `.env`. Para atualizar, rode `gerar-pacote.bat`
de novo: ele troca a API e o site e mantém o `.env` do pacote. Detalhes em `servidor/LEIA-ME.txt`.

| Variável | Para quê |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão com o PostgreSQL. |
| `ADMIN_TOKENS` | Uma chave por pessoa da equipe: `Maria:chave,Andre:chave,Carina:chave`. Sem ela, o painel fica bloqueado. Veja [docs/fase-2.md](docs/fase-2.md#painel-da-equipe). |
| `SPRING_FLYWAY_BASELINE_ON_MIGRATE`, `SPRING_FLYWAY_BASELINE_VERSION` | Só na primeira vez num banco que já existia antes (veja [database/README.md](database/README.md#banco-que-já-existia-antes-da-fase-2)). |
| `SERVER_PORT` | Porta do servidor (padrão 8080). |
| `CORS_ORIGINS` | Só se o site ficar em outro endereço que a API. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `MAIL_FROM` | Envio dos pedidos de contato por e-mail (SMTP). Sem SMTP, o pedido de contato responde que o serviço está indisponível. |
| `CONTATO_SEGREDO` | Assina a prévia do e-mail para garantir que o texto enviado é o que a usuária leu. |
| `ANTHROPIC_API_KEY` | Opcional. Com a chave, a IA redige o e-mail; sem ela, usa um texto padrão. |

A conferência automática do registro profissional precisa de acesso a um serviço de consulta
(veja [docs/fase-2.md](docs/fase-2.md#conferência-do-registro-profissional)). Sem isso, cada
cadastro fica pendente e a equipe confere no site oficial do conselho pelo painel.

## Design (Figma)

- Fonte principal: Inter · Fonte secundária: Instrument Sans
- Projeto: https://www.figma.com/design/2WdavRLogiOKujOaSswNZC/Mulher-?node-id=0-1&t=N3ypRSZUz24M1kvu-1
- Inspiração: https://www.figma.com/design/uID5QoaY9PTYVCz9uhi1ZZ/MULHER---Copy-?node-id=0-1&t=WthN4n3IX4vT20ff-1

Logo:

<img width="1672" height="941" alt="Logo do Mulher+" src="https://github.com/user-attachments/assets/3b70bafc-9707-4408-8c31-6875103e63b3" />

Cores:

<img width="1600" height="1200" alt="Paleta de cores do Mulher+" src="https://github.com/user-attachments/assets/9f1eb545-8d9a-44e3-8b87-057723968956" />
