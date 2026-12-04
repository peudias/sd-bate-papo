package com.mycompany.chat_client_web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;

// Item 5: gateway de publicidade do cliente Web.
// O navegador não consegue receber multicast UDP. Então o servidor web (GlassFish), que é Java,
// entra no grupo multicast no lugar dele e repassa cada aviso aos navegadores por WebSocket.
//   middleware --(multicast 230.0.0.10:6690)--> este gateway --(WebSocket)--> publicidade.jsp nos navegadores
// O @WebListener faz o GlassFish chamar contextInitialized quando a aplicação é publicada (deploy).
@WebListener
public class PublicidadeGateway implements ServletContextListener {

    private static final String GRUPO_MULTICAST = "230.0.0.10";
    private static final int PORTA_MULTICAST = 6690;

    private volatile boolean ativo = true;
    private MulticastSocket receptor;

    @Override
    public void contextInitialized(ServletContextEvent evento) {
        Thread.ofVirtual().start(() -> {
            try {
                this.receptor = new MulticastSocket(PORTA_MULTICAST);
                InetAddress grupo = InetAddress.getByName(GRUPO_MULTICAST);
                this.receptor.joinGroup(new InetSocketAddress(grupo, PORTA_MULTICAST), null);
                byte[] buffer = new byte[1024];
                while (this.ativo) {
                    DatagramPacket pacote = new DatagramPacket(buffer, buffer.length);
                    this.receptor.receive(pacote); // fica parado aqui até chegar um aviso
                    String json = new String(pacote.getData(), 0, pacote.getLength(), StandardCharsets.UTF_8);
                    PublicidadeWebSocket.enviarATodos(json);
                }
            } catch (Exception error) {
                if (this.ativo) {
                    System.out.println("PublicidadeGateway: Error " + error.getMessage());
                }
            }
        });
    }

    @Override
    public void contextDestroyed(ServletContextEvent evento) {
        // ao remover a aplicação (undeploy), sai do grupo e libera a porta
        this.ativo = false;
        if (this.receptor != null) {
            this.receptor.close();
        }
    }
}
