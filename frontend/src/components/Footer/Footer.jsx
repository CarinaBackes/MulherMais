import Logo from '../Logo/Logo'
import './Footer.css'

const EMERGENCY_CONTACTS = [
  { number: '180', description: 'Central de Atendimento à Mulher' },
  { number: '190', description: 'Polícia Militar (emergência)' },
]

export default function Footer() {
  const currentYear = new Date().getFullYear()

  return (
    <footer className="footer">
      <div className="container footer__inner">
        <div className="footer__brand">
          <Logo />
          <p className="footer__tagline">
            Acolhimento, informação e proteção para mulheres, com segurança e sigilo.
          </p>
        </div>

        <section className="footer__emergency" aria-labelledby="footer-emergency-title">
          <h2 id="footer-emergency-title" className="footer__title">
            Em caso de emergência
          </h2>
          <ul className="footer__contacts">
            {EMERGENCY_CONTACTS.map((contact) => (
              <li key={contact.number} className="footer__contact">
                <a href={`tel:${contact.number}`} className="footer__phone">
                  {contact.number}
                </a>
                <span>{contact.description}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>

      <div className="container footer__bottom">
        <p>© {currentYear} Mulher+. Todos os direitos reservados.</p>
      </div>
    </footer>
  )
}
