package pacote;

import javax.swing.JOptionPane;
import pacote.Threads.ReplicacaoThreads;

public class Run {
    static MenuService menuServidor;

    public static void main(String[] args){
        // Item 7: configuração passada no java -jar (ver iniciar-middleware-A.bat e iniciar-middleware-B.bat):
        //   args[0] = nome deste middleware (A ou B)
        //   args[1] = porta base (A: 6661, B: 6671)
        //   args[2] = IP do servidor do banco (Item 1)
        //   args[3] = nome do banco (A: chat_sd, B: chat_sd_b)
        //   args[4] = o outro middleware, no formato ip:portaBase (opcional)
        // Sem argumentos, funciona como antes: middleware A, portas 6661..6667, banco local, sem replicação.
        if(args.length >= 4){
            Util.nomeMiddleware = args[0];
            Util.definirPortas(Integer.parseInt(args[1]));
            Util.servidorBanco = args[2];
            Util.nomeBanco = args[3];
        }
        if(args.length >= 5){
            Util.parceiro = args[4];
        }
        System.out.println("Middleware " + Util.nomeMiddleware + " | banco " + Util.nomeBanco + "@" + Util.servidorBanco
                + " | parceiro " + Util.parceiro);
        // Item 3: carrega a chave e o certificado do TLS logo ao ligar; sem eles nenhum serviço funciona
        try{
            Util.getContextoTLS();
            System.out.println("TLS: certificado carregado (certificados/middleware.p12)");
        } catch(Exception error){
            System.out.println("Run::main: certificados do TLS não encontrados: " + error.getMessage());
            JOptionPane.showMessageDialog(null, "Certificados do TLS não encontrados.\nRode certificados\\gerar_certificados.bat e abra o middleware de novo.");
            System.exit(1);
        }
        try{
            // Item 7: antes de carregar a conversa, busca no parceiro o que este banco ainda não tem
            Util.sincronizarComParceiro();
            Util.carregarMensagensDesktop();
        } catch(Exception error){
            System.out.println("Run::main: Error " + error.getMessage());
            Util.registrarErro("internal", "Run:main", error);
            JOptionPane.showMessageDialog(null, "Run::main: Error " + error.getMessage());
            System.exit(1);
        }
        // Item 7: o serviço de replicação liga sozinho, para o parceiro sempre conseguir mandar as mensagens
        Util.threadReplicacaoThreads = new ReplicacaoThreads();
        new Thread(Util.threadReplicacaoThreads).start();
        menuServidor = new MenuService();
    }
}
