import { useState } from 'react'
import ApiError from '../../services/apiError'
import './PedidoContato.css'

const RESUMO_MAX = 500

function mensagemDeErro(error) {
  return error instanceof ApiError
    ? error.message
    : 'Não foi possível concluir agora. Tente novamente em instantes.'
}

/** Links que abrem o e-mail da usuária já preenchido (para, assunto e texto). */
function linksDeEmail({ para, assunto, corpo }) {
  const p = encodeURIComponent(para)
  const a = encodeURIComponent(assunto)
  const c = encodeURIComponent(corpo)
  return {
    gmail: `https://mail.google.com/mail/?view=cm&fs=1&to=${p}&su=${a}&body=${c}`,
    outlook: `https://outlook.live.com/mail/0/deeplink/compose?to=${p}&subject=${a}&body=${c}`,
    app: `mailto:${p}?subject=${a}&body=${c}`,
  }
}

/**
 * "Quero que uma voluntária entre em contato comigo".
 *
 * 1. A usuária escolhe a voluntária, informa um contato seguro e (se quiser) um resumo curto.
 * 2. O Mulher+ redige o e-mail e mostra o texto completo para ela ler.
 * 3. Ela confirma e o site abre o e-mail DELA (Gmail, Outlook ou o aplicativo de e-mail)
 *    já preenchido: ela mesma clica em Enviar, e a mensagem sai do endereço dela para a
 *    voluntária. O servidor não envia e-mails e não guarda o texto.
 */
export default function PedidoContato({ volunteers, onDraft, onSend, onClose, onSent }) {
  const [etapa, setEtapa] = useState('dados')
  const [voluntariaId, setVoluntariaId] = useState(volunteers.length === 1 ? volunteers[0].id : null)
  const [contato, setContato] = useState('')
  const [resumo, setResumo] = useState('')
  const [autoriza, setAutoriza] = useState(false)
  const [rascunho, setRascunho] = useState(null)
  const [pronto, setPronto] = useState(null)
  const [copiado, setCopiado] = useState(false)
  const [erro, setErro] = useState(null)
  const [carregando, setCarregando] = useState(false)

  const podeGerar = voluntariaId !== null && contato.trim() && autoriza && !carregando

  const gerarRascunho = async (event) => {
    event.preventDefault()
    if (!podeGerar) return

    setCarregando(true)
    setErro(null)

    try {
      const dados = await onDraft({
        voluntariaId,
        contato: contato.trim(),
        resumo: resumo.trim() || null,
        autorizaEnvio: autoriza,
      })
      setRascunho(dados)
      setEtapa('revisao')
    } catch (error) {
      setErro(mensagemDeErro(error))
    } finally {
      setCarregando(false)
    }
  }

  const confirmar = async () => {
    setCarregando(true)
    setErro(null)

    try {
      const resultado = await onSend(rascunho)
      setPronto(resultado)
      setEtapa('enviar')
    } catch (error) {
      setErro(mensagemDeErro(error))
      // Rascunho vencido ou alterado: volta para gerar de novo.
      if (error instanceof ApiError && error.status === 400) {
        setRascunho(null)
        setEtapa('dados')
      }
    } finally {
      setCarregando(false)
    }
  }

  const copiarMensagem = async () => {
    const texto = `Para: ${pronto.para}\nAssunto: ${pronto.assunto}\n\n${pronto.corpo}`
    try {
      await navigator.clipboard.writeText(texto)
      setCopiado(true)
    } catch {
      setErro('Não consegui copiar. Selecione o texto da mensagem e copie manualmente.')
    }
  }

  const titulo = {
    dados: 'Pedir contato de uma voluntária',
    revisao: 'Confira a mensagem antes de enviar',
    enviar: 'Agora envie pelo seu e-mail',
  }[etapa]

  const links = pronto ? linksDeEmail(pronto) : null

  return (
    <section className="pedido-contato" aria-labelledby="pedido-contato-titulo">
      <div className="pedido-contato__head">
        <h2 id="pedido-contato-titulo" className="pedido-contato__title">
          {titulo}
        </h2>
        {etapa !== 'enviar' && (
          <button type="button" className="form-link-button" onClick={onClose}>
            Cancelar
          </button>
        )}
      </div>

      {etapa === 'dados' && (
        <form className="form" onSubmit={gerarRascunho}>
          <fieldset className="form-fieldset">
            <legend className="form-label">Quem você quer que entre em contato?</legend>
            <div className="form-choices">
              {volunteers.map((volunteer) => (
                <label key={volunteer.id} className="form-choice">
                  <input
                    type="radio"
                    name="voluntaria"
                    value={volunteer.id}
                    checked={voluntariaId === volunteer.id}
                    onChange={() => setVoluntariaId(volunteer.id)}
                  />
                  {volunteer.name}
                </label>
              ))}
            </div>
          </fieldset>

          <div className="form-field">
            <label className="form-label" htmlFor="pedido-contato">
              Contato seguro
            </label>
            <input
              id="pedido-contato"
              className="form-input"
              type="text"
              value={contato}
              maxLength={120}
              autoComplete="off"
              placeholder="E-mail ou telefone"
              onChange={(event) => setContato(event.target.value)}
            />
            <span className="form-hint">
              Use um e-mail ou telefone que só você acessa. A voluntária vai falar com você por ele.
            </span>
          </div>

          <div className="form-field">
            <label className="form-label" htmlFor="pedido-resumo">
              O que você precisa <span className="form-optional">(opcional)</span>
            </label>
            <textarea
              id="pedido-resumo"
              className="form-textarea"
              value={resumo}
              maxLength={RESUMO_MAX}
              placeholder="Ex.: preciso de orientação sobre medida protetiva."
              onChange={(event) => setResumo(event.target.value)}
            />
            <span className="form-hint">
              Escreva só o que quiser contar. {resumo.length}/{RESUMO_MAX}
            </span>
          </div>

          <label className="form-check">
            <input
              type="checkbox"
              checked={autoriza}
              onChange={(event) => setAutoriza(event.target.checked)}
            />
            <span>
              Autorizo o Mulher+ a preparar uma mensagem à voluntária escolhida com apenas o contato
              e o resumo acima. Nada da conversa com o chatbot é incluído.
            </span>
          </label>

          {erro && (
            <p className="form-error" role="alert">
              {erro}
            </p>
          )}

          <div className="form-actions">
            <button type="submit" className="form-button" disabled={!podeGerar}>
              {carregando ? 'Preparando a mensagem…' : 'Ver a mensagem'}
            </button>
          </div>
        </form>
      )}

      {etapa === 'revisao' && rascunho && (
        <div className="form">
          <p className="form-hint">
            Esta é a mensagem para {rascunho.nomeVoluntaria}. Ao confirmar, o site abre o seu e-mail
            com ela já preenchida, e você mesma envia: ela sai do seu endereço.
            {rascunho.redigidoPorIa
              ? ' O texto foi redigido com ajuda de inteligência artificial a partir dos dados que você informou.'
              : ''}
          </p>

          <article className="pedido-contato__email" aria-label="Prévia do e-mail">
            <p className="pedido-contato__subject">
              <strong>Para:</strong> {rascunho.nomeVoluntaria}
              {rascunho.emailVoluntaria ? ` <${rascunho.emailVoluntaria}>` : ''}
            </p>
            <p className="pedido-contato__subject">
              <strong>Assunto:</strong> {rascunho.assunto}
            </p>
            <p className="pedido-contato__body">{rascunho.corpo}</p>
          </article>

          {erro && (
            <p className="form-error" role="alert">
              {erro}
            </p>
          )}

          <div className="form-actions">
            <button type="button" className="form-button" onClick={confirmar} disabled={carregando}>
              {carregando ? 'Confirmando…' : 'Confirmar'}
            </button>
            <button
              type="button"
              className="form-button form-button--secondary"
              disabled={carregando}
              onClick={() => {
                setEtapa('dados')
                setRascunho(null)
                setErro(null)
              }}
            >
              Alterar dados
            </button>
          </div>
        </div>
      )}

      {etapa === 'enviar' && pronto && (
        <div className="form">
          <p className="form-hint">
            Escolha onde está o seu e-mail. A mensagem abre pronta para{' '}
            <strong>{pronto.para}</strong>: é só clicar em <strong>Enviar</strong>.
          </p>

          <div className="pedido-contato__opcoes">
            <a className="form-button" href={links.gmail} target="_blank" rel="noopener noreferrer">
              Abrir no Gmail
            </a>
            <a className="form-button" href={links.outlook} target="_blank" rel="noopener noreferrer">
              Abrir no Outlook / Hotmail
            </a>
            <a className="form-button form-button--secondary" href={links.app}>
              Outro app de e-mail
            </a>
          </div>

          <p className="form-hint">
            Não abriu?{' '}
            <button type="button" className="form-link-button" onClick={copiarMensagem}>
              {copiado ? 'Mensagem copiada!' : 'Copiar a mensagem'}
            </button>{' '}
            e cole num e-mail novo para {pronto.para}.
          </p>

          {erro && (
            <p className="form-error" role="alert">
              {erro}
            </p>
          )}

          <div className="form-actions">
            <button type="button" className="form-button form-button--secondary" onClick={() => onSent(pronto)}>
              Já enviei
            </button>
          </div>
        </div>
      )}
    </section>
  )
}
