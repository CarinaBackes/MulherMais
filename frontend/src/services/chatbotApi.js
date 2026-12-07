import { apiRequest } from './api'
import ApiError from './apiError'

const CHATBOT_PATH = '/api/v1/chatbot'
const TENTATIVAS_INICIO = 3

const esperar = (ms) => new Promise((resolve) => window.setTimeout(resolve, ms))

/**
 * Inicia uma conversa nova e devolve a primeira pergunta com o sessionId.
 * Se a API estiver fora do ar por um instante (subindo, rede instável), tenta de novo.
 */
export async function startChat() {
  for (let tentativa = 1; ; tentativa += 1) {
    try {
      return await apiRequest(`${CHATBOT_PATH}/start`)
    } catch (error) {
      const temporario = error instanceof ApiError && (error.status === 0 || error.status >= 500)
      if (!temporario || tentativa >= TENTATIVAS_INICIO) throw error
      await esperar(1000 * tentativa)
    }
  }
}

/** Envia a resposta da usuária ({ sessionId, optionId } ou { sessionId, payloadText }). */
export function processChat(payload) {
  return apiRequest(`${CHATBOT_PATH}/process`, { method: 'POST', body: payload })
}
