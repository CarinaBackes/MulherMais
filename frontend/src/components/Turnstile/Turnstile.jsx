import { useEffect, useRef } from 'react'

const SCRIPT_URL = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
let carregamento = null

function carregarScript() {
  if (window.turnstile) return Promise.resolve(window.turnstile)
  if (!carregamento) {
    carregamento = new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = SCRIPT_URL
      script.async = true
      script.onload = () => resolve(window.turnstile)
      script.onerror = () => {
        carregamento = null
        reject(new Error('Falha ao carregar o Turnstile'))
      }
      document.head.appendChild(script)
    })
  }
  return carregamento
}

/**
 * Verificação "não sou um robô" (Cloudflare Turnstile). Só é mostrada quando a API informa uma
 * chave pública. Chama onToken com o token (ou '' quando expira). Troque `versao` para reiniciar.
 */
export default function Turnstile({ siteKey, onToken, versao = 0 }) {
  const container = useRef(null)
  const onTokenRef = useRef(onToken)

  useEffect(() => {
    onTokenRef.current = onToken
  }, [onToken])

  useEffect(() => {
    if (!siteKey) return undefined
    let widgetId = null
    let ativo = true

    carregarScript()
      .then((turnstile) => {
        if (!ativo || !container.current) return
        widgetId = turnstile.render(container.current, {
          sitekey: siteKey,
          language: 'pt-br',
          callback: (token) => onTokenRef.current(token),
          'expired-callback': () => onTokenRef.current(''),
          'error-callback': () => onTokenRef.current(''),
        })
      })
      .catch(() => onTokenRef.current(''))

    return () => {
      ativo = false
      if (widgetId !== null && window.turnstile) window.turnstile.remove(widgetId)
    }
  }, [siteKey, versao])

  if (!siteKey) return null
  return <div ref={container} className="turnstile" />
}
