import Button from '../Button/Button'
import './Institucional.css'

const PROJETOS = [
  {
    titulo: 'Chat de acolhimento',
    texto:
      'Triagem anônima que orienta sobre denúncia e indica voluntárias para ajuda psicológica, jurídica ou médica, online ou na cidade da usuária.',
    href: '#ajuda',
    acao: 'Abrir o chat',
  },
  {
    titulo: 'Rede de voluntárias',
    texto:
      'Psicólogas, advogadas e médicas que atendem de graça. O registro de cada uma no CRP, na OAB ou no CRM é conferido antes de ela aparecer no chat.',
    href: '#voluntaria',
    acao: 'Quero participar',
  },
  {
    titulo: 'Guia do boletim de ocorrência online',
    texto:
      'Passo a passo para registrar a ocorrência na Delegacia Online da Mulher do Rio Grande do Sul, com os telefones de emergência.',
    href: '#materiais',
    acao: 'Ver o guia',
  },
]

const PRINCIPIOS = [
  {
    titulo: 'Sigilo',
    texto:
      'O chat não pede nome nem documentos e não guarda o que você digita. No pedido de contato, só segue para a voluntária o que você autorizar.',
  },
  {
    titulo: 'Profissionais conferidas',
    texto:
      'Só aparecem no chat voluntárias com registro profissional ativo, conferido nas consultas oficiais dos conselhos, e aprovadas pela equipe.',
  },
  {
    titulo: 'Gratuito',
    texto: 'Nenhum atendimento indicado pelo Mulher+ é cobrado.',
  },
]

export function QuemSomos() {
  return (
    <section id="quem-somos" className="institucional" aria-labelledby="quem-somos-title">
      <div className="container institucional__inner">
        <h2 id="quem-somos-title" className="institucional__title">
          Quem somos
        </h2>
        <p className="institucional__lead">
          O Mulher+ é uma plataforma gratuita que acolhe mulheres em situação de violência e as
          conecta a informação e a profissionais voluntárias. Você conversa com o chatbot no seu
          tempo, sem se identificar, e encontra caminhos para denunciar e para receber apoio
          psicológico, jurídico ou médico.
        </p>
        <ul className="institucional__grid">
          {PRINCIPIOS.map((item) => (
            <li key={item.titulo} className="institucional__card">
              <h3 className="institucional__card-title">{item.titulo}</h3>
              <p>{item.texto}</p>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}

export function Projetos() {
  return (
    <section id="projetos" className="institucional" aria-labelledby="projetos-title">
      <div className="container institucional__inner">
        <h2 id="projetos-title" className="institucional__title">
          Projetos
        </h2>
        <p className="institucional__lead">O que o Mulher+ já oferece hoje:</p>
        <ul className="institucional__grid">
          {PROJETOS.map((item) => (
            <li key={item.titulo} className="institucional__card">
              <h3 className="institucional__card-title">{item.titulo}</h3>
              <p>{item.texto}</p>
              <Button href={item.href} variant="secondary" size="sm">
                {item.acao}
              </Button>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}

export function ChamadaVoluntaria() {
  return (
    <section id="faca-parte" className="institucional" aria-labelledby="faca-parte-title">
      <div className="container institucional__inner">
        <h2 id="faca-parte-title" className="institucional__title">
          Seja voluntária
        </h2>
        <div className="institucional__destaque">
          <p>
            É psicóloga, advogada ou médica? Cadastre-se para atender mulheres que procuram o
            Mulher+, online ou na sua cidade. Conferimos seu registro no conselho profissional e,
            depois da aprovação, você passa a aparecer no chat e a receber pedidos de contato por
            e-mail.
          </p>
          <Button href="#voluntaria">Quero me cadastrar</Button>
        </div>
      </div>
    </section>
  )
}
