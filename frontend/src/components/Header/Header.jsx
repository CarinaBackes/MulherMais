import { useEffect, useState } from 'react'
import Logo from '../Logo/Logo'
import Button from '../Button/Button'
import './Header.css'

const NAV_LINKS = [
  { label: 'Início', href: '#inicio' },
  { label: 'Ajuda', href: '#ajuda', page: 'chat' },
  { label: 'Projetos', href: '#projetos' },
  { label: 'Materiais', href: '#materiais' },
  { label: 'Quem somos', href: '#quem-somos' },
]

const SECTION_IDS = NAV_LINKS.filter((link) => !link.page).map((link) => link.href.slice(1))

function useActiveSection(enabled) {
  const [activeSection, setActiveSection] = useState(SECTION_IDS[0])

  useEffect(() => {
    if (!enabled) return undefined

    const update = () => {
      const marker = window.innerHeight * 0.4
      let current = SECTION_IDS[0]
      let currentTop = -Infinity

      SECTION_IDS.forEach((id) => {
        const top = document.getElementById(id)?.getBoundingClientRect().top
        if (top !== undefined && top <= marker && top > currentTop) {
          current = id
          currentTop = top
        }
      })

      setActiveSection(current)
    }

    update()
    window.addEventListener('scroll', update, { passive: true })
    window.addEventListener('resize', update)

    return () => {
      window.removeEventListener('scroll', update)
      window.removeEventListener('resize', update)
    }
  }, [enabled])

  return activeSection
}

/** Endereço neutro para onde o botão "Sair rápido" leva. */
const SAIDA_RAPIDA_URL = 'https://www.google.com/search?q=previs%C3%A3o+do+tempo'

/**
 * Saída rápida: troca a página atual por um site neutro sem deixar o Mulher+ no botão
 * "voltar" desta aba e apaga o que o site guardou nesta sessão.
 */
function sairRapido() {
  try {
    window.sessionStorage.clear()
  } catch {
    // navegação privada ou armazenamento bloqueado: segue para a saída mesmo assim
  }
  window.location.replace(SAIDA_RAPIDA_URL)
}

function ExitIcon() {
  return (
    <svg className="header__exit-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3M10 8l-4 4 4 4M6 12h10"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

export default function Header({ activeView = 'home' }) {
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const activeSection = useActiveSection(activeView === 'home')

  const closeMenu = () => setIsMenuOpen(false)

  // Fecha o menu do celular ao trocar de página ou apertar Esc.
  useEffect(() => {
    if (!isMenuOpen) return undefined

    const close = () => setIsMenuOpen(false)
    const onKeyDown = (event) => {
      if (event.key === 'Escape') close()
    }

    window.addEventListener('hashchange', close)
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('hashchange', close)
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [isMenuOpen])

  return (
    <header className="header">
      <div className="container header__inner">
        <a href="#inicio" className="header__brand" aria-label="Mulher+, ir para o início">
          <Logo />
        </a>

        <nav
          id="main-nav"
          className={`header__nav${isMenuOpen ? ' is-open' : ''}`}
          aria-label="Navegação principal"
        >
          <ul className="header__list">
            {NAV_LINKS.map((link) => {
              const isActive = link.page
                ? link.page === activeView
                : activeView === 'home' && activeSection === link.href.slice(1)

              return (
                <li key={link.href}>
                  <a
                    className={`header__link${isActive ? ' is-active' : ''}`}
                    href={link.href}
                    aria-current={isActive ? 'page' : undefined}
                    onClick={closeMenu}
                  >
                    {link.label}
                  </a>
                </li>
              )
            })}
            <li>
              <Button
                href="#voluntaria"
                size="sm"
                showArrow={false}
                aria-current={activeView === 'voluntaria' ? 'page' : undefined}
                onClick={closeMenu}
              >
                Seja voluntária
              </Button>
            </li>
          </ul>
        </nav>

        <div className="header__actions">
          <button
            type="button"
            className="header__exit"
            title="Sai do Mulher+ na hora e abre um site neutro"
            onClick={sairRapido}
          >
            <ExitIcon />
            Sair rápido
          </button>

          <button
            type="button"
            className="header__toggle"
            aria-label={isMenuOpen ? 'Fechar menu' : 'Abrir menu'}
            aria-expanded={isMenuOpen}
            aria-controls="main-nav"
            onClick={() => setIsMenuOpen((open) => !open)}
          >
            <span className="header__toggle-bar" />
            <span className="header__toggle-bar" />
            <span className="header__toggle-bar" />
          </button>
        </div>
      </div>
    </header>
  )
}
