import ChatbotError from './chatbotError'

const API_BASE = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')
const CHATBOT_PATH = '/api/v1/chatbot'

async function request(path, options) {
  let response

  try {
    response = await fetch(`${API_BASE}${CHATBOT_PATH}${path}`, options)
  } catch {
    throw new ChatbotError('Não foi possível conectar ao serviço de atendimento.', 0)
  }

  let body = null

  try {
    body = await response.json()
  } catch {
    throw new ChatbotError('O serviço de atendimento respondeu de forma inesperada.', response.status)
  }

  if (!response.ok) {
    throw new ChatbotError(
      body?.message || 'Não foi possível continuar o atendimento. Tente novamente.',
      response.status,
    )
  }

  return body
}

/** Inicia uma conversa nova e devolve a primeira pergunta com o sessionId. */
export function startChat() {
  return request('/start')
}

/** Envia a resposta da usuária ({ sessionId, optionId } ou { sessionId, payloadText }). */
export function processChat(payload) {
  return request('/process', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
}
