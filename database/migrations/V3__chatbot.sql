-- =========================================================================
-- Mulher+ — V3: conteúdo e sessões do chatbot
--
-- Antes, as perguntas do chatbot viviam num banco H2 em memória, apagado a
-- cada reinício. Agora ficam no mesmo banco das voluntárias.
-- Os ids das opções são estáveis: o front-end e os testes usam esses valores.
-- =========================================================================

CREATE TABLE tb_chat_pergunta (
    id_pergunta INT NOT NULL,
    cd_pergunta VARCHAR(50) NOT NULL,
    ds_mensagem VARCHAR(2000) NOT NULL,
    ds_link_rotulo VARCHAR(200),
    ds_link_url VARCHAR(500),
    CONSTRAINT pk_tb_chat_pergunta PRIMARY KEY (id_pergunta),
    CONSTRAINT unq_cd_pergunta UNIQUE (cd_pergunta)
);

CREATE TABLE tb_chat_opcao (
    id_opcao INT NOT NULL,
    id_pergunta INT NOT NULL,
    ds_rotulo VARCHAR(200) NOT NULL,
    nr_ordem INT NOT NULL,
    cd_acao VARCHAR(30) NOT NULL,
    CONSTRAINT pk_tb_chat_opcao PRIMARY KEY (id_opcao),
    CONSTRAINT fk_opcao_pergunta FOREIGN KEY (id_pergunta) REFERENCES tb_chat_pergunta (id_pergunta) ON DELETE CASCADE
);

-- Contexto mínimo de cada conversa (etapa, área e estado escolhidos).
-- Nenhuma mensagem digitada pela usuária é guardada. Sessões antigas são
-- apagadas automaticamente pela API (mulhermais.chatbot.sessao-expira-em).
CREATE TABLE tb_chat_sessao (
    id_sessao VARCHAR(36) NOT NULL,
    cd_etapa VARCHAR(20) NOT NULL,
    cd_area VARCHAR(20),
    id_estado INT,
    nr_contatos_enviados INT DEFAULT 0 NOT NULL,
    dt_criacao TIMESTAMP NOT NULL,
    dt_atualizacao TIMESTAMP NOT NULL,
    CONSTRAINT pk_tb_chat_sessao PRIMARY KEY (id_sessao)
);

CREATE INDEX idx_chat_sessao_atualizacao ON tb_chat_sessao (dt_atualizacao);

INSERT INTO tb_chat_pergunta (id_pergunta, cd_pergunta, ds_mensagem, ds_link_rotulo, ds_link_url) VALUES
(1, 'ROOT', 'No que podemos ajudar?', NULL, NULL),
(2, 'REPORT', 'Para denunciar, você pode registrar um boletim de ocorrência online na delegacia eletrônica do seu Estado. Em caso de perigo imediato, ligue para a Polícia: 190. Para orientação e denúncia de violência contra a mulher, ligue também para o 180. Veja o passo a passo no link abaixo.', 'Como funciona o boletim de ocorrência online', 'https://www.gov.br/pt-br/servicos/registrar-ocorrencia-policial-online'),
(3, 'UNSURE', 'O Mulher+ é um site que conecta mulheres a apoio e informação: você pode (1) fazer uma denúncia, com orientação para registrar boletim de ocorrência e telefones de emergência; (2) receber ajuda psicológica, (3) auxílio jurídico ou (4) atendimento médico, de forma online ou presencial, com voluntárias da sua cidade que tiveram o registro profissional conferido pela nossa equipe.', NULL, NULL),
(4, 'MODALITY', 'Como você prefere ser atendida?', NULL, NULL),
(5, 'STATE', 'Em qual Estado você está? Informe a sigla (ex.: SP) ou o nome.', NULL, NULL),
(6, 'CITY', 'Qual é o nome da sua cidade?', NULL, NULL),
(7, 'CITY_NOT_FOUND', 'Não encontramos essa cidade. Confira a grafia e tente novamente. Você também pode buscar em cidades vizinhas ou optar pelo atendimento online.', NULL, NULL),
(8, 'NO_VOLUNTEERS', 'Ainda não temos voluntárias cadastradas nessa cidade. Você pode tentar uma cidade vizinha ou optar pelo atendimento online.', NULL, NULL),
(9, 'ONLINE_RESULT', 'Estas são as voluntárias disponíveis para atendimento online:', NULL, NULL),
(10, 'IN_PERSON_RESULT', 'Estas são as voluntárias disponíveis em %s:', NULL, NULL);

INSERT INTO tb_chat_opcao (id_opcao, id_pergunta, ds_rotulo, nr_ordem, cd_acao) VALUES
(1, 1, 'Preciso fazer uma denúncia', 1, 'REPORT'),
(2, 1, 'Não sei', 2, 'UNSURE'),
(3, 1, 'Preciso de ajuda psicológica', 3, 'PSYCHOLOGICAL'),
(4, 1, 'Preciso de auxílio jurídico', 4, 'LEGAL'),
(12, 1, 'Preciso de atendimento médico', 5, 'MEDICAL'),
(5, 3, 'Voltar ao menu principal', 1, 'BACK_TO_MENU'),
(6, 4, 'Online', 1, 'ONLINE'),
(7, 4, 'Presencial', 2, 'IN_PERSON'),
(8, 7, 'Procurar novamente', 1, 'SEARCH_AGAIN'),
(9, 7, 'Procurar por opções na modalidade à distância', 2, 'SWITCH_TO_ONLINE'),
(10, 8, 'Procurar novamente', 1, 'SEARCH_AGAIN'),
(11, 8, 'Procurar por opções na modalidade à distância', 2, 'SWITCH_TO_ONLINE');
