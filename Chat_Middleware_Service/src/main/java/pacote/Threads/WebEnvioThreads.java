package pacote.Threads;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JOptionPane;
import pacote.Util;

public class WebEnvioThreads implements Runnable {
    private HttpServer emissor;
    private ExecutorService threads;
    private Util utils;
    private volatile boolean statusServidor = false;
    
    public WebEnvioThreads(){
        this.utils = new Util();
    }
    
    @Override
    public void run() {
        try{
            // Item 2: Virtual Threads, uma por pedido HTTP.
            // Cada pedido do GlassFish é curto e passa quase todo o tempo esperando a rede;
            // Virtual Threads são baratas de criar e liberam a thread do sistema enquanto esperam.
            threads = Executors.newVirtualThreadPerTaskExecutor();
            // Item 3: HTTPS (HTTP dentro do TLS) no lugar do HTTP
            emissor = Util.criarServidorHttps(utils.getPortaEnvioWeb());
            emissor.setExecutor(threads);
            emissor.createContext("/mensagens", conexao -> {
                try(conexao){
                    // Item 2: a conversa vai em JSON {"tipo":"CONVERSA","mensagens":[...]}
                    byte[] msgs = Util.lerMensagensDesktop().getBytes("UTF-8");
                    conexao.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                    conexao.sendResponseHeaders(200, msgs.length);
                    conexao.getResponseBody().write(msgs);
                } catch(Exception error){
                    System.out.println("WebEnvioThreads::run: Error " + error.getMessage());
                    Util.registrarErro("web", conexao.getRemoteAddress().getAddress(), "WebEnvioThreads:run", error);
                }
            });
            emissor.start();
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("WebEnvioThreads::run: Error " + error.getMessage());
                Util.registrarErro("web", "WebEnvioThreads:run", error);
                JOptionPane.showMessageDialog(null, "WebEnvioThreads::run: Error " + error.getMessage());
            }
        }
    }
    
    public void fecharServidor(){
        this.statusServidor = true;
        if(this.emissor != null) this.emissor.stop(0);
        if(this.threads != null) this.threads.shutdown();
    }
}