package pacote.Threads;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.swing.JOptionPane;
import pacote.Util;

// Item 4: Serviço Terceiro, para o cliente em outra linguagem (Python).
// Socket TCP puro (porta base + 6: 6667 no A, 6677 no B). Não usa ObjectInputStream/ObjectOutputStream,
// porque esse formato é próprio do Java; aqui trafega só texto UTF-8, que qualquer linguagem entende.
// Protocolo: cada conexão leva UMA linha de JSON e recebe UMA linha de JSON de volta.
//   {"tipo":"BUSCAR"}          -> {"tipo":"CONVERSA","mensagens":[...]}
//   {"tipo":"MENSAGEM",...}    -> {"tipo":"RESPOSTA","status":"OK","id":"..."}
public class TerceiroThreads implements Runnable {
    private Util utils;
    private volatile boolean statusServidor = false;
    private ServerSocket receptor;
    private Socket client;

    public TerceiroThreads(){
        this.utils = new Util();
    }

    @Override
    public void run() {
        try{
            // Item 3: ServerSocket com TLS; o Python conecta com o módulo ssl e o JSON trafega cifrado
            this.receptor = Util.criarServerSocketTLS(utils.getPortaTerceiro());
            while(!this.statusServidor){
                this.client = receptor.accept();
                Socket conexao = this.client;
                // Uma Virtual Thread por conexão, como nos outros serviços
                Thread.ofVirtual().start(() -> {
                    try(conexao){
                        conexao.setSoTimeout(5000);
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conexao.getInputStream(), StandardCharsets.UTF_8));
                        String json = reader.readLine();
                        String resposta;
                        try{
                            // lê só o campo "tipo" para saber o que o cliente quer
                            String tipo = com.google.gson.JsonParser.parseString(json).getAsJsonObject().get("tipo").getAsString();
                            if(tipo.equals("BUSCAR")){
                                // pedido da conversa: mesmo JSON CONVERSA do item 2
                                resposta = Util.lerMensagensDesktop();
                            } else {
                                // mensagem nova: mesmo caminho dos outros clientes (banco + replicação)
                                Util.mostrarTLS("python", conexao.getInetAddress(), ((javax.net.ssl.SSLSocket) conexao).getSession()); // Item 3
                                resposta = Util.receberMensagem(json, "python");
                            }
                        } catch(Exception error){
                            responderCliente(conexao, Util.gerarResposta("ERRO", null));
                            throw error;
                        }
                        responderCliente(conexao, resposta);
                    } catch(Exception error){
                        if(!this.statusServidor){
                            System.out.println("TerceiroThreads::run: Error " + error.getMessage());
                            Util.registrarErro("terceiro", conexao.getInetAddress(), "TerceiroThreads:run", error);
                        }
                    }
                });
            }
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("TerceiroThreads::run: Error " + error.getMessage());
                Util.registrarErro("terceiro", "TerceiroThreads:run", error);
                JOptionPane.showMessageDialog(null, "TerceiroThreads::run: Error " + error.getMessage());
            }
        }
    }

    // Responde uma linha de JSON em UTF-8 (o "\n" marca o fim da mensagem)
    private void responderCliente(Socket conexao, String resposta){
        try{
            OutputStream output = conexao.getOutputStream();
            output.write((resposta + "\n").getBytes(StandardCharsets.UTF_8));
            output.flush();
        } catch(Exception error){
            System.out.println("TerceiroThreads::responderCliente: Error " + error.getMessage());
            Util.registrarErro("terceiro", conexao.getInetAddress(), "TerceiroThreads:responderCliente", error);
        }
    }

    public void fecharServidor(){
        this.statusServidor = true;
        try{
            if(this.receptor != null) this.receptor.close();
        } catch(Exception error){
            System.out.println("TerceiroThreads::fecharServidor: Error " + error.getMessage());
        }
    }
}
