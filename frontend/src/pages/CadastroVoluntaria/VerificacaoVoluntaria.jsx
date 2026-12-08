import { useEffect, useState } from 'react'
import ApiError from '../../services/apiError'
import {
  baixarTermo,
  confirmarEmail,
  enviarTermoAssinado,
  reenviarCodigo,
} from '../../services/voluntariasApi'

const ASSINADOR_GOVBR = 'https://assinador.iti.br/'
const ESPERA_REENVIO = 60

const mensagemDeErro = (error, padrao) =>
  error instanceof ApiError && error.status !== 0 ? error.message : padrao

/** Linha do tempo do cadastro: onde a voluntária está e o que falta. */
export function Etapas({ atual }) {
  const etapas = [
    { id: 'formulario', rotulo: 'Cadastro' },
    { id: 'email', rotulo: 'Confirmar e-mail' },
    { id: 'assinatura', rotulo: 'Assinar pelo gov.br' },
    { id: 'concluido', rotulo: 'Conferência da equipe' },
  ]
  const indiceAtual = etapas.findIndex((etapa) => etapa.id === atual)

  return (
    <ol className="cadastro__etapas" aria-label="Etapas do cadastro">
      {etapas.map((etapa, indice) => {
        const estado = indice < indiceAtual ? 'is-done' : indice === indiceAtual ? 'is-current' : ''
        return (
          <li
            key={etapa.id}
            className={estado}
            aria-current={indice === indiceAtual ? 'step' : undefined}
          >
            <span className="cadastro__etapa-numero">{indice < indiceAtual ? '✓' : indice + 1}</span>
            {etapa.rotulo}
          </li>
        )
      })}
    </ol>
  )
}

/** Etapa 2: digitar o código de 6 dígitos enviado por e-mail. */
export function ConfirmarEmail({ emailInicial = '', mensagem, codigoTeste, emailEditavel, onConfirmado }) {
  const [email, setEmail] = useState(emailInicial)
  const [codigo, setCodigo] = useState('')
  const [codigoDeTeste, setCodigoDeTeste] = useState(codigoTeste ?? null)
  const [aviso, setAviso] = useState(mensagem ?? null)
  const [erro, setErro] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [espera, setEspera] = useState(emailEditavel ? 0 : ESPERA_REENVIO)
  const [codigoPedido, setCodigoPedido] = useState(!emailEditavel)

  useEffect(() => {
    if (espera <= 0) return undefined
    const timer = setTimeout(() => setEspera((s) => s - 1), 1000)
    return () => clearTimeout(timer)
  }, [espera])

  const pedirCodigo = async () => {
    if (!email.trim()) {
      setErro('Informe o e-mail usado no cadastro.')
      return
    }
    setErro(null)
    setEnviando(true)
    try {
      const resposta = await reenviarCodigo(email.trim())
      setAviso(resposta.mensagem)
      setCodigoDeTeste(resposta.codigoTeste ?? null)
      setCodigoPedido(true)
      setEspera(ESPERA_REENVIO)
    } catch (error) {
      setErro(mensagemDeErro(error, 'Não foi possível enviar o código agora. Tente novamente.'))
    } finally {
      setEnviando(false)
    }
  }

  const confirmar = async (event) => {
    event.preventDefault()
    if (!/^\d{6}$/.test(codigo)) {
      setErro('Digite os 6 números do código.')
      return
    }
    setErro(null)
    setEnviando(true)
    try {
      const resposta = await confirmarEmail(email.trim(), codigo)
      onConfirmado({ email: email.trim(), ...resposta })
    } catch (error) {
      setErro(mensagemDeErro(error, 'Não foi possível confirmar agora. Tente novamente.'))
      setCodigo('')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form className="form cadastro__form" onSubmit={confirmar}>
      <fieldset className="form-fieldset">
        <legend className="form-legend">Confirme seu e-mail</legend>
        {aviso && <p className="form-success">{aviso}</p>}

        {emailEditavel ? (
          <div className="form-field">
            <label className="form-label" htmlFor="verif-email">
              E-mail usado no cadastro
            </label>
            <div className="cadastro__linha">
              <input
                id="verif-email"
                className="form-input"
                type="email"
                required
                maxLength={300}
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
              />
              <button
                type="button"
                className="form-button form-button--secondary"
                onClick={pedirCodigo}
                disabled={enviando || espera > 0}
              >
                {espera > 0 ? `Novo código em ${espera}s` : codigoPedido ? 'Reenviar código' : 'Enviar código'}
              </button>
            </div>
          </div>
        ) : (
          <p className="form-hint">
            Enviamos um código de 6 dígitos para <strong>{email}</strong>. Confira também a caixa de
            spam.
          </p>
        )}

        {codigoDeTeste && (
          <p className="cadastro__teste" role="note">
            Modo de teste: o e-mail não foi enviado de verdade. Código: <strong>{codigoDeTeste}</strong>
          </p>
        )}

        {codigoPedido && (
          <div className="form-field">
            <label className="form-label" htmlFor="verif-codigo">
              Código de confirmação
            </label>
            <input
              id="verif-codigo"
              className="form-input cadastro__codigo"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              pattern="\d{6}"
              maxLength={6}
              placeholder="000000"
              value={codigo}
              onChange={(event) => setCodigo(event.target.value.replace(/\D/g, '').slice(0, 6))}
            />
          </div>
        )}
      </fieldset>

      {erro && (
        <p className="form-error" role="alert">
          {erro}
        </p>
      )}

      {codigoPedido && (
        <div className="form-actions">
          <button type="submit" className="form-button" disabled={enviando}>
            {enviando ? 'Conferindo…' : 'Confirmar e-mail'}
          </button>
          {!emailEditavel && (
            <button
              type="button"
              className="form-link-button"
              onClick={pedirCodigo}
              disabled={enviando || espera > 0}
            >
              {espera > 0 ? `Reenviar código em ${espera}s` : 'Reenviar código'}
            </button>
          )}
        </div>
      )}
    </form>
  )
}

/** Etapa 3: baixar o termo, assinar no gov.br e enviar o PDF assinado. */
export function AssinarTermo({ chave, assinaturaConfigurada, onConcluido }) {
  const [arquivo, setArquivo] = useState(null)
  const [erro, setErro] = useState(null)
  const [baixando, setBaixando] = useState(false)
  const [enviando, setEnviando] = useState(false)

  const baixar = async () => {
    setErro(null)
    setBaixando(true)
    try {
      const pdf = await baixarTermo(chave)
      const url = URL.createObjectURL(pdf)
      const link = document.createElement('a')
      link.href = url
      link.download = 'termo-voluntariado-mulhermais.pdf'
      document.body.appendChild(link)
      link.click()
      link.remove()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      setErro(mensagemDeErro(error, 'Não foi possível baixar o termo agora. Tente novamente.'))
    } finally {
      setBaixando(false)
    }
  }

  const enviar = async (event) => {
    event.preventDefault()
    if (!arquivo) {
      setErro('Escolha o PDF do termo assinado.')
      return
    }
    setErro(null)
    setEnviando(true)
    try {
      onConcluido(await enviarTermoAssinado(chave, arquivo))
    } catch (error) {
      setErro(mensagemDeErro(error, 'Não foi possível enviar o termo agora. Tente novamente.'))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form className="form cadastro__form" onSubmit={enviar}>
      <fieldset className="form-fieldset">
        <legend className="form-legend">Assine o termo pelo gov.br</legend>
        <p>
          Para garantir que ninguém use o registro profissional de outra pessoa, o termo de
          voluntariado precisa ser assinado digitalmente com a <strong>sua conta gov.br</strong>. O
          site confere a assinatura e se o nome dela é o mesmo do cadastro e do conselho.
        </p>
        <ol className="cadastro__instrucoes">
          <li>
            <button
              type="button"
              className="form-link-button"
              onClick={baixar}
              disabled={baixando}
            >
              {baixando ? 'Gerando o termo…' : 'Baixe o termo (PDF)'}
            </button>{' '}
            — ele tem um código único do seu cadastro.
          </li>
          <li>
            Abra o{' '}
            <a href={ASSINADOR_GOVBR} target="_blank" rel="noreferrer">
              assinador do gov.br
            </a>
            , entre com sua conta (nível prata ou ouro), envie o termo, assine e baixe o PDF
            assinado.
          </li>
          <li>Envie aqui o PDF assinado, sem alterar o arquivo.</li>
        </ol>
        {!assinaturaConfigurada && (
          <p className="form-error" role="alert">
            A conferência de assinaturas ainda não está configurada neste servidor; o envio do termo
            vai falhar até a equipe concluir a configuração.
          </p>
        )}
        <div className="form-field">
          <label className="form-label" htmlFor="termo-assinado">
            Termo assinado (PDF)
          </label>
          <input
            id="termo-assinado"
            className="form-input"
            type="file"
            accept="application/pdf,.pdf"
            onChange={(event) => setArquivo(event.target.files?.[0] ?? null)}
          />
        </div>
      </fieldset>

      {erro && (
        <p className="form-error" role="alert">
          {erro}
        </p>
      )}

      <div className="form-actions">
        <button type="submit" className="form-button" disabled={enviando}>
          {enviando ? 'Conferindo a assinatura…' : 'Enviar termo assinado'}
        </button>
      </div>
    </form>
  )
}

/** Etapa 4: tudo enviado, falta a equipe. */
export function Concluido({ nomeAssinante, statusValidacao, onNovo }) {
  const validado = statusValidacao === 'VALIDADO'

  return (
    <div className="cadastro__resultado" role="status">
      <h2 className="cadastro__resultado-titulo">Obrigada por se cadastrar!</h2>
      <p className="form-success">
        {nomeAssinante
          ? `Identidade confirmada: o termo foi assinado por ${nomeAssinante}.`
          : 'Sua identidade já está confirmada.'}
      </p>
      <ul className="cadastro__passos">
        <li className="is-done">E-mail confirmado</li>
        <li className="is-done">Termo assinado pelo gov.br</li>
        <li className={validado ? 'is-done' : ''}>
          Conferência do registro profissional:{' '}
          {validado ? 'conferido' : 'em conferência pela equipe'}
        </li>
        <li>Aprovação do cadastro pela equipe Mulher+: aguardando</li>
        <li>Depois disso, você aparece para as usuárias no chatbot.</li>
      </ul>
      <div className="form-actions">
        <a className="form-button" href="#inicio">
          Voltar ao início
        </a>
        <button type="button" className="form-button form-button--secondary" onClick={onNovo}>
          Fazer outro cadastro
        </button>
      </div>
    </div>
  )
}
