CREATE EXTENSION IF NOT EXISTS unaccent;

-- tb_estado + inserções
CREATE TABLE tb_estado (
    id_estado INT GENERATED ALWAYS AS IDENTITY,
    uf_estado VARCHAR(2) NOT NULL UNIQUE,
    CONSTRAINT pk_tb_estado PRIMARY KEY (id_estado)
);

INSERT INTO tb_estado (uf_estado) VALUES
('AC'), ('AL'), ('AP'), ('AM'), ('BA'), ('CE'), ('DF'), ('ES'), ('GO'),
('MA'), ('MT'), ('MS'), ('MG'), ('PA'), ('PB'), ('PR'), ('PE'), ('PI'),
('RJ'), ('RN'), ('RS'), ('RO'), ('RR'), ('SC'), ('SP'), ('SE'), ('TO');

-- tb_cidade + inserções
CREATE TABLE tb_cidade (
    id_cidade INT GENERATED ALWAYS AS IDENTITY,
    id_estado INT NOT NULL,
    nm_cidade VARCHAR(300) NOT NULL,
	CONSTRAINT pk_tb_cidade PRIMARY KEY (id_cidade),
	CONSTRAINT unq_estado_cidade UNIQUE (id_estado, nm_cidade)
);

---------------------------------------------------------------------------

ALTER TABLE tb_cidade
ADD CONSTRAINT fk_cidade_estado FOREIGN KEY (id_estado)
REFERENCES tb_estado (id_estado) ON DELETE CASCADE;

-- Inserindo cidades do RS (o id do estado é buscado pela sigla, sem depender da ordem de inserção)
INSERT INTO tb_cidade (id_estado, nm_cidade)
SELECT E.id_estado, C.nm_cidade
FROM tb_estado E,
     (VALUES ('Porto Alegre'), ('Canoas'), ('Gravataí'), ('Esteio'), ('Sapucaia do Sul')) AS C(nm_cidade)
WHERE E.uf_estado = 'RS';

---------------------------------------------------------------------------

-- tb_auxilio + inserções
CREATE TABLE tb_auxilio (
    id_auxilio INT GENERATED ALWAYS AS IDENTITY,
    nm_auxilio VARCHAR(500) NOT NULL UNIQUE,
    ds_auxilio VARCHAR(500) NOT NULL,
    CONSTRAINT pk_tb_auxilio PRIMARY KEY (id_auxilio)
);

INSERT INTO tb_auxilio (nm_auxilio, ds_auxilio) VALUES
('Ajuda Psicológica', 'Atendimento e suporte psicológico prestado por profissionais e voluntários capacitados'),
('Auxílio Jurídico', 'Orientação legal e suporte jurídico gratuito');

---------------------------------------------------------------------------
CREATE TABLE tb_voluntarios (
    id_voluntario INT GENERATED ALWAYS AS IDENTITY,
    nm_voluntario VARCHAR(500) NOT NULL,
    ds_voluntario VARCHAR(500) NOT NULL,
    email VARCHAR(300) NOT NULL UNIQUE,
    CONSTRAINT pk_tb_voluntarios PRIMARY KEY (id_voluntario)
);

INSERT INTO tb_voluntarios (nm_voluntario, ds_voluntario, email) VALUES
('Ana Clara Souza', 'Psicóloga clínica voluntária especializada em apoio a mulheres', 'anaclara.psico@email.com'),
('Carlos Eduardo Santos', 'Advogado com foco em direito das famílias e direitos fundamentais', 'carlos.santos.adv@email.com'),
('Instituto Apoio Humano', 'ONG dedicada à assistência jurídica e psicológica gratuita', 'contato@apoiohumano.org');

---------------------------------------------------------------------------
-- Tabela para registrar CRP,CRM, OAB, etc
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
---------------------------------------------------------------------------

-- Tabela relacional: tb_auxilio_voluntario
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

-- inserção:
INSERT INTO tb_auxilio_voluntario (id_auxilio, id_voluntario) VALUES 
(1,1),
(2,2),
(1,3),
(2,3);

---------------------------------------------------------------------------
-- tabelas para definirem a modalidade do auxílio oferecido por determinado voluntário

CREATE TABLE tb_modalidade_online (
	id_auxilio INT NOT NULL,
	id_voluntario INT NOT NULL,
	CONSTRAINT pk_tb_modalidade_online PRIMARY KEY (id_auxilio, id_voluntario)
);

ALTER TABLE tb_modalidade_online
ADD CONSTRAINT fk_mo_auxilio_voluntario FOREIGN KEY (id_auxilio, id_voluntario)
REFERENCES tb_auxilio_voluntario (id_auxilio, id_voluntario) ON DELETE CASCADE;

-- inserção:
INSERT INTO tb_modalidade_online (id_auxilio, id_voluntario) VALUES (1, 1);
INSERT INTO tb_modalidade_online (id_auxilio, id_voluntario) VALUES (2, 2); 

---------------------------------------------------------------------------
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

-- inserção:
INSERT INTO tb_modalidade_presencial (id_auxilio, id_voluntario, id_cidade) VALUES 
(2, 2, 1),
(2, 2, 2),
(1, 3, 1),
(2, 3, 1);
---------------------------------------------------------------------------

-- Ana só online
-- Carlos online e presencial (canoas e POA)
-- ONG presencial (POA)

