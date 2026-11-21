import './SecaoEmBreve.css'

export default function SecaoEmBreve({ id, title, description }) {
  const titleId = `${id}-title`

  return (
    <section id={id} className="secao-em-breve" aria-labelledby={titleId}>
      <div className="container secao-em-breve__inner">
        <h2 id={titleId} className="secao-em-breve__title">
          {title}
        </h2>
        <div className="secao-em-breve__card">
          <span className="secao-em-breve__badge">Em breve</span>
          <p className="secao-em-breve__description">{description}</p>
        </div>
      </div>
    </section>
  )
}
