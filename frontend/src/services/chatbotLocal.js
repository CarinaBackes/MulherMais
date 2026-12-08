import ApiError from './apiError'
import { ESTADOS, normalizarTexto } from '../data/estados'

/**
 * Motor local do chatbot (modo demonstração).
 *
 * Replica o fluxo da API Spring Boot e os dados de exemplo de
 * `database/seeds/R__dados_exemplo.sql`. Só é usado quando o back-end não
 * está rodando; nada aqui é enviado a lugar nenhum.
 */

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

// Só voluntárias aprovadas e com registro validado aparecem (como na API).
const VOLUNTEERS = [
  {
    id: 1,
    name: 'Dra. Ana Souza (exemplo)',
    area: 'PSICOLOGICA',
    online: true,
    cities: [],
    email: 'ana.souza@voluntarias.example',
    phone: '(11) 90000-0001',
    description: 'Psicóloga voluntária, atendimento por vídeo.',
  },
  {
    id: 2,
    name: 'Dra. Helena Costa (exemplo)',
    area: 'JURIDICA',
    online: true,
    cities: [],
    email: 'helena.costa@voluntarias.example',
    phone: '(11) 90000-0002',
    description: 'Advogada, orientação jurídica gratuita por vídeo e telefone.',
  },
  {
    id: 3,
    name: 'Dra. Marina Alves (exemplo)',
    area: 'PSICOLOGICA',
    online: false,
    cities: ['São Paulo'],
    email: 'marina.alves@voluntarias.example',
    phone: '(11) 90000-0003',
    description: 'Atendimento psicológico presencial.',
  },
  {
    id: 4,
    name: 'Dra. Paula Ribeiro (exemplo)',
    area: 'JURIDICA',
    online: false,
    cities: ['São Paulo'],
    email: 'paula.ribeiro@voluntarias.example',
    phone: '(11) 90000-0004',
    description: 'Assistência jurídica presencial.',
  },
  {
    id: 5,
    name: 'Dra. Beatriz Lima (exemplo)',
    area: 'PSICOLOGICA',
    online: false,
    cities: ['Rio de Janeiro'],
    email: 'beatriz.lima@voluntarias.example',
    phone: '(21) 90000-0005',
    description: 'Psicóloga voluntária.',
  },
  {
    id: 6,
    name: 'Dra. Renata Dias (exemplo)',
    area: 'JURIDICA',
    online: false,
    cities: ['Campinas'],
    email: 'renata.dias@voluntarias.example',
    phone: '(19) 90000-0006',
    description: 'Atendimento jurídico presencial.',
  },
  {
    id: 7,
    name: 'Dra. Carla Mendes (exemplo)',
    area: 'MEDICA',
    online: true,
    cities: ['Porto Alegre'],
    email: 'carla.mendes@voluntarias.example',
    phone: '(51) 90000-0007',
    description: 'Médica de família, orientação online e atendimento presencial.',
  },
]

const AREA_BY_OPTION = { 3: 'PSICOLOGICA', 4: 'JURIDICA', 12: 'MEDICA' }

const AREA_LABEL = {
  PSICOLOGICA: 'ajuda psicológica',
  JURIDICA: 'auxílio jurídico',
  MEDICA: 'atendimento médico',
}

const OPTIONS = {
  root: [
    { id: 1, label: 'Preciso fazer uma denúncia' },
    { id: 2, label: 'Não sei' },
    { id: 3, label: 'Preciso de ajuda psicológica' },
    { id: 4, label: 'Preciso de auxílio jurídico' },
    { id: 12, label: 'Preciso de atendimento médico' },
  ],
  info: [{ id: 5, label: 'Voltar ao menu principal' }],
  modality: [
    { id: 6, label: 'Online' },
    { id: 7, label: 'Presencial' },
  ],
  cityNotFound: [
    { id: 8, label: 'Procurar novamente' },
    { id: 9, label: 'Procurar por opções na modalidade à distância' },
  ],
  noVolunteers: [
    { id: 10, label: 'Procurar novamente' },
    { id: 11, label: 'Procurar por opções na modalidade à distância' },
  ],
}

const MESSAGES = {
  root: 'No que podemos ajudar?',
  report:
    'Para denunciar, você pode registrar um boletim de ocorrência online na delegacia eletrônica do seu Estado. Em caso de perigo imediato, ligue para a Polícia: 190. Para orientação e denúncia de violência contra a mulher, ligue também para o 180. Veja o passo a passo no link abaixo.',
  unsure:
    'O Mulher+ é um site que conecta mulheres a apoio e informação: você pode (1) fazer uma denúncia, com orientação para registrar boletim de ocorrência e telefones de emergência; (2) receber ajuda psicológica, (3) auxílio jurídico ou (4) atendimento médico, de forma online ou presencial, com voluntárias da sua cidade que tiveram o registro profissional conferido pela nossa equipe.',
  modality: 'Como você prefere ser atendida?',
  state: 'Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.',
  city: 'Qual é o nome da sua cidade?',
  cityNotFound:
    'Não encontramos essa cidade. Confira a grafia e tente novamente. Você também pode buscar em cidades vizinhas ou optar pelo atendimento online.',
  noVolunteers:
    'Ainda não temos voluntárias cadastradas nessa cidade. Você pode tentar uma cidade vizinha ou optar pelo atendimento online.',
  onlineResult: 'Estas são as voluntárias disponíveis para atendimento online:',
  inPersonResult: 'Estas são as voluntárias disponíveis em %s:',
}

const REPORT_LINK = {
  label: 'Como funciona o boletim de ocorrência online',
  url: 'https://www.gov.br/pt-br/servicos/registrar-ocorrencia-policial-online',
}

const CONTACTS_PER_CHAT = 3

function toVolunteerDto(volunteer, city = null) {
  return {
    id: volunteer.id,
    name: volunteer.name,
    description: volunteer.description,
    email: volunteer.email,
    phone: volunteer.phone,
    city,
  }
}

export function createLocalChatbot() {
  const sessionId = `local-${Math.random().toString(36).slice(2, 10)}`
  let step = 'ROOT'
  let area = null
  let stateUf = null
  let contactsSent = 0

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
    area = null
    stateUf = null
  }

  const onlineResult = () => {
    const found = VOLUNTEERS.filter((volunteer) => volunteer.online && volunteer.area === area)
    step = 'DONE'

    return response(
      'DONE',
      'NONE',
      found.length
        ? MESSAGES.onlineResult
        : 'No momento não há voluntárias disponíveis para atendimento online. Tente novamente mais tarde.',
      { volunteers: found.map((volunteer) => toVolunteerDto(volunteer)), finished: true },
    )
  }

  const retryMenu = (message, options) => {
    step = 'CITY_RETRY'
    return response('CITY_RETRY', 'OPTION', message, { options })
  }

  const pickOption = (optionId, allowed) => {
    const chosen = allowed.find((option) => option.id === optionId)
    if (!chosen) {
      throw new ApiError(`Opção inválida para esta etapa: ${optionId}`, 400)
    }
    return chosen
  }

  const readText = (payloadText, blankMessage) => {
    const text = (payloadText ?? '').trim()
    if (!text) {
      throw new ApiError(blankMessage, 400)
    }
    if (text.length > 100) {
      throw new ApiError('Texto muito longo (máximo 100 caracteres).', 400)
    }
    return text
  }

  const contactableVolunteer = (voluntariaId) => {
    if (step !== 'DONE' || !area) {
      throw new ApiError('Termine a conversa e escolha uma voluntária antes de pedir o contato.', 400)
    }
    const volunteer = VOLUNTEERS.find((item) => item.id === voluntariaId && item.area === area)
    if (!volunteer) {
      throw new ApiError('Voluntária não encontrada.', 404)
    }
    return volunteer
  }

  return {
    start() {
      reset()
      return response('ROOT', 'OPTION', MESSAGES.root, { options: OPTIONS.root })
    },

    process(payload = {}) {
      if (step === 'DONE') {
        throw new ApiError(
          'Este atendimento já foi finalizado. Recomece a conversa para um novo atendimento.',
          400,
        )
      }

      if (step === 'ROOT') {
        const chosen = pickOption(payload.optionId, OPTIONS.root)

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

        area = AREA_BY_OPTION[chosen.id]
        step = 'MODALITY'
        return response('MODALITY', 'OPTION', MESSAGES.modality, { options: OPTIONS.modality })
      }

      if (step === 'INFO') {
        pickOption(payload.optionId, OPTIONS.info)
        reset()
        return response('ROOT', 'OPTION', MESSAGES.root, { options: OPTIONS.root })
      }

      if (step === 'MODALITY') {
        const chosen = pickOption(payload.optionId, OPTIONS.modality)
        if (chosen.id === 6) {
          return onlineResult()
        }
        step = 'STATE'
        return response('STATE', 'TEXT', MESSAGES.state)
      }

      if (step === 'STATE') {
        const input = readText(payload.payloadText, 'Informe a sigla ou o nome do Estado.')
        const wanted = normalizarTexto(input)
        const state = ESTADOS.find(
          (item) => normalizarTexto(item.uf) === wanted || normalizarTexto(item.nome) === wanted,
        )

        if (!state) {
          throw new ApiError(
            `Estado inválido: "${input}". Informe uma sigla (ex.: SP) ou o nome do Estado.`,
            400,
          )
        }

        stateUf = state.uf
        step = 'CITY'
        return response('CITY', 'TEXT', MESSAGES.city)
      }

      if (step === 'CITY') {
        const input = readText(payload.payloadText, 'Informe o nome da cidade.')
        const wanted = normalizarTexto(input)
        const city = CITIES.find(
          (item) => item.uf === stateUf && normalizarTexto(item.name) === wanted,
        )

        if (!city) {
          return retryMenu(MESSAGES.cityNotFound, OPTIONS.cityNotFound)
        }

        const found = VOLUNTEERS.filter(
          (volunteer) => volunteer.area === area && volunteer.cities.includes(city.name),
        )

        if (found.length === 0) {
          return retryMenu(MESSAGES.noVolunteers, OPTIONS.noVolunteers)
        }

        step = 'DONE'
        return response('DONE', 'NONE', MESSAGES.inPersonResult.replace('%s', city.name), {
          volunteers: found.map((volunteer) => toVolunteerDto(volunteer, city.name)),
          finished: true,
        })
      }

      if (step === 'CITY_RETRY') {
        const chosen = pickOption(payload.optionId, [
          ...OPTIONS.cityNotFound,
          ...OPTIONS.noVolunteers,
        ])
        if (chosen.id === 9 || chosen.id === 11) {
          return onlineResult()
        }
        step = 'CITY'
        return response('CITY', 'TEXT', MESSAGES.city)
      }

      throw new ApiError('Não foi possível continuar o atendimento. Recomece a conversa.', 400)
    },

    /** Simula o rascunho do e-mail (sem IA e sem enviar nada). */
    contactDraft({ voluntariaId, contato, resumo, autorizaEnvio }) {
      const volunteer = contactableVolunteer(voluntariaId)
      const contact = (contato ?? '').trim()
      const summary = (resumo ?? '').trim()

      if (!contact) throw new ApiError('Informe um contato seguro (e-mail ou telefone).', 400)
      if (!autorizaEnvio) {
        throw new ApiError('É preciso autorizar o envio dos seus dados à voluntária.', 400)
      }
      if (contactsSent >= CONTACTS_PER_CHAT) {
        throw new ApiError('Você já pediu contato a voluntárias nesta conversa.', 429)
      }

      const label = AREA_LABEL[area]
      const body = [
        `Olá, ${volunteer.name}!`,
        `Uma usuária do chatbot do Mulher+ pediu que você entre em contato com ela para ${label}.`,
        `Contato seguro informado por ela: ${contact}`,
        summary ? `Nas palavras dela, o que ela precisa: "${summary}"` : null,
        'Por segurança, use somente esse contato e seja discreta: ela pode estar em situação de risco.',
        'Obrigada pelo seu trabalho voluntário!\nEquipe Mulher+',
      ]
        .filter(Boolean)
        .join('\n\n')

      return {
        voluntariaId: volunteer.id,
        nomeVoluntaria: volunteer.name,
        emailVoluntaria: volunteer.email,
        contato: contact,
        assunto: `Mulher+: pedido de contato (${label})`,
        corpo: `${body}\n\n—\nMensagem preparada pelo Mulher+ e enviada pela própria usuária, do e-mail dela. O Mulher+ não guarda o conteúdo desta mensagem.`,
        redigidoPorIa: false,
        token: 'demo',
      }
    },

    /** Confirma o pedido: o site abre o e-mail da própria usuária, como no serviço no ar. */
    contactSend(draft) {
      const volunteer = contactableVolunteer(draft.voluntariaId)
      contactsSent += 1
      return {
        status: 'ABERTO_NO_EMAIL',
        mensagem: `Assim que você enviar pelo seu e-mail, ${volunteer.name} recebe a mensagem e vai falar com você pelo contato que você informou.`,
        para: volunteer.email,
        assunto: draft.assunto,
        corpo: draft.corpo,
      }
    },
  }
}
