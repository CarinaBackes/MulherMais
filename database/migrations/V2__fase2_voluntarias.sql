-- =========================================================================
-- Mulher+ — V2: fase 2 (cadastro, validação e aprovação de voluntárias)
--
-- Acrescenta ao modelo da fase 1:
--   * nome do estado (o chatbot aceita "RS" ou "Rio Grande do Sul");
--   * código estável e o auxílio médico em tb_auxilio;
--   * contato, aceite do termo e aprovação da equipe em tb_voluntarios;
--   * tb_registros_profissionais: CRP, OAB ou CRM de cada voluntária, com o
--     resultado da conferência na consulta pública oficial;
--   * tb_solicitacao_contato: registro dos e-mails enviados às voluntárias
--     pelo chatbot (sem o texto da mensagem nem o contato da usuária).
-- =========================================================================

-- tb_estado: nome por extenso ---------------------------------------------
ALTER TABLE tb_estado ADD COLUMN nm_estado VARCHAR(100);

UPDATE tb_estado SET nm_estado = CASE uf_estado
    WHEN 'AC' THEN 'Acre'                WHEN 'AL' THEN 'Alagoas'
    WHEN 'AP' THEN 'Amapá'               WHEN 'AM' THEN 'Amazonas'
    WHEN 'BA' THEN 'Bahia'               WHEN 'CE' THEN 'Ceará'
    WHEN 'DF' THEN 'Distrito Federal'    WHEN 'ES' THEN 'Espírito Santo'
    WHEN 'GO' THEN 'Goiás'               WHEN 'MA' THEN 'Maranhão'
    WHEN 'MT' THEN 'Mato Grosso'         WHEN 'MS' THEN 'Mato Grosso do Sul'
    WHEN 'MG' THEN 'Minas Gerais'        WHEN 'PA' THEN 'Pará'
    WHEN 'PB' THEN 'Paraíba'             WHEN 'PR' THEN 'Paraná'
    WHEN 'PE' THEN 'Pernambuco'          WHEN 'PI' THEN 'Piauí'
    WHEN 'RJ' THEN 'Rio de Janeiro'      WHEN 'RN' THEN 'Rio Grande do Norte'
    WHEN 'RS' THEN 'Rio Grande do Sul'   WHEN 'RO' THEN 'Rondônia'
    WHEN 'RR' THEN 'Roraima'             WHEN 'SC' THEN 'Santa Catarina'
    WHEN 'SP' THEN 'São Paulo'           WHEN 'SE' THEN 'Sergipe'
    WHEN 'TO' THEN 'Tocantins'
END;

ALTER TABLE tb_estado ALTER COLUMN nm_estado SET NOT NULL;

-- tb_auxilio: código estável (usado pela API) + auxílio médico ------------
ALTER TABLE tb_auxilio ADD COLUMN cd_auxilio VARCHAR(20);

UPDATE tb_auxilio SET cd_auxilio = 'PSICOLOGICA' WHERE nm_auxilio = 'Ajuda Psicológica';
UPDATE tb_auxilio SET cd_auxilio = 'JURIDICA' WHERE nm_auxilio = 'Auxílio Jurídico';

INSERT INTO tb_auxilio (nm_auxilio, ds_auxilio, cd_auxilio) VALUES
('Atendimento Médico', 'Orientação e atendimento médico prestado por profissionais voluntárias', 'MEDICA');

ALTER TABLE tb_auxilio ALTER COLUMN cd_auxilio SET NOT NULL;
ALTER TABLE tb_auxilio ADD CONSTRAINT unq_cd_auxilio UNIQUE (cd_auxilio);
ALTER TABLE tb_auxilio ADD CONSTRAINT ck_cd_auxilio CHECK (cd_auxilio IN ('PSICOLOGICA', 'JURIDICA', 'MEDICA'));

-- tb_voluntarios: contato, termo e aprovação ------------------------------
ALTER TABLE tb_voluntarios ALTER COLUMN ds_voluntario DROP NOT NULL;
ALTER TABLE tb_voluntarios ADD COLUMN telefone VARCHAR(30);
ALTER TABLE tb_voluntarios ADD COLUMN fl_aceite_termo BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE tb_voluntarios ADD COLUMN dt_aceite_termo TIMESTAMP;
ALTER TABLE tb_voluntarios ADD COLUMN dt_cadastro TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL;
-- AGUARDANDO: cadastro recebido; APROVADO/REPROVADO: decisão da equipe.
ALTER TABLE tb_voluntarios ADD COLUMN st_aprovacao VARCHAR(20) DEFAULT 'AGUARDANDO' NOT NULL;
ALTER TABLE tb_voluntarios ADD COLUMN dt_aprovacao TIMESTAMP;
ALTER TABLE tb_voluntarios ADD COLUMN ds_observacao_equipe VARCHAR(500);
ALTER TABLE tb_voluntarios ADD CONSTRAINT ck_st_aprovacao
    CHECK (st_aprovacao IN ('AGUARDANDO', 'APROVADO', 'REPROVADO'));

-- tb_registros_profissionais: CRP, OAB ou CRM da voluntária ----------------
-- A tabela já existe desde a V1 (criada pela equipe). Aqui ela ganha nomes de
-- coluna padronizados, chave primária e o resultado da conferência na consulta
-- pública oficial. Se o banco já tiver registros, o conselho precisa estar
-- escrito como CRP, OAB ou CRM (maiúsculas e espaços são ajustados abaixo).
ALTER TABLE tb_registros_profissionais RENAME COLUMN id_registro_profissional TO id_registro;
ALTER TABLE tb_registros_profissionais RENAME COLUMN nm__registro_profissional TO sg_conselho;
ALTER TABLE tb_registros_profissionais RENAME COLUMN num__registro_profissional TO nr_registro;

UPDATE tb_registros_profissionais SET sg_conselho = UPPER(TRIM(sg_conselho)), nr_registro = TRIM(nr_registro);

ALTER TABLE tb_registros_profissionais ALTER COLUMN sg_conselho SET DATA TYPE VARCHAR(3);
ALTER TABLE tb_registros_profissionais ALTER COLUMN nr_registro SET DATA TYPE VARCHAR(20);

-- PENDENTE: aguardando conferência manual; VALIDADO: registro ativo e nome
-- conferindo; INVALIDO: registro inexistente, inativo ou de outra pessoa.
ALTER TABLE tb_registros_profissionais ADD COLUMN st_validacao VARCHAR(20) DEFAULT 'PENDENTE' NOT NULL;
ALTER TABLE tb_registros_profissionais ADD COLUMN nm_consulta VARCHAR(500);
ALTER TABLE tb_registros_profissionais ADD COLUMN ds_situacao_consulta VARCHAR(100);
ALTER TABLE tb_registros_profissionais ADD COLUMN ds_resultado VARCHAR(500);
ALTER TABLE tb_registros_profissionais ADD COLUMN dt_consulta TIMESTAMP;

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT pk_tb_registros_profissionais PRIMARY KEY (id_registro);

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT unq_registro_conselho UNIQUE (sg_conselho, id_estado, nr_registro);

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT ck_sg_conselho CHECK (sg_conselho IN ('CRP', 'OAB', 'CRM'));

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT ck_st_validacao CHECK (st_validacao IN ('PENDENTE', 'VALIDADO', 'INVALIDO'));

CREATE INDEX idx_rp_voluntario ON tb_registros_profissionais (id_voluntario);

-- tb_solicitacao_contato: log dos e-mails enviados pelo chatbot -----------
-- Guarda só quando, para qual voluntária e o resultado do envio.
CREATE TABLE tb_solicitacao_contato (
    id_solicitacao INT GENERATED BY DEFAULT AS IDENTITY,
    id_voluntario INT NOT NULL,
    id_auxilio INT NOT NULL,
    dt_solicitacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    st_envio VARCHAR(20) NOT NULL,
    fl_redigido_por_ia BOOLEAN NOT NULL,
    CONSTRAINT pk_tb_solicitacao_contato PRIMARY KEY (id_solicitacao),
    CONSTRAINT ck_st_envio CHECK (st_envio IN ('ENVIADO', 'FALHOU', 'SIMULADO'))
);

ALTER TABLE tb_solicitacao_contato
ADD CONSTRAINT fk_sc_voluntario FOREIGN KEY (id_voluntario)
REFERENCES tb_voluntarios (id_voluntario) ON DELETE CASCADE;

ALTER TABLE tb_solicitacao_contato
ADD CONSTRAINT fk_sc_auxilio FOREIGN KEY (id_auxilio)
REFERENCES tb_auxilio (id_auxilio);
