-- =========================================================================
-- Mulher+ — V4: verificação da voluntária (e-mail e identidade)
--
-- 1. Confirmação do e-mail: depois do cadastro, a voluntária recebe um código
--    de 6 dígitos no e-mail informado e precisa digitá-lo no site.
-- 2. Identidade: ela baixa o termo de voluntariado em PDF (com um código único
--    do cadastro), assina pelo gov.br e envia o arquivo assinado. A API confere
--    a assinatura digital e se o nome do certificado é o mesmo do cadastro.
--
-- Só com e-mail confirmado, identidade confirmada e registro profissional
-- validado a equipe consegue aprovar o cadastro.
--
-- Só acrescenta colunas: nenhuma coluna existente muda de nome ou de tipo.
-- Cadastros que já existiam ficam com e-mail e identidade não confirmados.
-- =========================================================================

-- Confirmação do e-mail ----------------------------------------------------
ALTER TABLE tb_voluntarios ADD COLUMN fl_email_confirmado BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE tb_voluntarios ADD COLUMN dt_email_confirmado TIMESTAMP;
-- Resumo criptográfico (HMAC-SHA256) do código enviado; o código em si não é guardado.
ALTER TABLE tb_voluntarios ADD COLUMN ds_codigo_confirmacao VARCHAR(64);
ALTER TABLE tb_voluntarios ADD COLUMN dt_codigo_enviado TIMESTAMP;
ALTER TABLE tb_voluntarios ADD COLUMN nr_tentativas_codigo INT DEFAULT 0 NOT NULL;

-- Identidade (termo assinado pelo gov.br) -----------------------------------
-- Código impresso no termo em PDF: amarra o documento assinado a este cadastro.
ALTER TABLE tb_voluntarios ADD COLUMN ds_codigo_termo VARCHAR(20);
ALTER TABLE tb_voluntarios ADD COLUMN fl_identidade_confirmada BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE tb_voluntarios ADD COLUMN dt_identidade_confirmada TIMESTAMP;
-- Nome e emissor do certificado digital que assinou o termo.
ALTER TABLE tb_voluntarios ADD COLUMN nm_assinante VARCHAR(300);
ALTER TABLE tb_voluntarios ADD COLUMN ds_emissor_assinatura VARCHAR(300);
-- Resultado da última conferência da assinatura (para a equipe).
ALTER TABLE tb_voluntarios ADD COLUMN ds_resultado_assinatura VARCHAR(500);
