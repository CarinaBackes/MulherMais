CREATE EXTENSION IF NOT EXISTS unaccent;

-- Listar todos os auxílios disponíveis
SELECT nm_auxilio FROM tb_auxilio;

-- Listar as cidades atendidas por um estado específico
SELECT C.id_cidade,C.nm_cidade, E.uf_estado 
FROM tb_cidade C
JOIN tb_estado E ON C.id_estado = E.id_estado
WHERE unaccent(lower(uf_estado)) = unaccent(lower('rs'));

-- Buscar voluntários por Auxílio na modalidade online
-- EX: Voluntário que oferece auxílio psicológico online
-- 1 é o id do auxílio psicológico
SELECT V.id_voluntario, V.nm_voluntario
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_online MO
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_voluntario = MO.id_voluntario
AND AV.id_auxilio = MO.id_auxilio
AND MO.id_auxilio = 1;


-- Buscar voluntários por Auxílio na modalidade presencial
-- EX: Voluntário que oferece auxílio jurídico presencial 
-- 2 é o id do auxílio jurídico
SELECT V.id_voluntario, V.nm_voluntario, C.nm_cidade
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_presencial MP, tb_cidade C
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_voluntario = MP.id_voluntario
AND AV.id_auxilio = MP.id_auxilio
AND MP.id_cidade = C.id_cidade
AND MP.id_auxilio = 2;



