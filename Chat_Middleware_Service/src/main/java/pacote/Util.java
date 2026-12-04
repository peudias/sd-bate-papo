package pacote;

import pacote.Threads.DesktopRecepcaoThreads;
import pacote.Threads.DesktopEnvioThreads;
import pacote.Threads.WebRecepcaoThreads;
import pacote.Threads.WebEnvioThreads;
import pacote.Threads.LogRecepcaoThreads;
import java.util.ArrayList;
import java.util.UUID;
import java.io.File;
import java.io.FileWriter;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Util {
   private static int portaEnvioDesktop = 6661;
   private static int portaRecepcaoDesktop = 6662;
   private static int portaEnvioWeb = 6663;
   private static int portaRecepcaoWeb = 6664;
   private static int portaRecepcaoLog = 6665;
   
   private static String pathLogs = "logs/";

   // Item 1: banco de dados no lugar do RepositorioDesktop.txt.
   // O servidor do banco é trocado pelo argumento do java -jar, para rodar em rede
   public static String servidorBanco = "localhost";
   private static String usuarioBanco = "chat";
   private static String senhaBanco = "chat123";
   
   public static DesktopRecepcaoThreads threadDesktopRecepcaoThreads;   
   public static DesktopEnvioThreads threadDesktopEnvioThreads;
   public static WebRecepcaoThreads threadWebRecepcaoThreads;   
   public static WebEnvioThreads threadWebEnvioThreads;
   public static LogRecepcaoThreads threadLogRecepcaoThreads;
   
   public static final ArrayList<String> mensagensDesktop = new ArrayList<String>();
   
   public Util(){}
           
   public int getPortaEnvioDesktop(){
       return this.portaEnvioDesktop;
   }
   
   public int getPortaRecepcaoDesktop(){
       return this.portaRecepcaoDesktop;
   }
   
   public int getPortaEnvioWeb() {
       return this.portaEnvioWeb;
   }
   
   public int getPortaRecepcaoWeb() {
       return this.portaRecepcaoWeb;
   }
   
   public int getPortaRecepcaoLog(){
       return this.portaRecepcaoLog;
   }

   public String getPathLogs(){
       return this.pathLogs;
   }
   
   // Item 5: erro do Middleware sem cliente envolvido (inicialização, porta ocupada, desligamento).
   // Repassa para o método sem cliente, que grava INTERNO/NÃO APLICÁVEL na identificação
   public static void registrarErro(String servico, String classeMetodo, Exception erro){
       registrarErro(servico, null, classeMetodo, erro);
   }
    
   
   // Item 1: conecta ao banco do bate-papo, como no exemplo-db da aula
   public static Connection conectarBanco() throws Exception {
       return DriverManager.getConnection("jdbc:mysql://" + servidorBanco + ":3306/chat_sd", usuarioBanco, senhaBanco);
   }

   // Item 1: ao iniciar, traz a conversa do banco para a RAM (antes vinha do txt)
   public static void carregarMensagensDesktop() throws Exception {
       Connection conexao = conectarBanco();
       PreparedStatement pstm = conexao.prepareStatement("select conteudo from mensagens order by data_hora");
       ResultSet rs = pstm.executeQuery();
       synchronized(mensagensDesktop){
           mensagensDesktop.clear();
           while(rs.next()){
               mensagensDesktop.add(rs.getString("conteudo"));
           }
       }
       rs.close();
       pstm.close();
       conexao.close();
   }

   // Item 1: grava a mensagem nova no banco e depois na RAM (antes gravava no txt).
   // Se o banco falhar, a exceção sobe e o cliente recebe ERRO, como acontecia com o txt.
   // O synchronized mantém a mesma ordem no banco e na RAM.
   public static void gravarMensagem(String origem, String mensagem) throws Exception {
       synchronized(mensagensDesktop){
           Connection conexao = conectarBanco();
           PreparedStatement pstm = conexao.prepareStatement("insert into mensagens(id, origem, conteudo) values (?, ?, ?)");
           pstm.setString(1, UUID.randomUUID().toString());
           pstm.setString(2, origem);
           pstm.setString(3, mensagem);
           pstm.executeUpdate();
           pstm.close();
           conexao.close();
           mensagensDesktop.add(mensagem);
       }
   }
   
   public static String lerMensagensDesktop(){
       StringBuilder msgs = new StringBuilder();
       synchronized(mensagensDesktop){
           for(String mensagem : mensagensDesktop){
               msgs.append(mensagem);
           }
       }
       return msgs.toString();
   }
   
    // Item 5: Registra um erro do próprio Middleware no arquivo do serviço onde ele aconteceu sem misturar outros serviços.
    // server_middleware_<serviço>_erros.log (desktop, web, internal ou qualquer serviço futuro)
    // Grava direto no arquivo, sem passar pelo coletor, para funcionar mesmo com o coletor desligado.
    // O synchronized impede que erros simultâneos se misturem no arquivo.
    public static synchronized void registrarErro(String servico, InetAddress cliente, String classeMetodo, Exception erro){
        try{
            // Identifica o cliente causador quando houver; senão, indica INTERNO/NÃO APLICÁVEL
            String identificacao = "INTERNO/NÃO APLICÁVEL";
            String ip = "NÃO APLICÁVEL";
            if(cliente != null){
                identificacao = cliente.getHostName();
                ip = cliente.getHostAddress();
            }
            String dataHora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            String registro = dataHora + " | " + servico.toUpperCase() + " | " + identificacao + " | " + ip + " | " +  classeMetodo + " | " + erro;
            
            // Uma gravação por vez, para erros simultâneos de várias threads não se misturarem
            synchronized(Util.class){
                new File(pathLogs).mkdirs();
                // o true acrescenta no fim do arquivo, preservando o histórico
                try(FileWriter fwriter = new FileWriter(pathLogs + "server_middleware_" + servico + "_errors.log", true)){
                    fwriter.write(registro.replaceAll("[\\r\\n]+", " "));
                fwriter.write(System.lineSeparator());
                fwriter.write(System.lineSeparator());
                }
            }
        } catch(Exception error){
            System.out.println("Util::registrarErro: Error " + error.getMessage());
        }
    }
}    
