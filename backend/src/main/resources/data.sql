-- Dados de teste do chatbot (voluntárias e contatos são FICTÍCIOS).

INSERT INTO states (id, uf, name) VALUES
(1, 'AC', 'Acre'),
(2, 'AL', 'Alagoas'),
(3, 'AP', 'Amapá'),
(4, 'AM', 'Amazonas'),
(5, 'BA', 'Bahia'),
(6, 'CE', 'Ceará'),
(7, 'DF', 'Distrito Federal'),
(8, 'ES', 'Espírito Santo'),
(9, 'GO', 'Goiás'),
(10, 'MA', 'Maranhão'),
(11, 'MT', 'Mato Grosso'),
(12, 'MS', 'Mato Grosso do Sul'),
(13, 'MG', 'Minas Gerais'),
(14, 'PA', 'Pará'),
(15, 'PB', 'Paraíba'),
(16, 'PR', 'Paraná'),
(17, 'PE', 'Pernambuco'),
(18, 'PI', 'Piauí'),
(19, 'RJ', 'Rio de Janeiro'),
(20, 'RN', 'Rio Grande do Norte'),
(21, 'RS', 'Rio Grande do Sul'),
(22, 'RO', 'Rondônia'),
(23, 'RR', 'Roraima'),
(24, 'SC', 'Santa Catarina'),
(25, 'SP', 'São Paulo'),
(26, 'SE', 'Sergipe'),
(27, 'TO', 'Tocantins');

INSERT INTO cities (id, name, state_id) VALUES
(1, 'São Paulo', 25),
(2, 'Campinas', 25),
(3, 'Santos', 25),
(4, 'Rio de Janeiro', 19),
(5, 'Niterói', 19),
(6, 'Belo Horizonte', 13),
(7, 'Curitiba', 16),
(8, 'Salvador', 5),
(9, 'Porto Alegre', 21),
(10, 'Brasília', 7);

INSERT INTO question (id, code, message, link_label, link_url) VALUES
(1, 'ROOT', 'No que podemos ajudar?', NULL, NULL),
(2, 'REPORT', 'Para denunciar, você pode registrar um boletim de ocorrência online na delegacia eletrônica do seu Estado. Em caso de perigo imediato, ligue para a Polícia: 190. Para orientação e denúncia de violência contra a mulher, ligue também para o 180. Veja o passo a passo no link abaixo.', 'Como funciona o boletim de ocorrência online', 'https://www.gov.br/pt-br/servicos/registrar-ocorrencia-policial-online'),
(3, 'UNSURE', 'O Mulher+ é um site que conecta mulheres a apoio e informação: você pode (1) fazer uma denúncia, com orientação para registrar boletim de ocorrência e telefones de emergência; (2) receber ajuda psicológica ou (3) auxílio jurídico, de forma online ou presencial, com voluntárias e entidades parceiras da sua cidade.', NULL, NULL),
(4, 'MODALITY', 'Como você prefere ser atendida?', NULL, NULL),
(5, 'STATE', 'Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.', NULL, NULL),
(6, 'CITY', 'Qual é o nome da sua cidade?', NULL, NULL),
(7, 'CITY_NOT_FOUND', 'Não encontramos essa cidade. Confira a grafia e tente novamente. Você também pode buscar em cidades vizinhas ou optar pelo atendimento online.', NULL, NULL),
(8, 'NO_VOLUNTEERS', 'Ainda não temos voluntárias cadastradas nessa cidade. Você pode tentar uma cidade vizinha ou optar pelo atendimento online.', NULL, NULL),
(9, 'ONLINE_RESULT', 'Estas são as voluntárias e entidades disponíveis para atendimento online:', NULL, NULL),
(10, 'IN_PERSON_RESULT', 'Estas são as voluntárias e entidades parceiras disponíveis em %s:', NULL, NULL);

INSERT INTO chat_option (id, question_id, label, sort_order, action) VALUES
(1, 1, 'Preciso fazer uma denúncia', 1, 'REPORT'),
(2, 1, 'Não sei', 2, 'UNSURE'),
(3, 1, 'Preciso de ajuda psicológica', 3, 'PSYCHOLOGICAL'),
(4, 1, 'Preciso de auxílio jurídico', 4, 'LEGAL'),
(5, 3, 'Voltar ao menu principal', 1, 'BACK_TO_MENU'),
(6, 4, 'Online', 1, 'ONLINE'),
(7, 4, 'Presencial', 2, 'IN_PERSON'),
(8, 7, 'Procurar novamente', 1, 'SEARCH_AGAIN'),
(9, 7, 'Procurar por opções na modalidade à distância', 2, 'SWITCH_TO_ONLINE'),
(10, 8, 'Procurar novamente', 1, 'SEARCH_AGAIN'),
(11, 8, 'Procurar por opções na modalidade à distância', 2, 'SWITCH_TO_ONLINE');

INSERT INTO volunteer (id, name, service_type, remote, email, phone, description, city_id) VALUES
(1, 'Dra. Ana Souza (exemplo)', 'PSYCHOLOGICAL', TRUE, 'ana.souza@exemplo.org', '(11) 90000-0001', 'Psicóloga voluntária, atendimento por vídeo.', NULL),
(2, 'Instituto Acolher (exemplo)', 'LEGAL', TRUE, 'contato@acolher.exemplo.org', '(11) 90000-0002', 'Orientação jurídica gratuita por vídeo e telefone.', NULL),
(3, 'Clínica Mulher Viva (exemplo)', 'PSYCHOLOGICAL', FALSE, 'contato@mulherviva.exemplo.org', '(11) 90000-0003', 'Atendimento psicológico presencial.', 1),
(4, 'Rede de Advogadas Solidárias (exemplo)', 'LEGAL', FALSE, 'rede@advogadas.exemplo.org', '(11) 90000-0004', 'Assistência jurídica presencial.', 1),
(5, 'Dra. Beatriz Lima (exemplo)', 'PSYCHOLOGICAL', FALSE, 'beatriz.lima@exemplo.org', '(21) 90000-0005', 'Psicóloga voluntária.', 4),
(6, 'Coletivo Justiça Para Elas (exemplo)', 'LEGAL', FALSE, 'coletivo@justica.exemplo.org', '(19) 90000-0006', 'Atendimento jurídico presencial.', 2);
