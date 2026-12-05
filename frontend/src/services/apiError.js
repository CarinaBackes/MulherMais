/** Erro de chamada à API, com mensagem pronta para ser exibida na tela. */
export default class ApiError extends Error {
  constructor(message, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}
