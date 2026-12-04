-- Item 1: banco de dados remoto no lugar do arquivo-texto.
-- Rodar uma vez no MySQL do middleware A (o Banco B usa o criar_banco_b.sql):
--   mysql -u root -p < criar_banco.sql

CREATE DATABASE IF NOT EXISTS chat_sd
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE chat_sd;

-- Uma linha por mensagem do bate-papo.
-- Item 2: cada campo do JSON da mensagem virou uma coluna (antes era um HTML pronto).
--   id           identificador único (UUID) criado pelo cliente; como é a chave primária,
--                a mesma mensagem nunca é gravada duas vezes (usado na replicação para o Banco B)
--   remetente    nickname de quem enviou
--   destinatario TODOS (sala única)
--   conteudo     só o texto digitado, sem formatação
--   modo         fala, grita, sussurra, xinga (desktop) ou diz (web)
--   cor          cor do nickname escolhida no login
--   avatar       arquivo do avatar, na pasta /figurinhas do servidor web
--   figurinha    arquivo da figurinha/GIF enviada junto, ou NULL
--   origem       cliente que enviou: desktop, web (e depois terceiro)
--   data_hora    quando o middleware recebeu; define a ordem da conversa
CREATE TABLE IF NOT EXISTS mensagens (
    id           VARCHAR(36)  NOT NULL,
    remetente    VARCHAR(50)  NOT NULL,
    destinatario VARCHAR(50)  NOT NULL DEFAULT 'TODOS',
    conteudo     TEXT         NOT NULL,
    modo         VARCHAR(20)  NOT NULL,
    cor          VARCHAR(20)  NULL,
    avatar       VARCHAR(100) NULL,
    figurinha    VARCHAR(100) NULL,
    origem       VARCHAR(20)  NOT NULL,
    data_hora    DATETIME(3)  NOT NULL,
    PRIMARY KEY (id)
);

-- Usuário do middleware, com acesso de qualquer computador da rede ('%').
-- Se trocar a senha aqui, troque também em Util.java do middleware.
CREATE USER IF NOT EXISTS 'chat'@'%' IDENTIFIED BY 'chat123';
GRANT SELECT, INSERT ON chat_sd.* TO 'chat'@'%';
FLUSH PRIVILEGES;
