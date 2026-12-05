import { useState } from 'react'
import ApiError from '../../services/apiError'
import './PedidoContato.css'

const RESUMO_MAX = 500

function mensagemDeErro(error) {
  return error instanceof ApiError
    ? error.message
    : 'Não foi possível concluir agora. Tente novamente em instantes.'
}

/**
 * "Quero que uma voluntária entre em contato comigo".
 *
 * 1. A usuária escolhe a voluntária, informa um contato seguro e (se quiser) um resumo curto.
 * 2. O Mulher+ redige o e-mail e mostra o texto completo para ela ler.
 * 3. Só depois da confirmação o e-mail é enviado. O texto não fica guardado.
 */
export default function PedidoContato({ volunteers, onDraft, onSend, onClose, onSent }) {
  const [etapa, setEtapa] = useState('dados')
  const [voluntariaId, setVoluntariaId] = useState(volunteers.length === 1 ? volunteers[0].id : null)
  const [contato, setContato] = useState('')
  const [resumo, setResumo] = useState('')
  const [autoriza, setAutoriza] = useState(false)
  const [rascunho, setRascunho] = useState(null)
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

  const enviar = async () => {
    setCarregando(true)
    setErro(null)

    try {
      const resultado = await onSend(rascunho)
      onSent(resultado)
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

  return (
    <section className="pedido-contato" aria-labelledby="pedido-contato-titulo">
      <div className="pedido-contato__head">
        <h2 id="pedido-contato-titulo" className="pedido-contato__title">
          {etapa === 'dados' ? 'Pedir contato de uma voluntária' : 'Confira a mensagem antes de enviar'}
        </h2>
        <button type="button" className="form-link-button" onClick={onClose}>
          Cancelar
        </button>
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
              Autorizo o Mulher+ a enviar à voluntária escolhida apenas o contato e o resumo acima.
              Nada da conversa com o chatbot é enviado.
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
            Esta é a mensagem que {rascunho.nomeVoluntaria} vai receber por e-mail.
            {rascunho.redigidoPorIa
              ? ' O texto foi redigido com ajuda de inteligência artificial a partir dos dados que você informou.'
              : ''}
          </p>

          <article className="pedido-contato__email" aria-label="Prévia do e-mail">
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
            <button type="button" className="form-button" onClick={enviar} disabled={carregando}>
              {carregando ? 'Enviando…' : 'Confirmar e enviar'}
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
    </section>
  )
}
