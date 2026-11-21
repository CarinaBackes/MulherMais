import './Button.css'

function ArrowIcon() {
  return (
    <svg className="button__icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path
        d="M4 12h15m-6-6 6 6-6 6"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

export default function Button({
  children,
  href,
  variant = 'primary',
  size = 'md',
  showArrow = true,
  ...rest
}) {
  const className = `button button--${variant} button--${size}`
  const content = (
    <>
      {children}
      {showArrow && <ArrowIcon />}
    </>
  )

  if (href) {
    return (
      <a href={href} className={className} {...rest}>
        {content}
      </a>
    )
  }

  return (
    <button type="button" className={className} {...rest}>
      {content}
    </button>
  )
}
