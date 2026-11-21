import ChatbotError from './chatbotError'

/**
 * Motor local do chatbot.
 *
 * Ele replica o mesmo fluxo e os mesmos dados de exemplo da API Spring Boot
 * (`backend/src/main/resources/data.sql`). Serve como demonstração quando o
 * back-end não está rodando durante o desenvolvimento do front-end.
 */

const STATES = [
  { uf: 'AC', name: 'Acre' },
  { uf: 'AL', name: 'Alagoas' },
  { uf: 'AP', name: 'Amapá' },
  { uf: 'AM', name: 'Amazonas' },
  { uf: 'BA', name: 'Bahia' },
  { uf: 'CE', name: 'Ceará' },
  { uf: 'DF', name: 'Distrito Federal' },
  { uf: 'ES', name: 'Espírito Santo' },
  { uf: 'GO', name: 'Goiás' },
  { uf: 'MA', name: 'Maranhão' },
  { uf: 'MT', name: 'Mato Grosso' },
  { uf: 'MS', name: 'Mato Grosso do Sul' },
  { uf: 'MG', name: 'Minas Gerais' },
  { uf: 'PA', name: 'Pará' },
  { uf: 'PB', name: 'Paraíba' },
  { uf: 'PR', name: 'Paraná' },
  { uf: 'PE', name: 'Pernambuco' },
  { uf: 'PI', name: 'Piauí' },
  { uf: 'RJ', name: 'Rio de Janeiro' },
  { uf: 'RN', name: 'Rio Grande do Norte' },
  { uf: 'RS', name: 'Rio Grande do Sul' },
  { uf: 'RO', name: 'Rondônia' },
  { uf: 'RR', name: 'Roraima' },
  { uf: 'SC', name: 'Santa Catarina' },
  { uf: 'SP', name: 'São Paulo' },
  { uf: 'SE', name: 'Sergipe' },
  { uf: 'TO', name: 'Tocantins' },
]

const CITIES = [
  { name: 'São Paulo', uf: 'SP' },
  { name: 'Campinas', uf: 'SP' },
  { name: 'Santos', uf: 'SP' },
  { name: 'Rio de Janeiro', uf: 'RJ' },
  { name: 'Niterói', uf: 'RJ' },
  { name: 'Belo Horizonte', uf: 'MG' },
  { name: 'Curitiba', uf: 'PR' },
  { name: 'Salvador', uf: 'BA' },
  { name: 'Porto Alegre', uf: 'RS' },
  { name: 'Brasília', uf: 'DF' },
]

const VOLUNTEERS = [
  {
    name: 'Dra. Ana Souza (exemplo)',
    serviceType: 'PSYCHOLOGICAL',
    remote: true,
    email: 'ana.souza@exemplo.org',
    phone: '(11) 90000-0001',
    description: 'Psicóloga voluntária, atendimento por vídeo.',
    city: null,
  },
  {
    name: 'Instituto Acolher (exemplo)',
    serviceType: 'LEGAL',
    remote: true,
    email: 'contato@acolher.exemplo.org',
    phone: '(11) 90000-0002',
    description: 'Orientação jurídica gratuita por vídeo e telefone.',
    city: null,
  },
  {
    name: 'Clínica Mulher Viva (exemplo)',
    serviceType: 'PSYCHOLOGICAL',
    remote: false,
    email: 'contato@mulherviva.exemplo.org',
    phone: '(11) 90000-0003',
    description: 'Atendimento psicológico presencial.',
    city: 'São Paulo',
  },
  {
    name: 'Rede de Advogadas Solidárias (exemplo)',
    serviceType: 'LEGAL',
    remote: false,
    email: 'rede@advogadas.exemplo.org',
    phone: '(11) 90000-0004',
    description: 'Assistência jurídica presencial.',
    city: 'São Paulo',
  },
  {
    name: 'Dra. Beatriz Lima (exemplo)',
    serviceType: 'PSYCHOLOGICAL',
    remote: false,
    email: 'beatriz.lima@exemplo.org',
    phone: '(21) 90000-0005',
    description: 'Psicóloga voluntária.',
    city: 'Rio de Janeiro',
  },
  {
    name: 'Coletivo Justiça Para Elas (exemplo)',
    serviceType: 'LEGAL',
    remote: false,
    email: 'coletivo@justica.exemplo.org',
    phone: '(19) 90000-0006',
    description: 'Atendimento jurídico presencial.',
    city: 'Campinas',
  },
]

const OPTIONS = {
  root: [
    { id: 1, label: 'Preciso fazer uma denúncia' },
    { id: 2, label: 'Não sei' },
    { id: 3, label: 'Preciso de ajuda psicológica' },
    { id: 4, label: 'Preciso de auxílio jurídico' },
  ],
  info: [{ id: 5, label: 'Voltar ao menu principal' }],
  modality: [
    { id: 6, label: 'Online' },
    { id: 7, label: 'Presencial' },
  ],
  retry: [
    { id: 8, label: 'Procurar novamente' },
    { id: 9, label: 'Procurar por opções na modalidade à distância' },
  ],
}

const MESSAGES = {
  root: 'No que podemos ajudar?',
  report:
    'Para denunciar, você pode registrar um boletim de ocorrência online na delegacia eletrônica do seu Estado. Em caso de perigo imediato, ligue para a Polícia: 190. Para orientação e denúncia de violência contra a mulher, ligue também para o 180. Veja o passo a passo no link abaixo.',
  unsure:
    'O Mulher+ é um site que conecta mulheres a apoio e informação: você pode (1) fazer uma denúncia, com orientação para registrar boletim de ocorrência e telefones de emergência; (2) receber ajuda psicológica ou (3) auxílio jurídico, de forma online ou presencial, com voluntárias e entidades parceiras da sua cidade.',
  modality: 'Como você prefere ser atendida?',
  state: 'Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.',
  city: 'Qual é o nome da sua cidade?',
  cityNotFound:
    'Não encontramos essa cidade. Confira a grafia e tente novamente. Você também pode buscar em cidades vizinhas ou optar pelo atendimento online.',
  noVolunteers:
    'Ainda não temos voluntárias cadastradas nessa cidade. Você pode tentar uma cidade vizinha ou optar pelo atendimento online.',
  onlineResult: 'Estas são as voluntárias e entidades disponíveis para atendimento online:',
  inPersonResult: 'Estas são as voluntárias e entidades parceiras disponíveis em %s:',
}

const REPORT_LINK = {
  label: 'Como funciona o boletim de ocorrência online',
  url: 'https://www.gov.br/pt-br/servicos/registrar-ocorrencia-policial-online',
}

function normalize(value) {
  return value
    .trim()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\s+/g, ' ')
    .toLowerCase()
}

function toVolunteerDto(volunteer) {
  return {
    name: volunteer.name,
    description: volunteer.description,
    email: volunteer.email,
    phone: volunteer.phone,
    city: volunteer.city,
  }
}

export function createLocalChatbot() {
  const sessionId = `local-${Math.random().toString(36).slice(2, 10)}`
  let step = 'ROOT'
  let serviceType = null
  let stateUf = null

  const response = (nextStep, inputType, message, extra = {}) => ({
    sessionId,
    step: nextStep,
    inputType,
    message,
    options: extra.options ?? [],
    volunteers: extra.volunteers ?? [],
    links: extra.links ?? [],
    finished: extra.finished ?? false,
  })

  const reset = () => {
    step = 'ROOT'
    serviceType = null
    stateUf = null
  }

  const onlineResult = () => {
    const found = VOLUNTEERS.filter(
      (volunteer) => volunteer.remote && volunteer.serviceType === serviceType,
    )
    step = 'DONE'

    return response(
      'DONE',
      'NONE',
      found.length
        ? MESSAGES.onlineResult
        : 'No momento não há voluntárias disponíveis para atendimento online. Tente novamente mais tarde.',
      { volunteers: found.map(toVolunteerDto), finished: true },
    )
  }

  const retryMenu = (message) => {
    step = 'CITY_RETRY'
    return response('CITY_RETRY', 'OPTION', message, { options: OPTIONS.retry })
  }

  const pickOption = (optionId, allowed) => {
    const chosen = allowed.flat().find((option) => option.id === optionId)
    if (!chosen) {
      throw new ChatbotError(`Opção inválida para esta etapa: ${optionId}`)
    }
    return chosen
  }

  const readText = (payloadText, blankMessage) => {
    const text = (payloadText ?? '').trim()
    if (!text) {
      throw new ChatbotError(blankMessage)
    }
    if (text.length > 100) {
      throw new ChatbotError('Texto muito longo (máximo 100 caracteres).')
    }
    return text
  }

  return {
    start() {
      reset()
      return response('ROOT', 'OPTION', MESSAGES.root, { options: OPTIONS.root })
    },

    process(payload = {}) {
      if (step === 'DONE') {
        throw new ChatbotError(
          'Este atendimento já foi finalizado. Recomece a conversa para um novo atendimento.',
        )
      }

      if (step === 'ROOT') {
        const chosen = pickOption(payload.optionId, [OPTIONS.root])

        if (chosen.id === 1) {
          step = 'DONE'
          return response('DONE', 'NONE', MESSAGES.report, {
            links: [REPORT_LINK],
            finished: true,
          })
        }

        if (chosen.id === 2) {
          step = 'INFO'
          return response('INFO', 'OPTION', MESSAGES.unsure, { options: OPTIONS.info })
        }

        serviceType = chosen.id === 3 ? 'PSYCHOLOGICAL' : 'LEGAL'
        step = 'MODALITY'
        return response('MODALITY', 'OPTION', MESSAGES.modality, { options: OPTIONS.modality })
      }

      if (step === 'INFO') {
        pickOption(payload.optionId, [OPTIONS.info])
        reset()
        return response('ROOT', 'OPTION', MESSAGES.root, { options: OPTIONS.root })
      }

      if (step === 'MODALITY') {
        const chosen = pickOption(payload.optionId, [OPTIONS.modality])
        if (chosen.id === 6) {
          return onlineResult()
        }
        step = 'STATE'
        return response('STATE', 'TEXT', MESSAGES.state)
      }

      if (step === 'STATE') {
        const input = readText(payload.payloadText, 'Informe a sigla ou o nome do Estado.')
        const wanted = normalize(input)
        const state = STATES.find(
          (item) => normalize(item.uf) === wanted || normalize(item.name) === wanted,
        )

        if (!state) {
          throw new ChatbotError(
            `Estado inválido: "${input}". Informe uma sigla (ex.: SP) ou o nome do Estado.`,
          )
        }

        stateUf = state.uf
        step = 'CITY'
        return response('CITY', 'TEXT', MESSAGES.city)
      }

      if (step === 'CITY') {
        const input = readText(payload.payloadText, 'Informe o nome da cidade.')
        const wanted = normalize(input)
        const city = CITIES.find(
          (item) => item.uf === stateUf && normalize(item.name) === wanted,
        )

        if (!city) {
          return retryMenu(MESSAGES.cityNotFound)
        }

        const found = VOLUNTEERS.filter(
          (volunteer) =>
            !volunteer.remote &&
            volunteer.city === city.name &&
            volunteer.serviceType === serviceType,
        )

        if (found.length === 0) {
          return retryMenu(MESSAGES.noVolunteers)
        }

        step = 'DONE'
        return response(
          'DONE',
          'NONE',
          MESSAGES.inPersonResult.replace('%s', city.name),
          { volunteers: found.map(toVolunteerDto), finished: true },
        )
      }

      if (step === 'CITY_RETRY') {
        const chosen = pickOption(payload.optionId, [OPTIONS.retry])
        if (chosen.id === 9) {
          return onlineResult()
        }
        step = 'CITY'
        return response('CITY', 'TEXT', MESSAGES.city)
      }

      throw new ChatbotError('Não foi possível continuar o atendimento. Recomece a conversa.')
    },
  }
}
