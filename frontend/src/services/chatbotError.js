/** Erro de fluxo do chatbot (mensagem pronta para ser exibida à usuária). */
export default class ChatbotError extends Error {
  constructor(message, status = 0) {
    super(message)
    this.name = 'ChatbotError'
    this.status = status
  }
}
