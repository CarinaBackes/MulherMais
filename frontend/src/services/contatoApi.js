import { apiRequest } from './api'

/**
 * "Quero que uma voluntária entre em contato comigo".
 * 1) pedirRascunho: a API redige o e-mail (com IA, se configurada) e devolve o texto para a usuária ler.
 * 2) confirmarEnvio: a usuária confirma e o e-mail é enviado exatamente como foi exibido.
 */
export function pedirRascunho({ sessionId, voluntariaId, contato, resumo, autorizaEnvio }) {
  return apiRequest('/api/v1/contato/rascunho', {
    method: 'POST',
    body: { sessionId, voluntariaId, contato, resumo, autorizaEnvio },
  })
}

export function confirmarEnvio(sessionId, rascunho) {
  return apiRequest('/api/v1/contato/envio', {
    method: 'POST',
    body: {
      sessionId,
      voluntariaId: rascunho.voluntariaId,
      contato: rascunho.contato,
      assunto: rascunho.assunto,
      corpo: rascunho.corpo,
      redigidoPorIa: rascunho.redigidoPorIa,
      token: rascunho.token,
    },
  })
}
