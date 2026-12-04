package pacote.Threads;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import javax.swing.JOptionPane;
import pacote.Util;

public class DesktopRecepcaoThreads implements Runnable {
    private Util utils;
    private volatile boolean statusServidor = false;
    private ServerSocket receptor;
    private Socket client;
    
    public DesktopRecepcaoThreads(){
        this.utils = new Util();
    }

    @Override
    public void run() {
        try{
            // Item 3: ServerSocket com TLS; o ObjectInputStream passa a ler de dentro do canal cifrado
            this.receptor = Util.criarServerSocketTLS(utils.getPortaRecepcaoDesktop());
            while(!this.statusServidor){
                this.client = receptor.accept();
                Socket conexao = this.client;
                // Item 2: Virtual Threads, uma por pedido HTTP.
                // Cada pedido do GlassFish é curto e passa quase todo o tempo esperando a rede;
                // Virtual Threads são baratas de criar e liberam a thread do sistema enquanto esperam.
                Thread.ofVirtual().start(() -> {
                    try(conexao){
                        ObjectInputStream reader = new ObjectInputStream(conexao.getInputStream());
                        String json = reader.readUTF();
                        // Item 3: mostra no console que a mensagem chegou por TLS
                        Util.mostrarTLS("desktop", conexao.getInetAddress(), ((javax.net.ssl.SSLSocket) conexao).getSession());
                        String resposta;
                        try {
                            // Item 1: grava no banco de dados (antes era no RepositorioDesktop.txt)
                            // Item 2: a mensagem chega em JSON e a resposta volta em JSON
                            resposta = Util.receberMensagem(json, "desktop");
                        } catch(Exception error){
                            responderCliente(conexao, Util.gerarResposta("ERRO", null));
                            throw error;
                        }
                        responderCliente(conexao, resposta);
                        reader.close();
                    } catch(Exception error){
                        if(!this.statusServidor){
                            System.out.println("DesktopRecepcaoThreads::run: Error " + error.getMessage());
                            Util.registrarErro("desktop", conexao.getInetAddress(), "DesktopRecepcaoThreads:run", error);
                            JOptionPane.showMessageDialog(null, "DesktopRecepcaoThreads::run: Error " + error.getMessage());
                        }
                    }
                });
            }
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("DesktopRecepcaoThreads::run: Error " + error.getMessage());
                Util.registrarErro("desktop", "DesktopRecepcaoThreads:run", error);
                JOptionPane.showMessageDialog(null, "DesktopRecepcaoThreads::run: Error " + error.getMessage());
            }
        }
    }
    
    private void responderCliente(Socket conexao, String resposta){
        try{
            ObjectOutputStream output = new ObjectOutputStream(conexao.getOutputStream());
            output.writeUTF(resposta);
            output.flush();
        } catch(Exception error){
            System.out.println("DesktopRecepcaoThreads::responderCliente: Error " + error.getMessage());
            Util.registrarErro("desktop", conexao.getInetAddress(), "DesktopRecepcaoThreads:responderCliente", error);
        }
    }
    
    public void fecharServidor(){
        this.statusServidor = true;
        try{
            if(this.client != null && !this.client.isClosed()){
                this.client.close();
            }
            if(this.receptor != null && !this.receptor.isClosed()){
                this.receptor.close();
            }
        } catch(Exception error){
            if(this.statusServidor){
                System.out.println("DesktopRecepcaoThreads::fecharServidor: Error " + error.getMessage());
                Util.registrarErro("desktop", "DesktopRecepcaoThreads:fecharServidor", error);
                JOptionPane.showMessageDialog(null, "DesktopRecepcaoThreads::fecharServidor: Error " + error.getMessage());
            }
        }
    }
    
}
