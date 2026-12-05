import { apiRequest } from './api'

const CHATBOT_PATH = '/api/v1/chatbot'

/** Inicia uma conversa nova e devolve a primeira pergunta com o sessionId. */
export function startChat() {
  return apiRequest(`${CHATBOT_PATH}/start`)
}

/** Envia a resposta da usuária ({ sessionId, optionId } ou { sessionId, payloadText }). */
export function processChat(payload) {
  return apiRequest(`${CHATBOT_PATH}/process`, { method: 'POST', body: payload })
}
