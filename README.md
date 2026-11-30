# Mulher-Plus

## Front-end (React)

```bash
cd frontend
npm install
npm run dev
```

Abra `http://localhost:5173`. A aba **Ajuda** do menu abre o chat de acolhimento.

O chat usa a API do chatbot (`GET /api/v1/chatbot/start` e `POST /api/v1/chatbot/process`).
Em desenvolvimento, o Vite repassa as chamadas de `/api` para o back-end em
`http://localhost:8080`. Se a API não estiver rodando, o chat entra em modo
demonstração com os mesmos dados de exemplo do back-end.

Para apontar para outra URL de API, defina `VITE_API_URL` antes de rodar o Vite.

## Back-end

Requer Java 17+:

```bash
cd backend
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080` (documentação em `/swagger-ui.html` no perfil `dev`).

## Diagrama do banco
<<img width="1250" height="655" alt="image" src="<img width="1320" height="769" alt="image" src="https://github.com/user-attachments/assets/0db72e67-41e8-4284-a418-e86ba3e257c0" />
" />
/>

# Figma
FONTE PRINCIPAL: Inter
FONTE SECUNDÁRIA: Instrument Sans

Logo PNG:
<img width="1672" height="941" alt="logopng" src="https://github.com/user-attachments/assets/3b70bafc-9707-4408-8c31-6875103e63b3" />

Cores:
<img width="1600" height="1200" alt="Cores" src="https://github.com/user-attachments/assets/9f1eb545-8d9a-44e3-8b87-057723968956" />


Projeto:
https://www.figma.com/design/2WdavRLogiOKujOaSswNZC/Mulher-?node-id=0-1&t=N3ypRSZUz24M1kvu-1

Inspiração:
https://www.figma.com/design/uID5QoaY9PTYVCz9uhi1ZZ/MULHER---Copy-?node-id=0-1&t=WthN4n3IX4vT20ff-1
