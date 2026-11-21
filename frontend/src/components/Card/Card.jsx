import { useId } from 'react'
import './Card.css'

export default function Card({ title, description, children }) {
  const titleId = useId()

  return (
    <article className="card" aria-labelledby={titleId}>
      <h2 id={titleId} className="card__title">
        {title}
      </h2>
      {description && <p className="card__description">{description}</p>}
      {children && <div className="card__actions">{children}</div>}
    </article>
  )
}
