-- =========================================================================
-- Mulher+ — V1: estrutura inicial (modelo relacional da fase 1)
--
-- É o script original do diagrama (tb_estado, tb_cidade, tb_auxilio,
-- tb_voluntarios, as tabelas de modalidade e tb_registros_profissionais), sem os dados fictícios de
-- voluntárias, que agora ficam em database/seeds (só para desenvolvimento).
--
-- Compatível com PostgreSQL e com o H2 em modo PostgreSQL (usado nos testes).
-- =========================================================================

-- tb_estado ---------------------------------------------------------------
CREATE TABLE tb_estado (
    id_estado INT GENERATED ALWAYS AS IDENTITY,
    uf_estado VARCHAR(2) NOT NULL UNIQUE,
    CONSTRAINT pk_tb_estado PRIMARY KEY (id_estado)
);

INSERT INTO tb_estado (uf_estado) VALUES
('AC'), ('AL'), ('AP'), ('AM'), ('BA'), ('CE'), ('DF'), ('ES'), ('GO'),
('MA'), ('MT'), ('MS'), ('MG'), ('PA'), ('PB'), ('PR'), ('PE'), ('PI'),
('RJ'), ('RN'), ('RS'), ('RO'), ('RR'), ('SC'), ('SP'), ('SE'), ('TO');

-- tb_cidade ---------------------------------------------------------------
CREATE TABLE tb_cidade (
    id_cidade INT GENERATED ALWAYS AS IDENTITY,
    id_estado INT NOT NULL,
    nm_cidade VARCHAR(300) NOT NULL,
    CONSTRAINT pk_tb_cidade PRIMARY KEY (id_cidade),
    CONSTRAINT unq_estado_cidade UNIQUE (id_estado, nm_cidade)
);

ALTER TABLE tb_cidade
ADD CONSTRAINT fk_cidade_estado FOREIGN KEY (id_estado)
REFERENCES tb_estado (id_estado) ON DELETE CASCADE;

-- Cidades do RS atendidas no piloto (o id do estado vem da sigla).
INSERT INTO tb_cidade (id_estado, nm_cidade)
SELECT E.id_estado, C.nm_cidade
FROM tb_estado E,
     (VALUES ('Porto Alegre'), ('Canoas'), ('Gravataí'), ('Esteio'), ('Sapucaia do Sul')) AS C(nm_cidade)
WHERE E.uf_estado = 'RS';

-- tb_auxilio --------------------------------------------------------------
CREATE TABLE tb_auxilio (
    id_auxilio INT GENERATED ALWAYS AS IDENTITY,
    nm_auxilio VARCHAR(500) NOT NULL UNIQUE,
    ds_auxilio VARCHAR(500) NOT NULL,
    CONSTRAINT pk_tb_auxilio PRIMARY KEY (id_auxilio)
);

INSERT INTO tb_auxilio (nm_auxilio, ds_auxilio) VALUES
('Ajuda Psicológica', 'Atendimento e suporte psicológico prestado por profissionais e voluntários capacitados'),
('Auxílio Jurídico', 'Orientação legal e suporte jurídico gratuito');

-- tb_voluntarios ----------------------------------------------------------
CREATE TABLE tb_voluntarios (
    id_voluntario INT GENERATED ALWAYS AS IDENTITY,
    nm_voluntario VARCHAR(500) NOT NULL,
    ds_voluntario VARCHAR(500) NOT NULL,
    email VARCHAR(300) NOT NULL UNIQUE,
    CONSTRAINT pk_tb_voluntarios PRIMARY KEY (id_voluntario)
);

-- tb_auxilio_voluntario: quais auxílios cada voluntária oferece -----------
CREATE TABLE tb_auxilio_voluntario (
    id_auxilio INT NOT NULL,
    id_voluntario INT NOT NULL,
    CONSTRAINT pk_tb_auxilio_voluntario PRIMARY KEY (id_auxilio, id_voluntario)
);

ALTER TABLE tb_auxilio_voluntario
ADD CONSTRAINT fk_av_auxilio FOREIGN KEY (id_auxilio)
REFERENCES tb_auxilio (id_auxilio) ON DELETE CASCADE;

ALTER TABLE tb_auxilio_voluntario
ADD CONSTRAINT fk_av_voluntario FOREIGN KEY (id_voluntario)
REFERENCES tb_voluntarios (id_voluntario) ON DELETE CASCADE;

-- Modalidades do auxílio oferecido por cada voluntária --------------------
CREATE TABLE tb_modalidade_online (
    id_auxilio INT NOT NULL,
    id_voluntario INT NOT NULL,
    CONSTRAINT pk_tb_modalidade_online PRIMARY KEY (id_auxilio, id_voluntario)
);

ALTER TABLE tb_modalidade_online
ADD CONSTRAINT fk_mo_auxilio_voluntario FOREIGN KEY (id_auxilio, id_voluntario)
REFERENCES tb_auxilio_voluntario (id_auxilio, id_voluntario) ON DELETE CASCADE;

CREATE TABLE tb_modalidade_presencial (
    id_auxilio INT NOT NULL,
    id_voluntario INT NOT NULL,
    id_cidade INT NOT NULL,
    CONSTRAINT pk_tb_modalidade_presencial PRIMARY KEY (id_auxilio, id_voluntario, id_cidade)
);

ALTER TABLE tb_modalidade_presencial
ADD CONSTRAINT fk_mp_auxilio_voluntario FOREIGN KEY (id_auxilio, id_voluntario)
REFERENCES tb_auxilio_voluntario (id_auxilio, id_voluntario) ON DELETE CASCADE;

ALTER TABLE tb_modalidade_presencial
ADD CONSTRAINT fk_mp_cidade FOREIGN KEY (id_cidade)
REFERENCES tb_cidade (id_cidade) ON DELETE CASCADE;

-- Registro profissional (CRP, CRM, OAB etc.) da voluntária, como criado pela equipe
-- no script original. A V2 completa esta tabela (status da conferência, chave primária).
CREATE TABLE tb_registros_profissionais (
    id_registro_profissional INT GENERATED ALWAYS AS IDENTITY,
    nm__registro_profissional VARCHAR(100) NOT NULL,
    num__registro_profissional VARCHAR(50) NOT NULL,
    id_estado INTEGER NOT NULL,
    id_voluntario INTEGER NOT NULL
);

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT fk_rp_id_estado FOREIGN KEY (id_estado)
REFERENCES tb_estado (id_estado) ON DELETE CASCADE;

ALTER TABLE tb_registros_profissionais
ADD CONSTRAINT fk_rp_id_voluntario FOREIGN KEY (id_voluntario)
REFERENCES tb_voluntarios (id_voluntario) ON DELETE CASCADE;
