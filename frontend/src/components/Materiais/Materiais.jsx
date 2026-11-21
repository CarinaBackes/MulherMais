import GuiaBoOnline from '../GuiaBoOnline/GuiaBoOnline'
import { DOL_DELEGACIAS_URL } from '../GuiaBoOnline/guiaBoOnlineSteps'
import './Materiais.css'

const HELP_CONTACTS = [
  { number: '190', label: 'Polícia Militar', description: 'Se você está em perigo agora' },
  {
    number: '180',
    label: 'Central de Atendimento à Mulher',
    description: 'Orientação 24 horas, gratuita e sigilosa',
  },
  { number: '197', label: 'Polícia Civil do RS', description: 'Informações e ocorrências' },
  { number: '181', label: 'Disque Denúncia', description: 'Denúncia anônima' },
]

const WHATSAPP_DENUNCIA = {
  label: '(55) 98454-1004',
  url: 'https://wa.me/5555984541004',
}

export default function Materiais() {
  return (
    <section id="materiais" className="materiais" aria-labelledby="materiais-title">
      <div className="container materiais__inner">
        <header className="materiais__hero">
          <h2 id="materiais-title" className="materiais__title">
            Materiais
          </h2>
          <p className="materiais__subtitle">
            Conteúdos práticos para você entender seus direitos e saber o que fazer, no seu tempo.
          </p>
        </header>

        <p className="materiais__alert" role="note">
          <strong>Está em perigo agora?</strong> Não espere: ligue <a href="tel:190">190</a>.
        </p>

        <GuiaBoOnline />

        <section className="materiais-help" aria-labelledby="materiais-help-title">
          <div className="materiais-help__intro">
            <h3 id="materiais-help-title" className="materiais-help__title">
              Prefere falar com alguém ou ir pessoalmente?
            </h3>
            <p className="materiais-help__text">
              O registro online é uma opção, não uma obrigação. Você também pode registrar a
              ocorrência em qualquer Delegacia de Polícia.
            </p>
            <a
              className="materiais-help__link"
              href={DOL_DELEGACIAS_URL}
              target="_blank"
              rel="noreferrer"
            >
              Encontrar Delegacias da Mulher no RS
            </a>
          </div>

          <ul className="materiais-help__contacts">
            {HELP_CONTACTS.map((contact) => (
              <li key={contact.number} className="materiais-help__contact">
                <a href={`tel:${contact.number}`} className="materiais-help__number">
                  {contact.number}
                </a>
                <span className="materiais-help__label">{contact.label}</span>
                <span className="materiais-help__description">{contact.description}</span>
              </li>
            ))}
            <li className="materiais-help__contact">
              <a
                href={WHATSAPP_DENUNCIA.url}
                className="materiais-help__number materiais-help__number--small"
                target="_blank"
                rel="noreferrer"
              >
                {WHATSAPP_DENUNCIA.label}
              </a>
              <span className="materiais-help__label">WhatsApp/Telegram da Polícia Civil</span>
              <span className="materiais-help__description">Denúncia anônima e sigilosa</span>
            </li>
          </ul>
        </section>
      </div>
    </section>
  )
}
