-- =========================================================================
-- Mulher+ — consultas úteis para a equipe (PostgreSQL).
--
-- As tabelas são criadas pelas migrações em database/migrations (Flyway).
-- Credenciais de acesso NÃO ficam no repositório: use variáveis de ambiente
-- (DB_URL, DB_USERNAME, DB_PASSWORD).
--
-- unaccent() ignora acentos nas buscas por nome. Habilite uma vez por banco:
CREATE EXTENSION IF NOT EXISTS unaccent;
-- =========================================================================

-- Cidades cadastradas em um estado
SELECT C.id_cidade, C.nm_cidade, E.uf_estado
FROM tb_cidade C
JOIN tb_estado E ON E.id_estado = C.id_estado
WHERE lower(E.uf_estado) = lower('rs')
ORDER BY C.nm_cidade;

-- Voluntárias que APARECEM no chatbot: cadastro aprovado e registro validado.
-- Áreas: PSICOLOGICA, JURIDICA ou MEDICA.
SELECT V.id_voluntario, V.nm_voluntario, V.email, V.telefone
FROM tb_voluntarios V
JOIN tb_auxilio_voluntario AV ON AV.id_voluntario = V.id_voluntario
JOIN tb_auxilio A ON A.id_auxilio = AV.id_auxilio
WHERE A.cd_auxilio = 'PSICOLOGICA'
  AND V.st_aprovacao = 'APROVADO'
  AND EXISTS (SELECT 1 FROM tb_registros_profissionais R
              WHERE R.id_voluntario = V.id_voluntario AND R.st_validacao = 'VALIDADO');

-- ... na modalidade online
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email, V.telefone
FROM tb_voluntarios V
JOIN tb_modalidade_online MO ON MO.id_voluntario = V.id_voluntario
JOIN tb_auxilio A ON A.id_auxilio = MO.id_auxilio
WHERE A.cd_auxilio = 'JURIDICA'
  AND V.st_aprovacao = 'APROVADO'
  AND EXISTS (SELECT 1 FROM tb_registros_profissionais R
              WHERE R.id_voluntario = V.id_voluntario AND R.st_validacao = 'VALIDADO');

-- ... na modalidade presencial, em uma cidade (ignorando acentos e maiúsculas)
SELECT V.id_voluntario, V.nm_voluntario, V.ds_voluntario, V.email, C.nm_cidade, E.uf_estado
FROM tb_voluntarios V
JOIN tb_modalidade_presencial MP ON MP.id_voluntario = V.id_voluntario
JOIN tb_auxilio A ON A.id_auxilio = MP.id_auxilio
JOIN tb_cidade C ON C.id_cidade = MP.id_cidade
JOIN tb_estado E ON E.id_estado = C.id_estado
WHERE A.cd_auxilio = 'MEDICA'
  AND unaccent(lower(C.nm_cidade)) = unaccent(lower('porto alegre'))
  AND lower(E.uf_estado) = lower('rs')
  AND V.st_aprovacao = 'APROVADO'
  AND EXISTS (SELECT 1 FROM tb_registros_profissionais R
              WHERE R.id_voluntario = V.id_voluntario AND R.st_validacao = 'VALIDADO');

-- Fila da equipe: cadastros aguardando aprovação, com a situação do registro
SELECT V.id_voluntario, V.nm_voluntario, V.email, V.dt_cadastro,
       R.nm__registro_profissional AS conselho, R.num__registro_profissional AS numero, E.uf_estado AS uf_registro, R.st_validacao, R.ds_resultado
FROM tb_voluntarios V
JOIN tb_registros_profissionais R ON R.id_voluntario = V.id_voluntario
JOIN tb_estado E ON E.id_estado = R.id_estado
WHERE V.st_aprovacao = 'AGUARDANDO'
ORDER BY V.dt_cadastro;

-- Pedidos de contato enviados por mês e área (o texto dos e-mails não é guardado)
SELECT date_trunc('month', S.dt_solicitacao) AS mes, A.cd_auxilio, S.st_envio, COUNT(*) AS total
FROM tb_solicitacao_contato S
JOIN tb_auxilio A ON A.id_auxilio = S.id_auxilio
GROUP BY 1, 2, 3
ORDER BY 1 DESC, 2, 3;
