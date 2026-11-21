const DOL_BASE_URL = 'https://www.delegaciaonline.rs.gov.br/dol/#!/delegaciadamulher'

export const DOL_URL = `${DOL_BASE_URL}/main`
export const DOL_DELEGACIAS_URL = `${DOL_BASE_URL}/delegacias/deamproximas`

export const STEPS = [
  {
    id: 'preparar',
    title: 'Antes de começar',
    summary:
      'Confira se você tem o necessário. Marque cada item para ter certeza de que está tudo pronto.',
    type: 'checklist',
    items: [
      'Um celular, tablet ou computador com internet',
      'Um endereço de e-mail válido',
      'Uma conta gov.br (dá para criar na hora)',
      'Seu documento de identidade (RG) por perto, para conferir os dados',
      'O fato aconteceu no Rio Grande do Sul',
    ],
    doneMessage: 'Tudo pronto! Você já pode seguir para o próximo passo.',
    tip: 'O serviço funciona 24 horas por dia. Se puder, use um aparelho e uma internet em que você se sinta segura.',
  },
  {
    id: 'acessar',
    title: 'Acesse a Delegacia Online da Mulher',
    summary:
      'É o site oficial da Polícia Civil do RS para registrar ocorrências de violência doméstica sem precisar ir até uma delegacia.',
    type: 'info',
    points: [
      'Abra o site da Delegacia de Polícia Online da Mulher RS pelo botão abaixo.',
      'Na página inicial, procure o quadro "Registre sua Ocorrência Policial".',
      'O site funciona no celular, no tablet e no computador.',
    ],
    links: [{ label: 'Abrir a Delegacia Online da Mulher', url: DOL_URL }],
  },
  {
    id: 'tipo',
    title: 'Escolha o tipo de ocorrência',
    summary:
      'O site mostra duas opções. Toque na que descreve a sua situação para entender quando usar cada uma.',
    type: 'choice',
    options: [
      {
        id: 'violencia',
        icon: 'violencia',
        label: 'Violência Doméstica contra a Mulher e Medida Protetiva de Urgência',
        description:
          'Use quando você sofreu violência física, psicológica, sexual, moral ou patrimonial dentro de casa, na família ou em uma relação íntima de afeto, atual ou passada. Por aqui você também pode pedir uma Medida Protetiva de Urgência.',
      },
      {
        id: 'descumprimento',
        icon: 'descumprimento',
        label: 'Descumprimento de Medida Protetiva',
        description:
          'Use quando você já tem uma Medida Protetiva e o agressor não está respeitando, por exemplo se aproximando, entrando em contato ou indo até a sua casa.',
      },
    ],
  },
  {
    id: 'avisos',
    title: 'Leia os avisos e clique em "Entendi"',
    summary:
      'Antes do formulário, o site mostra alguns avisos, um de cada vez. Experimente na simulação abaixo:',
    type: 'acknowledge',
    notices: [
      {
        title: 'Registro falso é crime',
        text: 'A comunicação falsa de crime ou contravenção está sujeita às penas dos arts. 138, 339 e 340 do Código Penal.',
      },
      {
        title: 'Fora do Rio Grande do Sul',
        text: 'Fatos que aconteceram fora do RS não podem ser registrados na Delegacia Online. Nesses casos, o registro é feito pessoalmente em qualquer Delegacia de Polícia.',
      },
      {
        title: 'Solicitação de Medida Protetiva de Urgência',
        text: 'Pedir a medida online é uma forma de romper o silêncio, mas você sempre pode ir pessoalmente a uma Delegacia de Polícia por qualquer motivo ou dúvida.',
      },
      {
        title: 'Importante',
        text: 'Se alguma das orientações não for seguida, a solicitação de registro será cancelada.',
        button: 'Entendi e quero registrar',
      },
    ],
    doneMessage: 'Pronto! Depois dos avisos, o site mostra as perguntas iniciais.',
  },
  {
    id: 'perguntas',
    title: 'Responda às perguntas iniciais',
    summary:
      'O site faz quatro perguntas de "Sim" ou "Não". Toque em uma resposta para entender o que ela significa.',
    type: 'questions',
    questions: [
      {
        id: 'grave',
        text: 'O fato está relacionado a feminicídio, estupro ou sequestro?',
        yes: 'Casos graves como esses não são registrados online: procure uma Delegacia de Polícia pessoalmente. Se você estiver em perigo agora, ligue 190.',
        no: 'Certo, você pode seguir com o registro online.',
        alertOn: 'yes',
      },
      {
        id: 'vitima',
        text: 'Você foi vítima do fato?',
        yes: 'Você fará o registro como vítima.',
        no: 'Você estará relatando algo que aconteceu com outra pessoa, como comunicante.',
      },
      {
        id: 'medida',
        text: 'Você quer solicitar Medidas Protetivas de Urgência?',
        yes: 'O pedido segue junto com a ocorrência. As medidas podem incluir, por exemplo, o afastamento do agressor e a proibição de contato com você.',
        no: 'O registro segue sem o pedido. Se precisar, você pode solicitar a medida depois.',
      },
      {
        id: 'abrigo',
        text: 'Você precisa ser encaminhada temporariamente para um abrigo?',
        yes: 'Você informa que precisa de um lugar seguro para ficar, e a Polícia Civil considera esse encaminhamento.',
        no: 'Tudo bem. Se a situação mudar, peça ajuda pelo 180 ou em uma Delegacia.',
      },
    ],
    tip: 'Depois de responder todas, clique em "Próximo" no site.',
  },
  {
    id: 'login',
    title: 'Entre com sua conta gov.br',
    summary:
      'Para registrar a ocorrência, o site pede o login gov.br. É ele que confirma sua identidade com segurança.',
    type: 'info',
    points: [
      'Clique em "Entre ou Cadastre-se".',
      'Informe seu CPF e a senha da sua conta gov.br.',
      'Ainda não tem conta? Você pode criar uma gratuitamente pelo próprio botão ou pelo aplicativo gov.br.',
    ],
    links: [{ label: 'Acessar ou criar conta gov.br', url: 'https://sso.acesso.gov.br/' }],
  },
  {
    id: 'relato',
    title: 'Preencha seus dados e conte o que aconteceu',
    summary: 'Esta é a parte principal do registro. Vá com calma e confira tudo antes de enviar.',
    type: 'info',
    points: [
      'Confira se os seus dados estão iguais aos do RG. Dados diferentes podem fazer a ocorrência ser indeferida.',
      'Informe todos os detalhes do relacionamento e de quem é o agressor: nome, endereço e outras informações que você souber.',
      'Descreva o que aconteceu, quando e onde. Relate apenas fatos que podem ser registrados online.',
      'Crianças e adolescentes podem ser incluídos no registro somente como vítimas.',
    ],
    tip: 'Se a internet cair, não se preocupe: com o número de protocolo dá para retomar o registro.',
  },
  {
    id: 'protocolo',
    title: 'Guarde o número do protocolo',
    summary: 'Ao enviar o registro, você recebe um número de protocolo. Ele é a sua chave de acesso à ocorrência.',
    type: 'info',
    points: [
      'Anote o número e guarde em um lugar seguro.',
      'Com ele, você pode consultar, alterar ou complementar a ocorrência.',
      'Perdeu o número? Use a opção "Perdeu seu número de protocolo?" na página inicial do site.',
    ],
    links: [
      { label: 'Recuperar número de protocolo', url: `${DOL_BASE_URL}/localizacaoprotocolo` },
    ],
  },
  {
    id: 'acompanhar',
    title: 'Acompanhe sua ocorrência',
    summary: 'Depois do envio, a Polícia Civil analisa o registro. Você pode acompanhar tudo pelo site.',
    type: 'info',
    points: [
      'Em "Consulte seu Protocolo", digite o número e clique em "OK" para ver o andamento.',
      'Veja em qual Delegacia de Polícia a sua ocorrência está.',
      'Quando a ocorrência for aprovada (deferida), você pode imprimi-la e confirmar a autenticidade do documento pelo próprio site.',
    ],
    links: [
      { label: 'Consultar protocolo', url: `${DOL_BASE_URL}/consultaprotocolo/` },
      {
        label: 'Em qual Delegacia está minha ocorrência?',
        url: `${DOL_BASE_URL}/localizacaoocorrencia`,
      },
    ],
  },
]
