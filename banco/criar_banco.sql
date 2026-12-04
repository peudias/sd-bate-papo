-- Item 1: banco de dados remoto no lugar do arquivo-texto.
-- Rodar uma vez no MySQL de cada middleware (Banco A e Banco B):
--   mysql -u root -p < criar_banco.sql

CREATE DATABASE IF NOT EXISTS chat_sd
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE chat_sd;

-- Uma linha por mensagem do bate-papo.
--   id        identificador único da mensagem; como é a chave primária,
--             a mesma mensagem nunca é gravada duas vezes (usado na replicação para o Banco B)
--   origem    cliente que enviou: desktop, web (e depois terceiro)
--   conteudo  a mensagem como os clientes exibem
--   data_hora quando o middleware recebeu; define a ordem da conversa
CREATE TABLE IF NOT EXISTS mensagens (
    id        VARCHAR(36) NOT NULL,
    origem    VARCHAR(20) NOT NULL,
    conteudo  TEXT        NOT NULL,
    data_hora DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id)
);

-- Usuário do middleware, com acesso de qualquer computador da rede ('%').
-- Se trocar a senha aqui, troque também em Util.java do middleware.
CREATE USER IF NOT EXISTS 'chat'@'%' IDENTIFIED BY 'chat123';
GRANT SELECT, INSERT ON chat_sd.* TO 'chat'@'%';
FLUSH PRIVILEGES;
