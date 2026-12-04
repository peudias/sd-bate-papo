package com.mycompany.chat_client_web;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

// Item 5: ponto de WebSocket do gateway de publicidade (ws://servidor:8080/Chat_Client_Web/publicidade).
// WebSocket é uma conexão que fica ABERTA entre o navegador e o servidor; assim o servidor consegue
// empurrar o aviso para a página na hora em que ele chega, sem a página ficar perguntando.
// Cada aba do navegador aberta no publicidade.jsp é uma Session guardada aqui.
@ServerEndpoint("/publicidade")
public class PublicidadeWebSocket {

    // navegadores conectados agora (CopyOnWriteArraySet aceita várias threads ao mesmo tempo)
    private static final Set<Session> sessoes = new CopyOnWriteArraySet<>();

    // último aviso recebido, para a página nova já abrir com a propaganda da vez
    private static volatile String ultimoAviso = null;

    @OnOpen
    public void abrir(Session sessao) {
        sessoes.add(sessao);
        if (ultimoAviso != null) {
            sessao.getAsyncRemote().sendText(ultimoAviso);
        }
    }

    @OnClose
    public void fechar(Session sessao) {
        sessoes.remove(sessao);
    }

    @OnError
    public void erro(Session sessao, Throwable erro) {
        sessoes.remove(sessao);
    }

    // Chamado pelo gateway quando chega um aviso multicast: repassa o mesmo JSON a todos os navegadores
    public static void enviarATodos(String json) {
        ultimoAviso = json;
        for (Session sessao : sessoes) {
            if (sessao.isOpen()) {
                sessao.getAsyncRemote().sendText(json);
            }
        }
    }
}
