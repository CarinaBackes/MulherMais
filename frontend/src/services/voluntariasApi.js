import { apiRequest } from './api'

/** Formulário "Seja voluntária". */
export function cadastrarVoluntaria(dados) {
  return apiRequest('/api/v1/voluntarias', { method: 'POST', body: dados })
}

/** Cidades já cadastradas num estado (sugestões do formulário). */
export function listarCidades(uf) {
  return apiRequest(`/api/v1/localidades/estados/${encodeURIComponent(uf)}/cidades`)
}

// ---------- Painel da equipe (exige o token de administração) ----------

const ADMIN_PATH = '/api/v1/admin/voluntarias'
const adminHeaders = (token) => ({ 'X-Admin-Token': token })

/** Confere a chave e devolve o nome da pessoa da equipe ({ nome }). */
export function sessaoEquipe(token) {
  return apiRequest(`${ADMIN_PATH}/sessao`, { headers: adminHeaders(token) })
}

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
