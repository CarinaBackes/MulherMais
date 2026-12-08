-- =========================================================================
-- Mulher+ — V5: o pedido de contato sai do e-mail da própria usuária
--
-- Ao confirmar no chat, o site abre o e-mail da usuária (Gmail, Outlook ou o
-- aplicativo dela) já preenchido, e ela mesma envia à voluntária. O servidor não
-- envia mais por SMTP; só registra o pedido, como antes (sem o texto e sem o
-- contato da usuária), agora com o status ABERTO_NO_EMAIL.
-- Só amplia a lista de status aceitos; nenhuma coluna muda.
-- =========================================================================

ALTER TABLE tb_solicitacao_contato DROP CONSTRAINT ck_st_envio;

ALTER TABLE tb_solicitacao_contato
ADD CONSTRAINT ck_st_envio CHECK (st_envio IN ('ENVIADO', 'FALHOU', 'SIMULADO', 'ABERTO_NO_EMAIL'));
