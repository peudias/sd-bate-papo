package pacote.Threads;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JOptionPane;
import pacote.Util;

public class WebRecepcaoThreads implements Runnable {
    private Util utils;
    private volatile boolean statusServidor = false;
    private HttpServer receptor;
    private ExecutorService threads;
    
    public WebRecepcaoThreads(){
        this.utils = new Util();
    }

    @Override
    public void run() {
        try{
            // Item 2: Virtual Threads, uma por pedido HTTP.
            // Cada pedido do GlassFish é curto e passa quase todo o tempo esperando a rede;
            // Virtual Threads são baratas de criar e liberam a thread do sistema enquanto esperam.
            this.threads = Executors.newVirtualThreadPerTaskExecutor();
            // Item 3: HTTPS (HTTP dentro do TLS) no lugar do HTTP
            this.receptor = Util.criarServidorHttps(utils.getPortaRecepcaoWeb());
            this.receptor.setExecutor(this.threads);
            this.receptor.createContext("/mensagens", conexao -> {
                try(conexao){
                    if(!conexao.getRequestMethod().equals("POST")){
                        responderCliente(conexao, 405);
                        return;
                    }
                    String json = new String(conexao.getRequestBody().readAllBytes(), "UTF-8");
                    // Item 3: mostra no console que a mensagem chegou por TLS
                    Util.mostrarTLS("web", conexao.getRemoteAddress().getAddress(), ((com.sun.net.httpserver.HttpsExchange) conexao).getSSLSession());
                    String resposta;
                    try{
                        // Item 1: grava no banco de dados (antes era no RepositorioDesktop.txt)
                        // Item 2: a mensagem chega em JSON e a resposta volta em JSON
                        resposta = Util.receberMensagem(json, "web");
                    } catch(Exception error){
                        responderCliente(conexao, 500, Util.gerarResposta("ERRO", null));
                        throw error;
                    }
                    responderCliente(conexao, 200, resposta);
                } catch(Exception error){
                    if(!this.statusServidor){
                        System.out.println("WebRecepcaoThreads::run: Error " + error.getMessage());
                        Util.registrarErro("web", conexao.getRemoteAddress().getAddress(), "WebRecepcaoThreads:run", error);
                        JOptionPane.showMessageDialog(null, "WebRecepcaoThreads::run: Error " + error.getMessage());
                    }
                }
            });
            this.receptor.start();
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("WebRecepcaoThreads::run: Error " + error.getMessage());
                Util.registrarErro("web", "WebRecepcaoThreads:run", error);
                JOptionPane.showMessageDialog(null, "WebRecepcaoThreads::run: Error " + error.getMessage());
            }
        }
    }
    
    private void responderCliente(HttpExchange conexao, int status){
        try{
            conexao.sendResponseHeaders(status, -1);
        } catch(Exception error){
            System.out.println("WebRecepcaoThreads::responderCliente: Error " + error.getMessage());
            Util.registrarErro("web", conexao.getRemoteAddress().getAddress(), "WebRecepcaoThreads:responderCliente", error);
        }
    }

    // Item 2: responde com o JSON {"tipo":"RESPOSTA","status":...} no corpo
    private void responderCliente(HttpExchange conexao, int status, String json){
        try{
            byte[] corpo = json.getBytes("UTF-8");
            conexao.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            conexao.sendResponseHeaders(status, corpo.length);
            conexao.getResponseBody().write(corpo);
        } catch(Exception error){
            System.out.println("WebRecepcaoThreads::responderCliente: Error " + error.getMessage());
            Util.registrarErro("web", conexao.getRemoteAddress().getAddress(), "WebRecepcaoThreads:responderCliente", error);
        }
    }
    
    public void fecharServidor(){
        this.statusServidor = true;
        if(this.receptor != null) this.receptor.stop(0);
        if(this.threads != null) this.threads.shutdown();
    }
}