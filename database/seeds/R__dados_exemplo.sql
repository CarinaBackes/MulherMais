-- =========================================================================
-- Mulher+ — dados de EXEMPLO para desenvolvimento e testes.
--
-- Todas as pessoas, registros, e-mails e telefones abaixo são FICTÍCIOS
-- (domínio reservado .example). Só é aplicado nos perfis "dev" e "h2";
-- nunca rode em produção.
--
-- É uma migração "repetível" do Flyway: pode rodar de novo sem duplicar
-- nada (cada INSERT confere se o dado já existe).
-- =========================================================================

-- Cidades usadas pelos exemplos -------------------------------------------
INSERT INTO tb_cidade (id_estado, nm_cidade)
SELECT E.id_estado, C.nm_cidade
FROM tb_estado E
JOIN (VALUES
    ('SP', 'São Paulo'), ('SP', 'Campinas'), ('SP', 'Santos'),
    ('RJ', 'Rio de Janeiro'), ('RJ', 'Niterói'),
    ('MG', 'Belo Horizonte'), ('PR', 'Curitiba'), ('BA', 'Salvador'),
    ('DF', 'Brasília'), ('RS', 'Porto Alegre')
) AS C(uf, nm_cidade) ON C.uf = E.uf_estado
WHERE NOT EXISTS (
    SELECT 1 FROM tb_cidade X WHERE X.id_estado = E.id_estado AND X.nm_cidade = C.nm_cidade
);

-- Voluntárias -------------------------------------------------------------
INSERT INTO tb_voluntarios (nm_voluntario, ds_voluntario, email, telefone,
                            fl_aceite_termo, dt_aceite_termo, st_aprovacao, dt_aprovacao,
                            fl_email_confirmado, dt_email_confirmado)
SELECT V.nm, V.ds, V.email, V.tel, TRUE, CURRENT_TIMESTAMP, V.st,
       CASE WHEN V.st = 'APROVADO' THEN CURRENT_TIMESTAMP END,
       TRUE, CURRENT_TIMESTAMP
FROM (VALUES
    ('Dra. Ana Souza (exemplo)', 'Psicóloga voluntária, atendimento por vídeo.', 'ana.souza@voluntarias.example', '(11) 90000-0001', 'APROVADO'),
    ('Dra. Helena Costa (exemplo)', 'Advogada, orientação jurídica gratuita por vídeo e telefone.', 'helena.costa@voluntarias.example', '(11) 90000-0002', 'APROVADO'),
    ('Dra. Marina Alves (exemplo)', 'Atendimento psicológico presencial.', 'marina.alves@voluntarias.example', '(11) 90000-0003', 'APROVADO'),
    ('Dra. Paula Ribeiro (exemplo)', 'Assistência jurídica presencial.', 'paula.ribeiro@voluntarias.example', '(11) 90000-0004', 'APROVADO'),
    ('Dra. Beatriz Lima (exemplo)', 'Psicóloga voluntária.', 'beatriz.lima@voluntarias.example', '(21) 90000-0005', 'APROVADO'),
    ('Dra. Renata Dias (exemplo)', 'Atendimento jurídico presencial.', 'renata.dias@voluntarias.example', '(19) 90000-0006', 'APROVADO'),
    ('Dra. Carla Mendes (exemplo)', 'Médica de família, orientação online e atendimento presencial.', 'carla.mendes@voluntarias.example', '(51) 90000-0007', 'APROVADO'),
    ('Dra. Lúcia Teixeira (exemplo)', 'Cadastro aguardando conferência da equipe.', 'lucia.teixeira@voluntarias.example', '(11) 90000-0008', 'AGUARDANDO')
) AS V(nm, ds, email, tel, st)
WHERE NOT EXISTS (SELECT 1 FROM tb_voluntarios X WHERE X.email = V.email);

-- As voluntárias de exemplo já vêm com e-mail e identidade confirmados (vale também
-- para bancos de desenvolvimento criados antes da V4).
UPDATE tb_voluntarios
SET fl_email_confirmado = TRUE,
    dt_email_confirmado = COALESCE(dt_email_confirmado, CURRENT_TIMESTAMP),
    fl_identidade_confirmada = TRUE,
    dt_identidade_confirmada = CURRENT_TIMESTAMP,
    nm_assinante = TRIM(REPLACE(REPLACE(nm_voluntario, 'Dra. ', ''), '(exemplo)', '')),
    ds_resultado_assinatura = 'Assinatura fictícia (dados de exemplo).'
WHERE email LIKE '%@voluntarias.example' AND fl_identidade_confirmada = FALSE;

-- Registro profissional de cada voluntária ---------------------------------
INSERT INTO tb_registros_profissionais (id_voluntario, nm__registro_profissional, num__registro_profissional, id_estado,
                                      st_validacao, ds_resultado, dt_consulta)
SELECT V.id_voluntario, R.sg, R.nr, E.id_estado, R.st, 'Registro fictício (dados de exemplo).', CURRENT_TIMESTAMP
FROM (VALUES
    ('ana.souza@voluntarias.example', 'CRP', '06/000001', 'SP', 'VALIDADO'),
    ('helena.costa@voluntarias.example', 'OAB', '000002', 'SP', 'VALIDADO'),
    ('marina.alves@voluntarias.example', 'CRP', '06/000003', 'SP', 'VALIDADO'),
    ('paula.ribeiro@voluntarias.example', 'OAB', '000004', 'SP', 'VALIDADO'),
    ('beatriz.lima@voluntarias.example', 'CRP', '05/000005', 'RJ', 'VALIDADO'),
    ('renata.dias@voluntarias.example', 'OAB', '000006', 'SP', 'VALIDADO'),
    ('carla.mendes@voluntarias.example', 'CRM', '000007', 'RS', 'VALIDADO'),
    ('lucia.teixeira@voluntarias.example', 'CRP', '06/000008', 'SP', 'PENDENTE')
) AS R(email, sg, nr, uf, st)
JOIN tb_voluntarios V ON V.email = R.email
JOIN tb_estado E ON E.uf_estado = R.uf
WHERE NOT EXISTS (SELECT 1 FROM tb_registros_profissionais X WHERE X.id_voluntario = V.id_voluntario);

-- Auxílio oferecido -------------------------------------------------------
INSERT INTO tb_auxilio_voluntario (id_auxilio, id_voluntario)
SELECT A.id_auxilio, V.id_voluntario
FROM (VALUES
    ('ana.souza@voluntarias.example', 'PSICOLOGICA'),
    ('helena.costa@voluntarias.example', 'JURIDICA'),
    ('marina.alves@voluntarias.example', 'PSICOLOGICA'),
    ('paula.ribeiro@voluntarias.example', 'JURIDICA'),
    ('beatriz.lima@voluntarias.example', 'PSICOLOGICA'),
    ('renata.dias@voluntarias.example', 'JURIDICA'),
    ('carla.mendes@voluntarias.example', 'MEDICA'),
    ('lucia.teixeira@voluntarias.example', 'PSICOLOGICA')
) AS L(email, cd)
JOIN tb_voluntarios V ON V.email = L.email
JOIN tb_auxilio A ON A.cd_auxilio = L.cd
WHERE NOT EXISTS (
    SELECT 1 FROM tb_auxilio_voluntario X WHERE X.id_auxilio = A.id_auxilio AND X.id_voluntario = V.id_voluntario
);

-- Modalidade online -------------------------------------------------------
INSERT INTO tb_modalidade_online (id_auxilio, id_voluntario)
SELECT A.id_auxilio, V.id_voluntario
FROM (VALUES
    ('ana.souza@voluntarias.example', 'PSICOLOGICA'),
    ('helena.costa@voluntarias.example', 'JURIDICA'),
    ('carla.mendes@voluntarias.example', 'MEDICA'),
    ('lucia.teixeira@voluntarias.example', 'PSICOLOGICA')
) AS L(email, cd)
JOIN tb_voluntarios V ON V.email = L.email
JOIN tb_auxilio A ON A.cd_auxilio = L.cd
WHERE NOT EXISTS (
    SELECT 1 FROM tb_modalidade_online X WHERE X.id_auxilio = A.id_auxilio AND X.id_voluntario = V.id_voluntario
);

-- Modalidade presencial ---------------------------------------------------
INSERT INTO tb_modalidade_presencial (id_auxilio, id_voluntario, id_cidade)
SELECT A.id_auxilio, V.id_voluntario, C.id_cidade
FROM (VALUES
    ('marina.alves@voluntarias.example', 'PSICOLOGICA', 'SP', 'São Paulo'),
    ('paula.ribeiro@voluntarias.example', 'JURIDICA', 'SP', 'São Paulo'),
    ('beatriz.lima@voluntarias.example', 'PSICOLOGICA', 'RJ', 'Rio de Janeiro'),
    ('renata.dias@voluntarias.example', 'JURIDICA', 'SP', 'Campinas'),
    ('carla.mendes@voluntarias.example', 'MEDICA', 'RS', 'Porto Alegre')
) AS L(email, cd, uf, cidade)
JOIN tb_voluntarios V ON V.email = L.email
JOIN tb_auxilio A ON A.cd_auxilio = L.cd
JOIN tb_estado E ON E.uf_estado = L.uf
JOIN tb_cidade C ON C.id_estado = E.id_estado AND C.nm_cidade = L.cidade
WHERE NOT EXISTS (
    SELECT 1 FROM tb_modalidade_presencial X
    WHERE X.id_auxilio = A.id_auxilio AND X.id_voluntario = V.id_voluntario AND X.id_cidade = C.id_cidade
);
