package pacote.Threads;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JOptionPane;
import pacote.Util;

// Item 7: serviço de replicação entre os middlewares A e B (porta base + 5: 6666 no A, 6676 no B).
// Mesmo molde do WebRecepcaoThreads, com HTTP e JSON:
//   POST /replicacao -> o outro middleware manda uma mensagem nova; ela é gravada no banco deste
//   GET  /replicacao -> devolve a conversa inteira, usada na sincronização quando o parceiro liga
public class ReplicacaoThreads implements Runnable {
    private Util utils;
    private volatile boolean statusServidor = false;
    private HttpServer receptor;
    private ExecutorService threads;

    public ReplicacaoThreads(){
        this.utils = new Util();
    }

    @Override
    public void run() {
        try{
            this.threads = Executors.newVirtualThreadPerTaskExecutor();
            // Item 3: HTTPS; a replicação entre os middlewares também é cifrada
            this.receptor = Util.criarServidorHttps(utils.getPortaReplicacao());
            this.receptor.setExecutor(this.threads);
            this.receptor.createContext("/replicacao", conexao -> {
                try(conexao){
                    if(conexao.getRequestMethod().equals("GET")){
                        // sincronização: entrega a conversa no mesmo JSON CONVERSA do item 2
                        responderCliente(conexao, 200, Util.lerMensagensDesktop());
                        return;
                    }
                    String json = new String(conexao.getRequestBody().readAllBytes(), "UTF-8");
                    Util.mostrarTLS("replicacao", conexao.getRemoteAddress().getAddress(), ((com.sun.net.httpserver.HttpsExchange) conexao).getSSLSession()); // Item 3
                    String resposta;
                    try{
                        resposta = Util.receberReplica(json);
                    } catch(Exception error){
                        responderCliente(conexao, 500, Util.gerarResposta("ERRO", null));
                        throw error;
                    }
                    responderCliente(conexao, 200, resposta);
                } catch(Exception error){
                    if(!this.statusServidor){
                        System.out.println("ReplicacaoThreads::run: Error " + error.getMessage());
                        Util.registrarErro("replicacao", conexao.getRemoteAddress().getAddress(), "ReplicacaoThreads:run", error);
                    }
                }
            });
            this.receptor.start();
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("ReplicacaoThreads::run: Error " + error.getMessage());
                Util.registrarErro("replicacao", "ReplicacaoThreads:run", error);
                JOptionPane.showMessageDialog(null, "ReplicacaoThreads::run: Error " + error.getMessage());
            }
        }
    }

    private void responderCliente(HttpExchange conexao, int status, String json){
        try{
            byte[] corpo = json.getBytes("UTF-8");
            conexao.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            conexao.sendResponseHeaders(status, corpo.length);
            conexao.getResponseBody().write(corpo);
        } catch(Exception error){
            System.out.println("ReplicacaoThreads::responderCliente: Error " + error.getMessage());
            Util.registrarErro("replicacao", conexao.getRemoteAddress().getAddress(), "ReplicacaoThreads:responderCliente", error);
        }
    }

    public void fecharServidor(){
        this.statusServidor = true;
        if(this.receptor != null) this.receptor.stop(0);
        if(this.threads != null) this.threads.shutdown();
    }
}
