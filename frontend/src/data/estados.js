/** As 27 unidades da federação (mesma lista da tabela tb_estado). */
export const ESTADOS = [
  { uf: 'AC', nome: 'Acre' },
  { uf: 'AL', nome: 'Alagoas' },
  { uf: 'AP', nome: 'Amapá' },
  { uf: 'AM', nome: 'Amazonas' },
  { uf: 'BA', nome: 'Bahia' },
  { uf: 'CE', nome: 'Ceará' },
  { uf: 'DF', nome: 'Distrito Federal' },
  { uf: 'ES', nome: 'Espírito Santo' },
  { uf: 'GO', nome: 'Goiás' },
  { uf: 'MA', nome: 'Maranhão' },
  { uf: 'MT', nome: 'Mato Grosso' },
  { uf: 'MS', nome: 'Mato Grosso do Sul' },
  { uf: 'MG', nome: 'Minas Gerais' },
  { uf: 'PA', nome: 'Pará' },
  { uf: 'PB', nome: 'Paraíba' },
  { uf: 'PR', nome: 'Paraná' },
  { uf: 'PE', nome: 'Pernambuco' },
  { uf: 'PI', nome: 'Piauí' },
  { uf: 'RJ', nome: 'Rio de Janeiro' },
  { uf: 'RN', nome: 'Rio Grande do Norte' },
  { uf: 'RS', nome: 'Rio Grande do Sul' },
  { uf: 'RO', nome: 'Rondônia' },
  { uf: 'RR', nome: 'Roraima' },
  { uf: 'SC', nome: 'Santa Catarina' },
  { uf: 'SP', nome: 'São Paulo' },
  { uf: 'SE', nome: 'Sergipe' },
  { uf: 'TO', nome: 'Tocantins' },
]

/** Áreas de atuação e o conselho profissional de cada uma (igual ao back-end). */
export const AREAS = [
  {
    valor: 'PSICOLOGICA',
    rotulo: 'Ajuda psicológica',
    profissao: 'Psicóloga',
    conselho: 'CRP',
    conselhoNome: 'Conselho Regional de Psicologia',
    exemploRegistro: '07/12345',
    dicaRegistro: 'Formato do CRP: região/número, ex.: 07/12345.',
    consultaOficial: 'https://cadastro.cfp.org.br/',
  },
  {
    valor: 'JURIDICA',
    rotulo: 'Auxílio jurídico',
    profissao: 'Advogada',
    conselho: 'OAB',
    conselhoNome: 'Ordem dos Advogados do Brasil',
    exemploRegistro: '123456',
    dicaRegistro: 'Número de inscrição na OAB da sua seccional (só números).',
    consultaOficial: 'https://cna.oab.org.br/',
  },
  {
    valor: 'MEDICA',
    rotulo: 'Atendimento médico',
    profissao: 'Médica',
    conselho: 'CRM',
    conselhoNome: 'Conselho Regional de Medicina',
    exemploRegistro: '123456',
    dicaRegistro: 'Número do CRM do seu estado (só números).',
    consultaOficial: 'https://portal.cfm.org.br/busca-medicos/',
  },
]

export function normalizarTexto(valor) {
  return (valor ?? '')
    .trim()
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .replace(/\s+/g, ' ')
    .toLowerCase()
}
