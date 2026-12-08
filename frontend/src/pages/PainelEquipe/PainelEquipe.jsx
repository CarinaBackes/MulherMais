import { useCallback, useEffect, useState } from 'react'
import ApiError from '../../services/apiError'
import {
  decidirCadastro,
  listarCadastros,
  reconsultarRegistro,
  validarRegistro,
} from '../../services/voluntariasApi'
import './PainelEquipe.css'

const TOKEN_KEY = 'mulhermais.adminToken'

const FILTROS = [
  { valor: 'AGUARDANDO', rotulo: 'Aguardando' },
  { valor: 'APROVADO', rotulo: 'Aprovadas' },
  { valor: 'REPROVADO', rotulo: 'Reprovadas' },
  { valor: '', rotulo: 'Todas' },
]

const ROTULO_VALIDACAO = {
  PENDENTE: 'Registro pendente',
  VALIDADO: 'Registro validado',
  INVALIDO: 'Registro inválido',
}

const ROTULO_APROVACAO = {
  AGUARDANDO: 'Aguardando aprovação',
  APROVADO: 'Aprovada',
  REPROVADO: 'Reprovada',
}

const ROTULO_AREA = {
  PSICOLOGICA: 'Psicológica',
  JURIDICA: 'Jurídica',
  MEDICA: 'Médica',
}

function formatarData(valor) {
  if (!valor) return '—'
  return new Date(valor).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
}

function mensagemDeErro(error) {
  return error instanceof ApiError ? error.message : 'Algo deu errado. Tente novamente.'
}

/** Resumo do que mudou, a partir da voluntária devolvida pela API. */
function descreverResultado(voluntaria) {
  if (!voluntaria?.nome) return 'Alteração salva.'
  const situacao = ROTULO_APROVACAO[voluntaria.statusAprovacao] ?? voluntaria.statusAprovacao
  return voluntaria.visivelNoChatbot
    ? `${voluntaria.nome}: ${situacao.toLowerCase()}. Já aparece no chatbot.`
    : `${voluntaria.nome}: ${situacao.toLowerCase()}. Ainda não aparece no chatbot (precisa de e-mail e identidade confirmados, registro validado e cadastro aprovado).`
}

function CartaoVoluntaria({ voluntaria, onAcao, ocupado }) {
  const [observacao, setObservacao] = useState(voluntaria.observacaoEquipe ?? '')

  return (
    <article className="painel-card">
      <header className="painel-card__head">
        <div>
          <h2 className="painel-card__nome">{voluntaria.nome}</h2>
          <p className="painel-card__meta">
            Cadastro em {formatarData(voluntaria.dataCadastro)} ·{' '}
            {voluntaria.areas.map((area) => ROTULO_AREA[area] ?? area).join(', ')}
          </p>
        </div>
        <div className="painel-card__selos">
          <span className={`painel-selo painel-selo--${voluntaria.statusAprovacao.toLowerCase()}`}>
            {ROTULO_APROVACAO[voluntaria.statusAprovacao]}
          </span>
          <span
            className={`painel-selo painel-selo--${voluntaria.emailConfirmado ? 'validado' : 'pendente'}`}
          >
            {voluntaria.emailConfirmado ? 'E-mail confirmado' : 'E-mail não confirmado'}
          </span>
          <span
            className={`painel-selo painel-selo--${voluntaria.identidadeConfirmada ? 'validado' : 'pendente'}`}
          >
            {voluntaria.identidadeConfirmada ? 'Identidade gov.br' : 'Sem assinatura gov.br'}
          </span>
          {voluntaria.visivelNoChatbot && (
            <span className="painel-selo painel-selo--visivel">Aparece no chatbot</span>
          )}
        </div>
      </header>

      <dl className="painel-card__dados">
        <dt>E-mail</dt>
        <dd>{voluntaria.email}</dd>
        <dt>Telefone</dt>
        <dd>{voluntaria.telefone || '—'}</dd>
        <dt>Atendimento</dt>
        <dd>
          {[voluntaria.online && 'Online', voluntaria.cidades.length > 0 && voluntaria.cidades.join(', ')]
            .filter(Boolean)
            .join(' · ') || '—'}
        </dd>
        {voluntaria.descricao && (
          <>
            <dt>Apresentação</dt>
            <dd>{voluntaria.descricao}</dd>
          </>
        )}
        <dt>Assinatura</dt>
        <dd>
          {voluntaria.nomeAssinante ? (
            <>
              Termo assinado por <strong>{voluntaria.nomeAssinante}</strong>
              {voluntaria.emissorAssinatura ? ` (certificado: ${voluntaria.emissorAssinatura})` : ''}
            </>
          ) : (
            'Termo ainda não assinado.'
          )}
          {voluntaria.resultadoAssinatura && !voluntaria.identidadeConfirmada && (
            <span className="painel-card__alerta"> Última tentativa: {voluntaria.resultadoAssinatura}</span>
          )}
        </dd>
      </dl>

      {voluntaria.registros.map((registro) => (
        <section key={registro.id} className="painel-registro">
          <div className="painel-registro__linha">
            <strong>
              {registro.conselho} {registro.numero}/{registro.uf}
            </strong>
            <span className={`painel-selo painel-selo--${registro.statusValidacao.toLowerCase()}`}>
              {ROTULO_VALIDACAO[registro.statusValidacao]}
            </span>
          </div>
          {registro.resultado && <p className="painel-registro__texto">{registro.resultado}</p>}
          {registro.nomeConsulta && (
            <p className="painel-registro__texto">
              Nome na consulta: {registro.nomeConsulta}
              {registro.situacaoConsulta ? ` (${registro.situacaoConsulta})` : ''}
            </p>
          )}
          {registro.nomeConfereComAssinatura === false && (
            <p className="painel-registro__texto painel-card__alerta">
              Atenção: o nome no conselho é diferente do nome de quem assinou o termo pelo gov.br.
            </p>
          )}
          {voluntaria.nomeAssinante && !registro.nomeConsulta && registro.statusValidacao !== 'VALIDADO' && (
            <p className="painel-registro__texto">
              Na conferência manual, confira se o nome no conselho é exatamente{' '}
              <strong>{voluntaria.nomeAssinante}</strong> (nome do certificado gov.br).
            </p>
          )}
          <p className="painel-registro__texto">
            Última consulta: {formatarData(registro.dataConsulta)} ·{' '}
            <a href={registro.urlConsultaOficial} target="_blank" rel="noreferrer">
              Conferir em {registro.consultaOficial}
            </a>
          </p>
        </section>
      ))}

      <div className="form-field">
        <label className="form-label" htmlFor={`obs-${voluntaria.id}`}>
          Observação da equipe <span className="form-optional">(opcional)</span>
        </label>
        <input
          id={`obs-${voluntaria.id}`}
          className="form-input"
          type="text"
          maxLength={500}
          value={observacao}
          onChange={(event) => setObservacao(event.target.value)}
        />
      </div>

      <div className="painel-card__acoes">
        <span className="painel-card__grupo">Registro:</span>
        <button
          type="button"
          className="form-button form-button--secondary"
          disabled={ocupado}
          onClick={() => onAcao((t) => validarRegistro(t, voluntaria.id, 'VALIDADO', observacao))}
        >
          Conferi: válido
        </button>
        <button
          type="button"
          className="form-button form-button--danger"
          disabled={ocupado}
          onClick={() => onAcao((t) => validarRegistro(t, voluntaria.id, 'INVALIDO', observacao))}
        >
          Inválido
        </button>
        <button
          type="button"
          className="form-button form-button--secondary"
          disabled={ocupado}
          onClick={() => onAcao((t) => reconsultarRegistro(t, voluntaria.id))}
        >
          Consultar de novo
        </button>
      </div>

      {voluntaria.pendenciasAprovacao?.length > 0 && voluntaria.statusAprovacao !== 'APROVADO' && (
        <div className="painel-card__pendencias">
          <strong>Para aprovar, falta:</strong>
          <ul>
            {voluntaria.pendenciasAprovacao.map((pendencia) => (
              <li key={pendencia}>{pendencia}</li>
            ))}
          </ul>
        </div>
      )}

      <div className="painel-card__acoes">
        <span className="painel-card__grupo">Cadastro:</span>
        <button
          type="button"
          className="form-button"
          title={voluntaria.podeAprovar ? undefined : 'Resolva as pendências antes de aprovar'}
          disabled={ocupado || voluntaria.statusAprovacao === 'APROVADO' || !voluntaria.podeAprovar}
          onClick={() => onAcao((t) => decidirCadastro(t, voluntaria.id, 'APROVADO', observacao))}
        >
          Aprovar
        </button>
        <button
          type="button"
          className="form-button form-button--danger"
          disabled={ocupado || voluntaria.statusAprovacao === 'REPROVADO'}
          onClick={() => onAcao((t) => decidirCadastro(t, voluntaria.id, 'REPROVADO', observacao))}
        >
          Reprovar
        </button>
      </div>
    </article>
  )
}

export default function PainelEquipe() {
  const [token, setToken] = useState(() => sessionStorage.getItem(TOKEN_KEY) ?? '')
  const [tokenDigitado, setTokenDigitado] = useState('')
  const [filtro, setFiltro] = useState('AGUARDANDO')
  const [lista, setLista] = useState([])
  const [erro, setErro] = useState(null)
  const [aviso, setAviso] = useState(null)
  const [carregando, setCarregando] = useState(false)
  const [ocupadoId, setOcupadoId] = useState(null)

  const sair = useCallback(() => {
    sessionStorage.removeItem(TOKEN_KEY)
    setToken('')
    setLista([])
  }, [])

  const carregar = useCallback(async () => {
    if (!token) return
    setCarregando(true)
    setErro(null)
    try {
      setLista(await listarCadastros(token, filtro))
    } catch (error) {
      setErro(mensagemDeErro(error))
      if (error instanceof ApiError && error.status === 403) sair()
    } finally {
      setCarregando(false)
    }
  }, [token, filtro, sair])

  useEffect(() => {
    void carregar()
  }, [carregar])

  // O aviso aparece fixo na parte de baixo da tela e some sozinho.
  useEffect(() => {
    if (!aviso) return undefined
    const timer = window.setTimeout(() => setAviso(null), 7000)
    return () => window.clearTimeout(timer)
  }, [aviso])

  const entrar = (event) => {
    event.preventDefault()
    const valor = tokenDigitado.trim()
    if (!valor) return
    sessionStorage.setItem(TOKEN_KEY, valor)
    setToken(valor)
    setTokenDigitado('')
    setAviso(null)
  }

  /** Executa uma ação do cartão (com o token da sessão) e recarrega a lista. */
  const executar = (id) => async (acao) => {
    setOcupadoId(id)
    setErro(null)
    setAviso(null)
    try {
      const resultado = await acao()
      setAviso(descreverResultado(resultado))
      await carregar()
    } catch (error) {
      setErro(mensagemDeErro(error))
      if (error instanceof ApiError && error.status === 403) sair()
    } finally {
      setOcupadoId(null)
    }
  }

  if (!token) {
    return (
      <main className="painel">
        <div className="container painel__inner">
          <h1 className="painel__titulo">Painel da equipe</h1>
          <p className="painel__lead">
            Área da equipe Mulher+ para conferir o registro profissional e aprovar o cadastro das
            voluntárias. Informe o token de administração para continuar.
          </p>
          <form className="form painel__login" onSubmit={entrar}>
            <div className="form-field">
              <label className="form-label" htmlFor="painel-token">
                Token de administração
              </label>
              <input
                id="painel-token"
                className="form-input"
                type="password"
                autoComplete="off"
                value={tokenDigitado}
                onChange={(event) => setTokenDigitado(event.target.value)}
              />
            </div>
            {erro && (
              <p className="form-error" role="alert">
                {erro}
              </p>
            )}
            <div className="form-actions">
              <button type="submit" className="form-button" disabled={!tokenDigitado.trim()}>
                Entrar
              </button>
            </div>
          </form>
        </div>
      </main>
    )
  }

  return (
    <main className="painel">
      <div className="container painel__inner">
        <div className="painel__topo">
          <h1 className="painel__titulo">Painel da equipe</h1>
          <button type="button" className="form-link-button" onClick={sair}>
            Sair
          </button>
        </div>
        <p className="painel__lead">
          Só aparecem no chatbot as voluntárias com <strong>e-mail confirmado</strong>, termo{' '}
          <strong>assinado pelo gov.br</strong> (identidade), registro <strong>validado</strong> e
          cadastro <strong>aprovado</strong>. Quando a consulta automática não estiver configurada,
          confira o registro no link da consulta oficial e marque o resultado aqui.
        </p>

        <div className="form-choices" role="radiogroup" aria-label="Filtrar cadastros">
          {FILTROS.map((item) => (
            <label key={item.valor || 'todas'} className="form-choice">
              <input
                type="radio"
                name="filtro"
                checked={filtro === item.valor}
                onChange={() => setFiltro(item.valor)}
              />
              {item.rotulo}
            </label>
          ))}
        </div>

        {erro && (
          <p className="form-error" role="alert">
            {erro}
          </p>
        )}
        {aviso && (
          <p className="form-success painel__aviso" role="status">
            {aviso}
          </p>
        )}

        {carregando && lista.length === 0 && <p className="painel__lead">Carregando…</p>}
        {!carregando && lista.length === 0 && !erro && (
          <p className="painel__lead">Nenhum cadastro neste filtro.</p>
        )}

        <div className="painel__lista">
          {lista.map((voluntaria) => (
            <CartaoVoluntaria
              key={voluntaria.id}
              voluntaria={voluntaria}
              ocupado={ocupadoId !== null}
              onAcao={(acao) => executar(voluntaria.id)(() => acao(token))}
            />
          ))}
        </div>
      </div>
    </main>
  )
}
