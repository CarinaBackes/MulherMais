import { useEffect, useState } from 'react'
import Header from './components/Header/Header'
import Card from './components/Card/Card'
import Button from './components/Button/Button'
import Footer from './components/Footer/Footer'
import Chatbot from './components/Chatbot/Chatbot'
import Materiais from './components/Materiais/Materiais'
import { ChamadaVoluntaria, Projetos, QuemSomos } from './components/Institucional/Institucional'
import CadastroVoluntaria from './pages/CadastroVoluntaria/CadastroVoluntaria'
import PainelEquipe from './pages/PainelEquipe/PainelEquipe'
import './App.css'

const CHAT_HASH = '#ajuda'

/** Endereços que abrem uma página própria; os demais rolam até uma seção da página inicial. */
const ROUTES = {
  [CHAT_HASH]: 'chat',
  '#voluntaria': 'voluntaria',
  '#equipe': 'equipe',
}

const QUICK_LINKS = [
  { label: 'Quem somos', href: '#quem-somos', variant: 'primary' },
  { label: 'Materiais', href: '#materiais', variant: 'secondary' },
  { label: 'Quero ser voluntária', href: '#voluntaria', variant: 'accent' },
  { label: 'Projetos', href: '#projetos', variant: 'dark' },
]

function LockIcon() {
  return (
    <svg className="hero__badge-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <rect x="5" y="11" width="14" height="10" rx="2" fill="none" stroke="currentColor" strokeWidth="2" />
      <path d="M8 11V8a4 4 0 0 1 8 0v3" fill="none" stroke="currentColor" strokeWidth="2" />
    </svg>
  )
}

function getViewFromHash() {
  return ROUTES[window.location.hash] ?? 'home'
}

function Home() {
  return (
    <main id="inicio" className="main">
      <section className="container hero" aria-labelledby="hero-title">
        <p className="hero__badge">
          <LockIcon />
          Ambiente seguro e confidencial · Não pedimos dados sensíveis para orientar
        </p>
        <h1 id="hero-title" className="hero__title">
          Você não está sozinha.
        </h1>
        <p className="hero__subtitle">
          Uma plataforma feita para acolher e conectar mulheres ao apoio psicológico, à
          orientação jurídica, ao atendimento médico e a uma rede de assistência segura, acessível e humana.
        </p>

        <div className="hero__actions">
          <Button href={CHAT_HASH} size="lg">
            Conversar com o Chatbot
          </Button>
          <span className="hero__actions-note">
            Atendimento anônimo, gratuito e disponível agora
          </span>
        </div>
      </section>

      <section className="container cards" aria-label="Como podemos ajudar">
        <Card
          title="Preciso de ajuda"
          description="Triagem guiada para encontrar orientação sobre denúncia e apoio psicológico, jurídico ou médico perto de você. Sem julgamentos e no seu tempo."
        >
          <Button href={CHAT_HASH} size="lg">
            Começar agora
          </Button>
        </Card>

        <Card
          title="Informação, apoio e proteção."
          description="Em poucos passos, encontramos opções de ajuda perto de você. Tudo aqui é confidencial, e o botão “Sair rápido”, no topo da página, fecha o site na hora."
        >
          <div className="cards__links">
            {QUICK_LINKS.map((link) => (
              <Button key={link.href} href={link.href} variant={link.variant}>
                {link.label}
              </Button>
            ))}
          </div>
        </Card>
      </section>

      <Projetos />

      <Materiais />

      <QuemSomos />

      <ChamadaVoluntaria />
    </main>
  )
}

const PAGES = {
  home: Home,
  chat: Chatbot,
  voluntaria: CadastroVoluntaria,
  equipe: PainelEquipe,
}

const PAGE_TITLES = {
  home: 'Mulher+ | Você não está sozinha',
  chat: 'Chat de acolhimento | Mulher+',
  voluntaria: 'Seja voluntária | Mulher+',
  equipe: 'Painel da equipe | Mulher+',
}

export default function App() {
  const [view, setView] = useState(getViewFromHash)

  useEffect(() => {
    const onHashChange = () => setView(getViewFromHash())

    window.addEventListener('hashchange', onHashChange)
    return () => window.removeEventListener('hashchange', onHashChange)
  }, [])

  useEffect(() => {
    document.title = PAGE_TITLES[view]
  }, [view])

  useEffect(() => {
    if (view !== 'home') {
      window.scrollTo({ top: 0, behavior: 'auto' })
      return undefined
    }

    const hash = window.location.hash

    if (!hash || ROUTES[hash]) {
      return undefined
    }

    if (hash === '#inicio') {
      window.scrollTo({ top: 0, behavior: 'smooth' })
      return undefined
    }

    const frame = window.requestAnimationFrame(() => {
      document.getElementById(hash.slice(1))?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    })

    return () => window.cancelAnimationFrame(frame)
  }, [view])

  const Page = PAGES[view]

  return (
    <>
      <Header activeView={view} />

      <Page />

      <Footer />
    </>
  )
}
