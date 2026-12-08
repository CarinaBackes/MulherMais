import { apiRequest } from './api'

/**
 * "Quero que uma voluntária entre em contato comigo".
 * 1) pedirRascunho: a API redige o e-mail (com IA, se configurada) e devolve o texto para a usuária ler.
 * 2) confirmarEnvio: a usuária confirma; a API registra o pedido e devolve para quem, o assunto e o
 *    texto, e o site abre o e-mail da própria usuária já preenchido (o servidor não envia e-mails).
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
