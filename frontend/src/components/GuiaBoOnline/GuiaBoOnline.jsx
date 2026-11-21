import { useEffect, useRef, useState } from 'react'
import { STEPS } from './guiaBoOnlineSteps'
import './GuiaBoOnline.css'

function CheckIcon({ className }) {
  return (
    <svg className={className} viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="m5 12.5 4.2 4.2L19 7"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.4"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function ExternalIcon() {
  return (
    <svg className="guia__link-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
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

function LightbulbIcon() {
  return (
    <svg className="guia__tip-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.6 10.8c.7.5 1.1 1.3 1.1 2.2h5c0-.9.4-1.7 1.1-2.2A6 6 0 0 0 12 3Z"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function ViolenciaIcon() {
  return (
    <svg className="guia-choice__icon" viewBox="0 0 48 48" aria-hidden="true" focusable="false">
      <rect
        x="6"
        y="8"
        width="16"
        height="30"
        rx="8"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.4"
      />
      <path
        d="m10 19 8 8m0-8-8 8"
        stroke="#d9304f"
        strokeWidth="2.6"
        strokeLinecap="round"
      />
      <circle cx="31" cy="20" r="9" fill="none" stroke="currentColor" strokeWidth="2.4" />
      <path
        d="M20 42c1.5-6 6-9 11-9s9.5 3 11 9"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
    </svg>
  )
}

function DescumprimentoIcon() {
  return (
    <svg className="guia-choice__icon" viewBox="0 0 48 48" aria-hidden="true" focusable="false">
      <circle cx="12" cy="9" r="3.5" fill="currentColor" />
      <path d="M8 15h8v14h-2v12h-4V29H8Z" fill="currentColor" />
      <circle cx="36" cy="9" r="3.5" fill="currentColor" />
      <path d="M32 15h8l3 15h-4v11h-6V30h-4Z" fill="currentColor" />
      <path d="M24 4v40" stroke="currentColor" strokeWidth="1.6" />
      <path
        d="M19 38h10m-8-2.5L18.5 38l2.5 2.5m6-5L29.5 38 27 40.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

const CHOICE_ICONS = {
  violencia: ViolenciaIcon,
  descumprimento: DescumprimentoIcon,
}

function MockBrowser({ children }) {
  return (
    <div className="guia-mock">
      <div className="guia-mock__bar" aria-hidden="true">
        <span className="guia-mock__dots">
          <span />
          <span />
          <span />
        </span>
        <span className="guia-mock__url">delegaciaonline.rs.gov.br</span>
      </div>
      <div className="guia-mock__body">{children}</div>
      <p className="guia-mock__note">Simulação para treinar. Nada é enviado.</p>
    </div>
  )
}

function ChecklistStep({ step, checked, onToggle }) {
  const allChecked = checked.length === step.items.length

  return (
    <>
      <ul className="guia-checklist">
        {step.items.map((item, index) => (
          <li key={item}>
            <label className="guia-checklist__item">
              <input
                type="checkbox"
                className="guia__sr-only"
                checked={checked.includes(index)}
                onChange={() => onToggle(index)}
              />
              <span className="guia-checklist__box" aria-hidden="true">
                <CheckIcon />
              </span>
              <span>{item}</span>
            </label>
          </li>
        ))}
      </ul>
      <div aria-live="polite">
        {allChecked && <p className="guia-feedback guia-feedback--ok">{step.doneMessage}</p>}
      </div>
    </>
  )
}

function ChoiceStep({ step, selected, onSelect }) {
  const selectedOption = step.options.find((option) => option.id === selected)

  return (
    <MockBrowser>
      <p className="guia-mock__heading">Registre sua Ocorrência Policial</p>
      <div className="guia-choice" role="group" aria-label="Tipos de ocorrência">
        {step.options.map((option) => {
          const Icon = CHOICE_ICONS[option.icon]

          return (
            <button
              key={option.id}
              type="button"
              className={`guia-choice__option${option.id === selected ? ' is-selected' : ''}`}
              aria-pressed={option.id === selected}
              onClick={() => onSelect(option.id)}
            >
              <Icon />
              <span className="guia-choice__label">{option.label}</span>
            </button>
          )
        })}
      </div>
      <div aria-live="polite">
        {selectedOption && (
          <p key={selectedOption.id} className="guia-feedback">
            {selectedOption.description}
          </p>
        )}
      </div>
    </MockBrowser>
  )
}

function AcknowledgeStep({ step, acknowledged, onAcknowledge }) {
  const finished = acknowledged >= step.notices.length

  return (
    <MockBrowser>
      <p className="guia-mock__heading">Antes de começar é importante saber</p>
      <div className="guia-notices" aria-live="polite">
        {step.notices.slice(0, acknowledged + 1).map((notice, index) => {
          const isCurrent = index === acknowledged

          return (
            <div
              key={notice.title}
              className={`guia-notice${isCurrent ? ' is-current' : ' is-read'}`}
            >
              <p className="guia-notice__title">
                {!isCurrent && <CheckIcon className="guia-notice__check" />}
                {notice.title}
              </p>
              <p className="guia-notice__text">{notice.text}</p>
              {isCurrent && (
                <button type="button" className="guia-notice__button" onClick={onAcknowledge}>
                  {notice.button ?? 'Entendi'}
                </button>
              )}
            </div>
          )
        })}
      </div>
      {finished && <p className="guia-feedback guia-feedback--ok">{step.doneMessage}</p>}
    </MockBrowser>
  )
}

function QuestionsStep({ step, answers, onAnswer }) {
  return (
    <MockBrowser>
      <p className="guia-mock__heading">Como ocorreu o fato?</p>
      <ul className="guia-questions">
        {step.questions.map((question) => {
          const answer = answers[question.id]
          const isAlert = answer && answer === question.alertOn

          return (
            <li key={question.id} className="guia-question">
              <p className="guia-question__text" id={`guia-q-${question.id}`}>
                {question.text}
              </p>
              <div
                className="guia-question__answers"
                role="group"
                aria-labelledby={`guia-q-${question.id}`}
              >
                {[
                  { value: 'yes', label: 'Sim' },
                  { value: 'no', label: 'Não' },
                ].map((option) => (
                  <button
                    key={option.value}
                    type="button"
                    className={`guia-question__answer${answer === option.value ? ' is-selected' : ''}`}
                    aria-pressed={answer === option.value}
                    onClick={() => onAnswer(question.id, option.value)}
                  >
                    {option.label}
                  </button>
                ))}
              </div>
              <div aria-live="polite">
                {answer && (
                  <p
                    key={answer}
                    className={`guia-feedback${isAlert ? ' guia-feedback--alert' : ''}`}
                  >
                    {question[answer]}
                  </p>
                )}
              </div>
            </li>
          )
        })}
      </ul>
    </MockBrowser>
  )
}

function InfoStep({ step }) {
  return (
    <ol className="guia-points">
      {step.points.map((point, index) => (
        <li key={point} className="guia-points__item">
          <span className="guia-points__number" aria-hidden="true">
            {index + 1}
          </span>
          <span>{point}</span>
        </li>
      ))}
    </ol>
  )
}

const INITIAL_PROGRESS = {
  checked: [],
  choice: null,
  acknowledged: 0,
  answers: {},
}

export default function GuiaBoOnline() {
  const [current, setCurrent] = useState(0)
  const [progress, setProgress] = useState(INITIAL_PROGRESS)
  const sectionRef = useRef(null)
  const titleRef = useRef(null)
  const navigatedRef = useRef(false)

  const step = STEPS[current]
  const isFirst = current === 0
  const isLast = current === STEPS.length - 1

  useEffect(() => {
    if (!navigatedRef.current) return

    titleRef.current?.focus({ preventScroll: true })

    if (sectionRef.current && sectionRef.current.getBoundingClientRect().top < 0) {
      sectionRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  }, [current])

  const goTo = (index) => {
    navigatedRef.current = true
    setCurrent(Math.min(Math.max(index, 0), STEPS.length - 1))
  }

  const restart = () => {
    setProgress(INITIAL_PROGRESS)
    goTo(0)
  }

  const toggleChecked = (index) => {
    setProgress((state) => ({
      ...state,
      checked: state.checked.includes(index)
        ? state.checked.filter((item) => item !== index)
        : [...state.checked, index],
    }))
  }

  const renderContent = () => {
    switch (step.type) {
      case 'checklist':
        return <ChecklistStep step={step} checked={progress.checked} onToggle={toggleChecked} />
      case 'choice':
        return (
          <ChoiceStep
            step={step}
            selected={progress.choice}
            onSelect={(choice) => setProgress((state) => ({ ...state, choice }))}
          />
        )
      case 'acknowledge':
        return (
          <AcknowledgeStep
            step={step}
            acknowledged={progress.acknowledged}
            onAcknowledge={() =>
              setProgress((state) => ({ ...state, acknowledged: state.acknowledged + 1 }))
            }
          />
        )
      case 'questions':
        return (
          <QuestionsStep
            step={step}
            answers={progress.answers}
            onAnswer={(id, value) =>
              setProgress((state) => ({ ...state, answers: { ...state.answers, [id]: value } }))
            }
          />
        )
      default:
        return <InfoStep step={step} />
    }
  }

  return (
    <section ref={sectionRef} className="guia" aria-labelledby="guia-title">
      <header className="guia__header">
        <p className="guia__eyebrow">Passo a passo</p>
        <h3 id="guia-title" className="guia__title">
          Como registrar um boletim de ocorrência online
        </h3>
        <p className="guia__intro">
          Guia baseado na Delegacia de Polícia Online da Mulher do Rio Grande do Sul. Siga no seu
          ritmo: você pode voltar ou pular para qualquer passo.
        </p>
      </header>

      <div className="guia__progress">
        <p className="guia__counter" aria-live="polite">
          Passo {current + 1} de {STEPS.length}
        </p>
        <div
          className="guia__bar"
          role="progressbar"
          aria-label="Progresso do passo a passo"
          aria-valuemin={1}
          aria-valuemax={STEPS.length}
          aria-valuenow={current + 1}
        >
          <span
            className="guia__bar-fill"
            style={{ width: `${((current + 1) / STEPS.length) * 100}%` }}
          />
        </div>
      </div>

      <div className="guia__layout">
        <nav className="guia__nav-steps" aria-label="Passos do guia">
          <ol className="guia__steps">
            {STEPS.map((item, index) => {
              const status = index === current ? ' is-current' : index < current ? ' is-done' : ''

              return (
                <li key={item.id}>
                  <button
                    type="button"
                    className={`guia__step${status}`}
                    aria-current={index === current ? 'step' : undefined}
                    aria-label={`Passo ${index + 1}: ${item.title}`}
                    onClick={() => goTo(index)}
                  >
                    <span className="guia__step-number" aria-hidden="true">
                      {index < current ? <CheckIcon /> : index + 1}
                    </span>
                    <span className="guia__step-label" aria-hidden="true">
                      {item.title}
                    </span>
                  </button>
                </li>
              )
            })}
          </ol>
        </nav>

        <article key={step.id} className="guia__panel">
          <p className="guia__panel-kicker">Passo {current + 1}</p>
          <h4 ref={titleRef} tabIndex={-1} className="guia__panel-title">
            {step.title}
          </h4>
          <p className="guia__panel-summary">{step.summary}</p>

          <div className="guia__panel-content">{renderContent()}</div>

          {step.tip && (
            <p className="guia__tip">
              <LightbulbIcon />
              <span>{step.tip}</span>
            </p>
          )}

          {step.links?.length > 0 && (
            <div className="guia__links">
              {step.links.map((link) => (
                <a
                  key={link.url}
                  className="guia__link"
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

          <div className="guia__nav">
            <button
              type="button"
              className="guia__nav-button guia__nav-button--ghost"
              onClick={() => goTo(current - 1)}
              disabled={isFirst}
            >
              Anterior
            </button>

            {isLast ? (
              <button type="button" className="guia__nav-button" onClick={restart}>
                Ver do início
              </button>
            ) : (
              <button type="button" className="guia__nav-button" onClick={() => goTo(current + 1)}>
                Próximo passo
              </button>
            )}
          </div>
        </article>
      </div>
    </section>
  )
}
