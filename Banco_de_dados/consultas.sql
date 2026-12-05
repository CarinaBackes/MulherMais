SET search_path TO mulhermais;

-- Listar as cidades atendidas em um estado específico
SELECT C.id_cidade,C.nm_cidade, E.uf_estado 
FROM tb_cidade C, tb_estado E
WHERE C.id_estado = E.id_estado
AND unaccent(lower(uf_estado)) = unaccent(lower('rs'));

-- Buscar voluntários que oferecem  auxílio psicológico na modalidade online
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_online MO
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_voluntario = MO.id_voluntario
AND AV.id_auxilio = MO.id_auxilio
AND MO.id_auxilio = 1;

-- Buscar voluntários que oferecem auxílio jurídico na modalidade online
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_online MO
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_voluntario = MO.id_voluntario
AND AV.id_auxilio = MO.id_auxilio
AND MO.id_auxilio = 2;

-- Buscar voluntários por auxílio na modalidade presencial em determinado estado e determinada cidade:
-- auxilio: psicológico (id 1)
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email, C.nm_cidade, E.uf_estado
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_presencial MP, tb_cidade C, tb_estado E
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_auxilio = 1
AND AV.id_voluntario = MP.id_voluntario
AND AV.id_auxilio = MP.id_auxilio
AND MP.id_cidade = C.id_cidade
AND C.id_estado = E.id_estado
AND unaccent(lower(C.nm_cidade)) = unaccent(lower('exemplo_nome_da_cidade'))
AND unaccent(lower(E.uf_estado)) = unaccent(lower('exemplo_uf_estado'));

-- Buscar voluntários por auxílio na modalidade presencial em determinado estado e determinada cidade:
-- auxilio: jurídico (id 2)
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email, C.nm_cidade, E.uf_estado
FROM tb_voluntarios V, tb_auxilio_voluntario AV, tb_modalidade_presencial MP, tb_cidade C, tb_estado E
WHERE V.id_voluntario = AV.id_voluntario
AND AV.id_auxilio = 2
AND AV.id_voluntario = MP.id_voluntario
AND AV.id_auxilio = MP.id_auxilio
AND MP.id_cidade = C.id_cidade
AND C.id_estado = E.id_estado
AND unaccent(lower(C.nm_cidade)) = unaccent(lower('exemplo_nome_da_cidade'))
AND unaccent(lower(E.uf_estado)) = unaccent(lower('exemplo_uf_estado'));


-- As credenciais de acesso ao banco NÃO devem ficar no repositório.
-- Configure-as por variáveis de ambiente (DB_URL, DB_USERNAME, DB_PASSWORD).
