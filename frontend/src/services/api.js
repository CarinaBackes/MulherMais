import ApiError from './apiError'

const API_BASE = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

/**
 * Chama a API do Mulher+ e devolve o JSON da resposta.
 * Em caso de erro lança ApiError com a mensagem enviada pelo back-end.
 */
export async function apiRequest(path, { method = 'GET', body, headers = {} } = {}) {
  let response

  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers: body === undefined ? headers : { 'Content-Type': 'application/json', ...headers },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError('Não foi possível conectar ao serviço. Verifique sua conexão.', 0)
  }

  let data = null

  try {
    data = await response.json()
  } catch {
    throw new ApiError('O serviço respondeu de forma inesperada. Tente novamente.', response.status)
  }

  if (!response.ok) {
    throw new ApiError(
      data?.message || 'Não foi possível concluir a operação. Tente novamente.',
      response.status,
    )
  }

  return data
}
