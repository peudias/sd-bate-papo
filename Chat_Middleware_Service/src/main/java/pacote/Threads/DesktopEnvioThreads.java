package pacote.Threads;

import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import javax.swing.JOptionPane;
import pacote.Util;

public class DesktopEnvioThreads implements Runnable {
    private ServerSocket emissor;
    private Socket client;
    private Util utils;
    private volatile boolean statusServidor = false;

      
    public DesktopEnvioThreads(){
        this.utils = new Util();
    }
    
    @Override
    public void run() {
        try{
            // Item 3: ServerSocket com TLS; o ObjectOutputStream passa a escrever dentro do canal cifrado
            emissor = Util.criarServerSocketTLS(utils.getPortaEnvioDesktop());
            while(!this.statusServidor){ // melhorar performance - quando chega uma msg, servidor grava no disco;
                client = emissor.accept(); //acabou de gravar no disco? precisa disponibilizar as msg, mas nao quero acessar o disco de armazenamento a cada iteração. apenas quando chegar uma msg nova. estrutura de dados na memoria ram do middleware. gravou no disco, atualizou, a memoria ram atualiza e toda hora que alguem for buscar mensagem, pega da memoria ram.
                Socket conexao = client;
                // Item 2: Virtual Threads, uma por pedido HTTP.
                // Cada pedido do GlassFish é curto e passa quase todo o tempo esperando a rede;
                // Virtual Threads são baratas de criar e liberam a thread do sistema enquanto esperam.
                Thread.ofVirtual().start(() -> {
                    try(conexao){
                        String msgs = Util.lerMensagensDesktop();
                        ObjectOutputStream output = new ObjectOutputStream(conexao.getOutputStream());
                        // Item 2: a conversa vai em JSON. writeObject em vez de writeUTF,
                        // porque o writeUTF só aceita até 64 KB e a conversa em JSON passa disso
                        output.writeObject(msgs);
                        output.close();
                    } catch (Exception error){
                        System.out.println("DesktopEnvioThreads::Run: Error " + error.getMessage());
                        Util.registrarErro("desktop", conexao.getInetAddress(), "DesktopEnvioThreads:run", error);
                    }
                });
            }
            emissor.close();
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("DesktopEnvioThreads::run: Error " + error.getMessage());
                Util.registrarErro("desktop", "DesktopEnvioThreads:run", error);
                JOptionPane.showMessageDialog(null, "DesktopEnvioThreads::run: Error " + error.getMessage());
            }
        }
    }
        
    public void fecharServidor(){
        this.statusServidor = true;
        try{
            if(this.client != null && !this.client.isClosed()) this.client.close();
            if(this.emissor != null && !this.emissor.isClosed()) this.emissor.close();
        } catch(Exception error){}
        }
}
