import ApiError from './apiError'

const API_BASE = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

/**
 * Chama a API do Mulher+ e devolve o JSON da resposta.
 * Em caso de erro lança ApiError com a mensagem enviada pelo back-end.
 */
export async function apiRequest(path, { method = 'GET', body, headers = {}, formData } = {}) {
  let response

  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers:
        body === undefined ? headers : { 'Content-Type': 'application/json', ...headers },
      body: formData ?? (body === undefined ? undefined : JSON.stringify(body)),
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

/** Baixa um arquivo da API (ex.: PDF). Em caso de erro lança ApiError com a mensagem do back-end. */
export async function apiDownload(path, { headers = {} } = {}) {
  let response

  try {
    response = await fetch(`${API_BASE}${path}`, { headers })
  } catch {
    throw new ApiError('Não foi possível conectar ao serviço. Verifique sua conexão.', 0)
  }

  if (!response.ok) {
    let message = 'Não foi possível baixar o arquivo. Tente novamente.'
    try {
      message = (await response.json())?.message || message
    } catch {
      // mantém a mensagem padrão
    }
    throw new ApiError(message, response.status)
  }

  return response.blob()
}
