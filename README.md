# Mulher+

Plataforma que acolhe mulheres em situação de violência e as conecta a informação e a
profissionais voluntárias (psicólogas, advogadas e médicas) com registro profissional conferido.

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
- aceita o token `dev` no painel da equipe.

> **Use o perfil `dev` só com o banco local (Docker ou H2), nunca no banco real:** ele cadastra
> voluntárias fictícias que aparecem no chat.

### 2. Site (front-end)

```bash
cd frontend
npm install
npm run dev
```

Abra `http://localhost:5173`. O Vite repassa as chamadas de `/api` para `http://localhost:8080`.
Se a API não estiver rodando, o chat entra em **modo demonstração** com os mesmos dados de exemplo.
Para usar outra URL de API, defina `VITE_API_URL` antes de rodar o Vite.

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

A API roda **sem perfil** (`java -jar backend.jar`) e lê a configuração de variáveis de ambiente.
Copie [`.env.example`](.env.example) e preencha:

| Variável | Para quê |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão com o PostgreSQL. |
| `ADMIN_TOKEN` | Token do painel da equipe. Sem ele, o painel fica bloqueado. |
| `CORS_ORIGINS` | Endereço do site que pode chamar a API. |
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
