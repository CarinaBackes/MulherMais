import { apiDownload, apiRequest } from './api'

const VOLUNTARIAS = '/api/v1/voluntarias'

/** Configuração do formulário: chave pública do captcha e se a assinatura gov.br está ativa. */
export function configCadastro() {
  return apiRequest(`${VOLUNTARIAS}/cadastro/config`)
}

/** Formulário "Seja voluntária". */
export function cadastrarVoluntaria(dados) {
  return apiRequest(VOLUNTARIAS, { method: 'POST', body: dados })
}

/** Confirma o e-mail com o código de 6 dígitos; devolve a chave para as próximas etapas. */
export function confirmarEmail(email, codigo) {
  return apiRequest(`${VOLUNTARIAS}/confirmacao`, { method: 'POST', body: { email, codigo } })
}

/** Pede um novo código (também serve para continuar o cadastro depois). */
export function reenviarCodigo(email) {
  return apiRequest(`${VOLUNTARIAS}/confirmacao/reenvio`, { method: 'POST', body: { email } })
}

/** Termo de voluntariado em PDF, para assinar pelo gov.br. */
export function baixarTermo(chave) {
  return apiDownload(`${VOLUNTARIAS}/termo`, { headers: { 'X-Chave-Acesso': chave } })
}

/** Envia o termo assinado pelo gov.br. */
export function enviarTermoAssinado(chave, arquivo) {
  const formData = new FormData()
  formData.append('arquivo', arquivo)
  return apiRequest(`${VOLUNTARIAS}/termo-assinado`, {
    method: 'POST',
    headers: { 'X-Chave-Acesso': chave },
    formData,
  })
}

/** Cidades já cadastradas num estado (sugestões do formulário). */
export function listarCidades(uf) {
  return apiRequest(`/api/v1/localidades/estados/${encodeURIComponent(uf)}/cidades`)
}

// ---------- Painel da equipe (exige o token de administração) ----------

const ADMIN_PATH = '/api/v1/admin/voluntarias'
const adminHeaders = (token) => ({ 'X-Admin-Token': token })

export function listarCadastros(token, status) {
  const query = status ? `?status=${encodeURIComponent(status)}` : ''
  return apiRequest(`${ADMIN_PATH}${query}`, { headers: adminHeaders(token) })
}

export function validarRegistro(token, id, status, observacao) {
  return apiRequest(`${ADMIN_PATH}/${id}/validacao`, {
    method: 'POST',
    headers: adminHeaders(token),
    body: { status, observacao },
  })
}

export function reconsultarRegistro(token, id) {
  return apiRequest(`${ADMIN_PATH}/${id}/reconsulta`, {
    method: 'POST',
    headers: adminHeaders(token),
  })
}

export function decidirCadastro(token, id, status, observacao) {
  return apiRequest(`${ADMIN_PATH}/${id}/aprovacao`, {
    method: 'POST',
    headers: adminHeaders(token),
    body: { status, observacao },
  })
}
