import { useEffect, useRef, useState } from 'react'
import ApiError from '../../services/apiError'
import { processChat, startChat } from '../../services/chatbotApi'
import { createLocalChatbot } from '../../services/chatbotLocal'
import { confirmarEnvio, pedirRascunho } from '../../services/contatoApi'
import PedidoContato from './PedidoContato'
import './Chatbot.css'

const WELCOME_MESSAGE = 'Olá, como podemos ajudar você?'

/**
 * Sem a API, o chat pode rodar em "modo demonstração", com voluntárias fictícias.
 * Isso só vale no desenvolvimento (npm run dev) ou com VITE_MODO_DEMO=true: no site
 * publicado, uma usuária nunca deve receber contatos de exemplo como se fossem reais.
 */
const MODO_DEMO_PERMITIDO = import.meta.env.DEV || import.meta.env.VITE_MODO_DEMO === 'true'

const ERRO_INICIO =
  'Não foi possível abrir o chat agora. Tente novamente em instantes. Em perigo imediato, ligue 190; para orientação sobre violência contra a mulher, ligue 180.'

function sleep(ms) {
  return new Promise((resolve) => {
    window.setTimeout(resolve, ms)
  })
}

function BotAvatar() {
  return (
    <span className="chat__avatar chat__avatar--bot" aria-hidden="true">
      <svg viewBox="0 0 24 24" focusable="false">
        <circle cx="12" cy="8.5" r="4.5" fill="none" stroke="currentColor" strokeWidth="1.8" />
        <path
          d="M12 13v7.5M8.6 17.4h6.8"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
        />
      </svg>
    </span>
  )
}

function UserAvatar() {
  return <span className="chat__avatar chat__avatar--user" aria-hidden="true" />
}

function TypingRow() {
  return (
    <div className="chat__group">
      <div className="chat__row">
        <BotAvatar />
        <div className="chat__bubble chat__bubble--typing">
          <span className="chat__sr-only">Digitando…</span>
          <span className="chat__dot" />
          <span className="chat__dot" />
          <span className="chat__dot" />
        </div>
      </div>
    </div>
  )
}

function MailIcon() {
  return (
    <svg className="chat__meta-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <rect
        x="3"
        y="5"
        width="18"
        height="14"
        rx="2"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
      />
      <path
        d="m4 7 8 6 8-6"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function PhoneIcon() {
  return (
    <svg className="chat__meta-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M7.2 3.5 9 7.4 7 9.2c1 2.2 2.6 3.8 4.8 4.8l1.8-2 3.9 1.8-.6 4c-.1.7-.7 1.2-1.4 1.2C8.9 19 5 15.1 5 8.5c0-.7.5-1.3 1.2-1.4l1-.6Z"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function PinIcon() {
  return (
    <svg className="chat__meta-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M12 21s-6-5.3-6-10a6 6 0 1 1 12 0c0 4.7-6 10-6 10Z"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      <circle cx="12" cy="11" r="2.2" fill="none" stroke="currentColor" strokeWidth="1.8" />
    </svg>
  )
}

function ExternalIcon() {
  return (
    <svg className="chat__link-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M14 4h6v6M20 4l-8 8M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function SendIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="m4 4 16 8-16 8 3.2-8L4 4Z"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function RestartIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M4 11a8 8 0 1 1 2.3 5.7M4 5v6h6"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function VolunteerCard({ volunteer }) {
  return (
    <article className="chat-volunteer">
      <h3 className="chat-volunteer__name">{volunteer.name}</h3>
      {volunteer.description && (
        <p className="chat-volunteer__description">{volunteer.description}</p>
      )}
      <div className="chat-volunteer__contacts">
        {volunteer.city && (
          <span className="chat-volunteer__meta">
            <PinIcon />
            {volunteer.city}
          </span>
        )}
        {volunteer.email && (
          <a className="chat-volunteer__meta" href={`mailto:${volunteer.email}`}>
            <MailIcon />
            {volunteer.email}
          </a>
        )}
        {volunteer.phone && (
          <a className="chat-volunteer__meta" href={`tel:${volunteer.phone.replace(/[^\d+]/g, '')}`}>
            <PhoneIcon />
            {volunteer.phone}
          </a>
        )}
      </div>
    </article>
  )
}

export default function Chatbot() {
  const [messages, setMessages] = useState([])
  const [activeMessageId, setActiveMessageId] = useState(null)
  const [pending, setPending] = useState(null)
  const [typing, setTyping] = useState(false)
  const [sending, setSending] = useState(false)
  const [usingLocal, setUsingLocal] = useState(false)
  const [inputValue, setInputValue] = useState('')
  // Pedido de contato: id da mensagem com a lista de voluntárias e se o painel está aberto.
  const [contactMessageId, setContactMessageId] = useState(null)
  const [contactOpen, setContactOpen] = useState(false)

  const engineRef = useRef('api')
  const localRef = useRef(null)
  const sessionRef = useRef(null)
  const messageIdRef = useRef(0)
  const runRef = useRef(0)
  const startedRef = useRef(false)
  const busyRef = useRef(false)
  const endRef = useRef(null)
  const inputRef = useRef(null)

  const nextId = () => {
    messageIdRef.current += 1
    return messageIdRef.current
  }

  const showError = (error, { fatal = false } = {}) => {
    const message =
      error instanceof ApiError
        ? error.message
        : 'Não foi possível continuar o atendimento. Tente novamente.'

    setMessages((current) => [
      ...current,
      {
        id: nextId(),
        role: 'bot',
        text: message,
        variant: 'error',
        canRestart: fatal,
      },
    ])

    if (fatal) {
      setPending(null)
      setActiveMessageId(null)
    }
  }

  const decorateMessage = (data) => {
    if (data.step === 'MODALITY') {
      return `Claro! 💗 Vamos encontrar o atendimento mais adequado para você.\n\n${data.message}`
    }
    return data.message
  }

  const showResponse = (data, { welcome = false } = {}) => {
    const id = nextId()

    setMessages((current) => [
      ...current,
      {
        id,
        role: 'bot',
        text: welcome && data.step === 'ROOT' ? WELCOME_MESSAGE : decorateMessage(data),
        options: data.options,
        volunteers: data.volunteers,
        links: data.links,
        finished: data.finished,
      },
    ])
    setActiveMessageId(data.inputType === 'OPTION' ? id : null)
    setPending(data.inputType === 'NONE' ? null : data)

    const contactable = data.finished && data.volunteers?.some((volunteer) => volunteer.id != null)
    setContactMessageId(contactable ? id : null)
    setContactOpen(false)
  }

  const startConversation = async (run) => {
    setTyping(true)

    try {
      let data

      if (engineRef.current === 'local') {
        localRef.current = createLocalChatbot()
        data = localRef.current.start()
      } else {
        try {
          data = await startChat()
        } catch (error) {
          if (!MODO_DEMO_PERMITIDO) {
            throw new ApiError(
              error instanceof ApiError && error.status >= 400 && error.status < 500
                ? error.message
                : ERRO_INICIO,
              error instanceof ApiError ? error.status : 0,
            )
          }
          engineRef.current = 'local'
          localRef.current = createLocalChatbot()
          setUsingLocal(true)
          data = localRef.current.start()
        }
      }

      if (run !== runRef.current) return

      sessionRef.current = data.sessionId
      await sleep(450)

      if (run !== runRef.current) return
      showResponse(data, { welcome: true })
    } catch (error) {
      if (run !== runRef.current) return
      showError(error, { fatal: true })
    } finally {
      if (run === runRef.current) setTyping(false)
    }
  }

  useEffect(() => {
    if (startedRef.current) return
    startedRef.current = true
    const run = ++runRef.current
    void startConversation(run)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }, [messages, typing])

  useEffect(() => {
    if (pending?.inputType === 'TEXT' && !typing) {
      inputRef.current?.focus({ preventScroll: true })
    }
  }, [pending, typing])

  const restart = () => {
    runRef.current += 1
    const run = runRef.current
    busyRef.current = false

    if (engineRef.current === 'local') {
      localRef.current = createLocalChatbot()
    }

    setMessages([])
    setActiveMessageId(null)
    setPending(null)
    setInputValue('')
    setSending(false)
    setTyping(false)
    setContactMessageId(null)
    setContactOpen(false)
    sessionRef.current = null

    void startConversation(run)
  }

  const submit = async (payload, userLabel) => {
    if (busyRef.current || sending || typing) return
    busyRef.current = true

    const run = runRef.current
    const previousActive = activeMessageId
    const request = { sessionId: sessionRef.current, ...payload }

    setSending(true)
    setActiveMessageId(null)
    setInputValue('')
    setMessages((current) => [...current, { id: nextId(), role: 'user', text: userLabel }])
    setTyping(true)

    try {
      let data

      if (engineRef.current === 'local') {
        data = localRef.current.process(request)
      } else {
        data = await processChat(request)
      }

      if (run !== runRef.current) return

      sessionRef.current = data.sessionId
      await sleep(550)

      if (run !== runRef.current) return
      showResponse(data)
    } catch (error) {
      if (run !== runRef.current) return

      const fatal =
        error instanceof ApiError && (error.status === 404 || error.status === 0) &&
        engineRef.current === 'api'

      await sleep(250)

      if (run !== runRef.current) return
      showError(error, { fatal })

      if (!fatal) {
        setActiveMessageId(previousActive)
      }
    } finally {
      if (run === runRef.current) {
        busyRef.current = false
        setSending(false)
        setTyping(false)
      }
    }
  }

  const requestContactDraft = async (data) => {
    if (engineRef.current === 'local') {
      await sleep(400)
      return localRef.current.contactDraft(data)
    }
    return pedirRascunho({ sessionId: sessionRef.current, ...data })
  }

  const sendContact = async (draft) => {
    if (engineRef.current === 'local') {
      await sleep(400)
      return localRef.current.contactSend(draft)
    }
    return confirmarEnvio(sessionRef.current, draft)
  }

  const handleContactSent = (result) => {
    setContactOpen(false)
    setMessages((current) => [
      ...current,
      { id: nextId(), role: 'bot', text: result.mensagem },
    ])
  }

  const handleOption = (option) => {
    void submit({ optionId: option.id }, option.label)
  }

  const handleTextSubmit = (event) => {
    event.preventDefault()
    const text = inputValue.trim()
    if (!text) return
    void submit({ payloadText: text }, text)
  }

  const inputPlaceholder =
    pending?.step === 'STATE'
      ? 'Ex.: SP ou São Paulo'
      : pending?.step === 'CITY'
        ? 'Digite o nome da cidade'
        : 'Digite sua mensagem'

  return (
    <main className="chat-page">
      <div className="container chat-page__inner">
        <h1 className="chat__sr-only">Chat de acolhimento Mulher+</h1>

        <div className="chat__toolbar">
          <p className="chat__status">
            <span className="chat__status-dot" aria-hidden="true" />
            Atendimento anônimo e seguro
            {usingLocal && (
              <span
                className="chat__demo"
                title="A API não respondeu: o chat está usando voluntárias de exemplo (fictícias)."
              >
                modo demonstração · dados fictícios
              </span>
            )}
          </p>

          <button type="button" className="chat__restart" onClick={restart}>
            <RestartIcon />
            Recomeçar
          </button>
        </div>

        <div className="chat" role="log" aria-live="polite" aria-relevant="additions text">
          {messages.map((message) =>
            message.role === 'user' ? (
              <div key={message.id} className="chat__group chat__group--user">
                <div className="chat__row chat__row--user">
                  <div className="chat__bubble chat__bubble--user">
                    <p>{message.text}</p>
                  </div>
                  <UserAvatar />
                </div>
              </div>
            ) : (
              <div key={message.id} className="chat__group">
                <div className="chat__row">
                  <BotAvatar />
                  <div
                    className={`chat__bubble${
                      message.variant === 'error' ? ' chat__bubble--error' : ''
                    }`}
                  >
                    <p>{message.text}</p>
                  </div>
                </div>

                {message.links?.length > 0 && (
                  <div className="chat__links">
                    {message.links.map((link) => (
                      <a
                        key={link.url}
                        className="chat__link"
                        href={link.url}
                        target="_blank"
                        rel="noreferrer"
                      >
                        {link.label}
                        <ExternalIcon />
                      </a>
                    ))}
                  </div>
                )}

                {message.volunteers?.length > 0 && (
                  <div className="chat__volunteers">
                    {message.volunteers.map((volunteer) => (
                      <VolunteerCard
                        key={volunteer.id ?? `${volunteer.name}-${volunteer.email ?? ''}`}
                        volunteer={volunteer}
                      />
                    ))}
                  </div>
                )}

                {message.id === contactMessageId && !contactOpen && (
                  <div className="chat__finished">
                    <button
                      type="button"
                      className="chat__option chat__option--contact"
                      onClick={() => setContactOpen(true)}
                    >
                      Quero que uma voluntária entre em contato comigo
                    </button>
                  </div>
                )}

                {message.id === contactMessageId && contactOpen && (
                  <PedidoContato
                    volunteers={message.volunteers.filter((volunteer) => volunteer.id != null)}
                    onDraft={requestContactDraft}
                    onSend={sendContact}
                    onClose={() => setContactOpen(false)}
                    onSent={handleContactSent}
                  />
                )}

                {message.options?.length > 0 &&
                  message.id === activeMessageId &&
                  !typing && (
                    <div className="chat__options" role="group" aria-label="Opções de resposta">
                      {message.options.map((option) => (
                        <button
                          key={option.id}
                          type="button"
                          className="chat__option"
                          onClick={() => handleOption(option)}
                        >
                          {option.label}
                        </button>
                      ))}
                    </div>
                  )}

                {message.finished && (
                  <div className="chat__finished">
                    <button type="button" className="chat__option" onClick={restart}>
                      Novo atendimento
                    </button>
                  </div>
                )}

                {message.canRestart && (
                  <div className="chat__finished">
                    <button type="button" className="chat__option" onClick={restart}>
                      Recomeçar conversa
                    </button>
                  </div>
                )}
              </div>
            ),
          )}

          {typing && <TypingRow />}
          <div ref={endRef} />
        </div>

        {pending?.inputType === 'TEXT' && !typing && (
          <form className="chat__composer" onSubmit={handleTextSubmit}>
            <label className="chat__sr-only" htmlFor="chat-message">
              {pending.step === 'STATE'
                ? 'Digite a sigla ou o nome do Estado'
                : pending.step === 'CITY'
                  ? 'Digite o nome da cidade'
                  : 'Digite sua mensagem'}
            </label>
            <input
              id="chat-message"
              ref={inputRef}
              className="chat__input"
              type="text"
              value={inputValue}
              placeholder={inputPlaceholder}
              maxLength={100}
              autoComplete="off"
              onChange={(event) => setInputValue(event.target.value)}
            />
            <button
              type="submit"
              className="chat__send"
              aria-label="Enviar mensagem"
              disabled={!inputValue.trim()}
            >
              <SendIcon />
            </button>
          </form>
        )}
      </div>
    </main>
  )
}
