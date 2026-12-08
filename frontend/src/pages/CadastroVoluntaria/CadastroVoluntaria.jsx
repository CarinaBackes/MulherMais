import { useEffect, useId, useState } from 'react'
import Turnstile from '../../components/Turnstile/Turnstile'
import { AREAS, ESTADOS } from '../../data/estados'
import ApiError from '../../services/apiError'
import { cadastrarVoluntaria, configCadastro, listarCidades } from '../../services/voluntariasApi'
import { AssinarTermo, Concluido, ConfirmarEmail, Etapas } from './VerificacaoVoluntaria'
import './CadastroVoluntaria.css'

const MAX_CIDADES = 20
const DESCRICAO_MAX = 500

const EXEMPLO_APRESENTACAO = {
  PSICOLOGICA: 'Ex.: Psicóloga clínica, atendo por vídeo às terças e quintas.',
  JURIDICA: 'Ex.: Advogada de família, oriento sobre medida protetiva, guarda e divórcio.',
  MEDICA: 'Ex.: Médica clínica geral, oriento online e atendo em consultório às segundas.',
}

const VAZIO = {
  nome: '',
  email: '',
  telefone: '',
  area: '',
  numeroRegistro: '',
  ufRegistro: '',
  online: false,
  presencial: false,
  cidades: [{ uf: '', cidade: '' }],
  descricao: '',
  aceiteTermo: false,
  website: '',
}

/** Sugestões de cidades já cadastradas no estado (a pessoa pode digitar outra). */
function useSugestoesCidades(uf) {
  const [cidades, setCidades] = useState([])

  useEffect(() => {
    if (!uf) return undefined
    let ativo = true
    listarCidades(uf)
      .then((lista) => {
        if (ativo) setCidades(lista)
      })
      .catch(() => {
        if (ativo) setCidades([])
      })
    return () => {
      ativo = false
    }
  }, [uf])

  return uf ? cidades : []
}

function CidadeAtendida({ indice, valor, onChange, onRemove, podeRemover }) {
  const listaId = useId()
  const sugestoes = useSugestoesCidades(valor.uf)

  return (
    <div className="cadastro__cidade">
      <div className="form-field cadastro__cidade-uf">
        <label className="form-label" htmlFor={`cidade-uf-${indice}`}>
          UF
        </label>
        <select
          id={`cidade-uf-${indice}`}
          className="form-select"
          value={valor.uf}
          onChange={(event) => onChange({ ...valor, uf: event.target.value })}
        >
          <option value="">--</option>
          {ESTADOS.map((estado) => (
            <option key={estado.uf} value={estado.uf}>
              {estado.uf}
            </option>
          ))}
        </select>
      </div>

      <div className="form-field cadastro__cidade-nome">
        <label className="form-label" htmlFor={`cidade-nome-${indice}`}>
          Cidade
        </label>
        <input
          id={`cidade-nome-${indice}`}
          className="form-input"
          type="text"
          list={listaId}
          maxLength={120}
          value={valor.cidade}
          placeholder="Nome da cidade"
          onChange={(event) => onChange({ ...valor, cidade: event.target.value })}
        />
        <datalist id={listaId}>
          {sugestoes.map((nome) => (
            <option key={nome} value={nome} />
          ))}
        </datalist>
      </div>

      {podeRemover && (
        <button type="button" className="form-link-button cadastro__cidade-remover" onClick={onRemove}>
          Remover
        </button>
      )}
    </div>
  )
}

export default function CadastroVoluntaria() {
  const [dados, setDados] = useState(VAZIO)
  const [erro, setErro] = useState(null)
  const [enviando, setEnviando] = useState(false)
  // formulario -> email -> assinatura -> concluido ("continuar" = voltar depois para confirmar)
  const [etapa, setEtapa] = useState('formulario')
  const [verificacao, setVerificacao] = useState({})
  const [config, setConfig] = useState({ captchaSiteKey: '', assinaturaConfigurada: true })
  const [captchaToken, setCaptchaToken] = useState('')
  const [captchaVersao, setCaptchaVersao] = useState(0)

  useEffect(() => {
    configCadastro()
      .then(setConfig)
      .catch(() => {})
  }, [])

  const irPara = (proxima, extra = {}) => {
    setVerificacao((atual) => ({ ...atual, ...extra }))
    setEtapa(proxima)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const recomecar = () => {
    setDados(VAZIO)
    setVerificacao({})
    setCaptchaToken('')
    setCaptchaVersao((v) => v + 1)
    irPara('formulario')
  }

  const area = AREAS.find((item) => item.valor === dados.area)
  const set = (campo) => (event) => {
    const valor = event.target.type === 'checkbox' ? event.target.checked : event.target.value
    setDados((atual) => ({ ...atual, [campo]: valor }))
  }

  // Ao marcar "Presencial", a primeira cidade já vem com a UF do registro.
  const alternarPresencial = (event) => {
    const marcado = event.target.checked
    setDados((atual) => {
      const primeira = atual.cidades[0]
      const vazia = atual.cidades.length === 1 && !primeira.uf && !primeira.cidade.trim()
      return {
        ...atual,
        presencial: marcado,
        cidades: marcado && vazia ? [{ uf: atual.ufRegistro, cidade: '' }] : atual.cidades,
      }
    })
  }

  const alterarCidade = (indice, valor) =>
    setDados((atual) => ({
      ...atual,
      cidades: atual.cidades.map((cidade, i) => (i === indice ? valor : cidade)),
    }))

  const validarNoNavegador = () => {
    if (!dados.area) return 'Escolha a área de atuação.'
    if (!dados.online && !dados.presencial) return 'Escolha pelo menos uma modalidade de atendimento.'
    if (dados.presencial) {
      const preenchidas = dados.cidades.filter((c) => c.uf && c.cidade.trim())
      if (preenchidas.length === 0) return 'Informe pelo menos uma cidade para o atendimento presencial.'
      if (dados.cidades.some((c) => (c.uf && !c.cidade.trim()) || (!c.uf && c.cidade.trim()))) {
        return 'Preencha a UF e o nome de cada cidade atendida.'
      }
    }
    if (!dados.aceiteTermo) return 'É preciso aceitar o termo de voluntariado.'
    if (config.captchaSiteKey && !captchaToken) return 'Confirme que você não é um robô.'
    return null
  }

  const enviar = async (event) => {
    event.preventDefault()
    const problema = validarNoNavegador()
    if (problema) {
      setErro(problema)
      return
    }

    setEnviando(true)
    setErro(null)

    const modalidades = [dados.online && 'ONLINE', dados.presencial && 'PRESENCIAL'].filter(Boolean)
    const cidades = dados.presencial
      ? dados.cidades
          .filter((c) => c.uf && c.cidade.trim())
          .map((c) => ({ uf: c.uf, cidade: c.cidade.trim() }))
      : []

    try {
      const resultado = await cadastrarVoluntaria({
        nome: dados.nome.trim(),
        email: dados.email.trim(),
        telefone: dados.telefone.trim() || null,
        area: dados.area,
        numeroRegistro: dados.numeroRegistro.trim(),
        ufRegistro: dados.ufRegistro,
        modalidades,
        cidades,
        descricao: dados.descricao.trim() || null,
        aceiteTermo: dados.aceiteTermo,
        website: dados.website || null,
        captchaToken: captchaToken || null,
      })
      irPara('email', {
        email: resultado.email,
        mensagem: resultado.mensagem,
        codigoTeste: resultado.codigoTeste,
        statusValidacao: resultado.statusValidacao,
        emailEditavel: false,
      })
    } catch (error) {
      setErro(
        error instanceof ApiError && error.status !== 0
          ? error.message
          : 'Não foi possível enviar o cadastro agora. Tente novamente mais tarde.',
      )
      // O token do captcha só vale uma vez.
      setCaptchaToken('')
      setCaptchaVersao((v) => v + 1)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="cadastro">
      <div className="container cadastro__inner">
        <header className="cadastro__intro">
          <h1 className="cadastro__titulo">Seja voluntária</h1>
          <p className="cadastro__lead">
            Psicólogas, advogadas e médicas podem oferecer atendimento gratuito a mulheres que
            procuram o Mulher+. Para a segurança de quem pede ajuda, conferimos o registro
            profissional de cada voluntária nas consultas oficiais dos conselhos antes de ela
            aparecer no chatbot. Também confirmamos seu e-mail e sua identidade pelo gov.br.
          </p>
        </header>

        <Etapas atual={etapa} />

        {etapa === 'email' && (
          <ConfirmarEmail
            key={verificacao.emailEditavel ? 'continuar' : verificacao.email}
            emailInicial={verificacao.email}
            mensagem={verificacao.mensagem}
            codigoTeste={verificacao.codigoTeste}
            emailEditavel={verificacao.emailEditavel}
            onConfirmado={(resposta) =>
              resposta.identidadeConfirmada
                ? irPara('concluido', { email: resposta.email, chave: resposta.chaveAcesso })
                : irPara('assinatura', { email: resposta.email, chave: resposta.chaveAcesso })
            }
          />
        )}

        {etapa === 'assinatura' && (
          <AssinarTermo
            chave={verificacao.chave}
            assinaturaConfigurada={config.assinaturaConfigurada}
            onConcluido={(resposta) => irPara('concluido', { nomeAssinante: resposta.nomeAssinante })}
          />
        )}

        {etapa === 'concluido' && (
          <Concluido
            nomeAssinante={verificacao.nomeAssinante}
            statusValidacao={verificacao.statusValidacao}
            onNovo={recomecar}
          />
        )}

        {etapa === 'formulario' && (
          <p className="cadastro__continuar">
            Já se cadastrou e não terminou a confirmação?{' '}
            <button
              type="button"
              className="form-link-button"
              onClick={() => irPara('email', { emailEditavel: true, email: '', mensagem: null, codigoTeste: null })}
            >
              Continuar meu cadastro
            </button>
          </p>
        )}

        {etapa === 'formulario' && (
          <form className="form cadastro__form" onSubmit={enviar}>
            {/* Armadilha para robôs: invisível para pessoas, robôs costumam preencher. */}
            <div className="cadastro__armadilha" aria-hidden="true">
              <label htmlFor="cad-website">Não preencha este campo</label>
              <input
                id="cad-website"
                type="text"
                name="website"
                tabIndex={-1}
                autoComplete="off"
                value={dados.website}
                onChange={set('website')}
              />
            </div>

            <fieldset className="form-fieldset">
              <legend className="form-legend">Seus dados</legend>
              <div className="form-field">
                <label className="form-label" htmlFor="cad-nome">
                  Nome completo
                </label>
                <input
                  id="cad-nome"
                  className="form-input"
                  type="text"
                  required
                  maxLength={200}
                  autoComplete="name"
                  value={dados.nome}
                  onChange={set('nome')}
                />
                <span className="form-hint">Igual ao que consta no seu conselho profissional.</span>
              </div>
              <div className="form-row">
                <div className="form-field">
                  <label className="form-label" htmlFor="cad-email">
                    E-mail
                  </label>
                  <input
                    id="cad-email"
                    className="form-input"
                    type="email"
                    required
                    maxLength={300}
                    autoComplete="email"
                    value={dados.email}
                    onChange={set('email')}
                  />
                </div>
                <div className="form-field">
                  <label className="form-label" htmlFor="cad-telefone">
                    Telefone <span className="form-optional">(opcional)</span>
                  </label>
                  <input
                    id="cad-telefone"
                    className="form-input"
                    type="tel"
                    maxLength={30}
                    autoComplete="tel"
                    placeholder="(51) 99999-0000"
                    value={dados.telefone}
                    onChange={set('telefone')}
                  />
                </div>
              </div>
              <span className="form-hint">
                O e-mail e o telefone aparecem para as usuárias no chatbot depois da aprovação, e é
                por esse e-mail que você recebe os pedidos de contato.
              </span>
            </fieldset>

            <fieldset className="form-fieldset">
              <legend className="form-legend">Área e registro profissional</legend>
              <div className="form-choices" role="radiogroup" aria-label="Área de atuação">
                {AREAS.map((item) => (
                  <label key={item.valor} className="form-choice">
                    <input
                      type="radio"
                      name="area"
                      value={item.valor}
                      checked={dados.area === item.valor}
                      onChange={set('area')}
                    />
                    {item.rotulo} ({item.conselho})
                  </label>
                ))}
              </div>

              {area && (
                <div className="form-row">
                  <div className="form-field">
                    <label className="form-label" htmlFor="cad-registro">
                      Número no {area.conselho}
                    </label>
                    <input
                      id="cad-registro"
                      className="form-input"
                      type="text"
                      required
                      maxLength={20}
                      placeholder={area.exemploRegistro}
                      value={dados.numeroRegistro}
                      onChange={set('numeroRegistro')}
                    />
                    <span className="form-hint">{area.dicaRegistro}</span>
                  </div>
                  <div className="form-field">
                    <label className="form-label" htmlFor="cad-uf-registro">
                      UF do registro
                    </label>
                    <select
                      id="cad-uf-registro"
                      className="form-select"
                      required
                      value={dados.ufRegistro}
                      onChange={set('ufRegistro')}
                    >
                      <option value="">Selecione</option>
                      {ESTADOS.map((estado) => (
                        <option key={estado.uf} value={estado.uf}>
                          {estado.uf} — {estado.nome}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              )}
              {area && (
                <p className="form-hint">
                  Vamos conferir o registro na consulta pública do {area.conselhoNome} (
                  <a href={area.consultaOficial} target="_blank" rel="noreferrer">
                    consulta oficial
                  </a>
                  ). Se não for possível conferir automaticamente, a equipe confere manualmente.
                </p>
              )}
            </fieldset>

            <fieldset className="form-fieldset">
              <legend className="form-legend">Como você atende</legend>
              <div className="form-choices">
                <label className="form-choice">
                  <input type="checkbox" checked={dados.online} onChange={set('online')} />
                  Online
                </label>
                <label className="form-choice">
                  <input type="checkbox" checked={dados.presencial} onChange={alternarPresencial} />
                  Presencial
                </label>
              </div>

              {dados.presencial && (
                <div className="cadastro__cidades">
                  <p className="form-label">Cidades onde você atende presencialmente</p>
                  {dados.cidades.map((cidade, indice) => (
                    <CidadeAtendida
                      key={indice}
                      indice={indice}
                      valor={cidade}
                      podeRemover={dados.cidades.length > 1}
                      onChange={(valor) => alterarCidade(indice, valor)}
                      onRemove={() =>
                        setDados((atual) => ({
                          ...atual,
                          cidades: atual.cidades.filter((_, i) => i !== indice),
                        }))
                      }
                    />
                  ))}
                  {dados.cidades.length < MAX_CIDADES && (
                    <button
                      type="button"
                      className="form-link-button"
                      onClick={() =>
                        setDados((atual) => ({
                          ...atual,
                          cidades: [...atual.cidades, { uf: atual.cidades.at(-1)?.uf ?? '', cidade: '' }],
                        }))
                      }
                    >
                      + Adicionar outra cidade
                    </button>
                  )}
                </div>
              )}

              <div className="form-field">
                <label className="form-label" htmlFor="cad-descricao">
                  Apresentação <span className="form-optional">(opcional)</span>
                </label>
                <textarea
                  id="cad-descricao"
                  className="form-textarea"
                  maxLength={DESCRICAO_MAX}
                  placeholder={EXEMPLO_APRESENTACAO[dados.area] ?? EXEMPLO_APRESENTACAO.PSICOLOGICA}
                  value={dados.descricao}
                  onChange={set('descricao')}
                />
                <span className="form-hint">
                  Aparece para as usuárias junto com seu nome. {dados.descricao.length}/{DESCRICAO_MAX}
                </span>
              </div>
            </fieldset>

            <fieldset className="form-fieldset">
              <legend className="form-legend">Termo de voluntariado</legend>
              <div className="cadastro__termo">
                <p>Ao me cadastrar como voluntária do Mulher+, declaro que:</p>
                <ul>
                  <li>
                    as informações deste formulário são verdadeiras, sou a titular do registro
                    profissional informado e ele está ativo;
                  </li>
                  <li>
                    autorizo o Mulher+ a conferir meu registro nas consultas públicas do meu conselho
                    e a mostrar meu nome, apresentação, e-mail e telefone às usuárias do chatbot;
                  </li>
                  <li>
                    vou atender de forma gratuita, ética e sigilosa, usando apenas o contato que a
                    usuária informar;
                  </li>
                  <li>
                    estou ciente de que usar o registro profissional de outra pessoa é crime (falsa
                    identidade, art. 307 do Código Penal);
                  </li>
                  <li>posso pedir para sair da rede a qualquer momento.</li>
                </ul>
              </div>
              <label className="form-check">
                <input type="checkbox" checked={dados.aceiteTermo} onChange={set('aceiteTermo')} />
                <span>Li e aceito o termo de voluntariado.</span>
              </label>
              <span className="form-hint">
                Depois de enviar, você confirma o e-mail com um código e assina este termo pelo gov.br.
              </span>
            </fieldset>

            <Turnstile
              siteKey={config.captchaSiteKey}
              onToken={setCaptchaToken}
              versao={captchaVersao}
            />

            {erro && (
              <p className="form-error" role="alert">
                {erro}
              </p>
            )}

            <div className="form-actions">
              <button type="submit" className="form-button" disabled={enviando}>
                {enviando ? 'Enviando…' : 'Enviar cadastro'}
              </button>
            </div>
          </form>
        )}
      </div>
    </main>
  )
}
