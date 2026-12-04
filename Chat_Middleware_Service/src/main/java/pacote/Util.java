package pacote;

import pacote.Threads.DesktopRecepcaoThreads;
import pacote.Threads.DesktopEnvioThreads;
import pacote.Threads.WebRecepcaoThreads;
import pacote.Threads.WebEnvioThreads;
import pacote.Threads.LogRecepcaoThreads;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.io.File;
import java.io.FileWriter;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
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
   
   // Item 2: a RAM guarda objetos Mensagem (antes guardava o HTML de cada mensagem)
   public static final ArrayList<Mensagem> mensagensDesktop = new ArrayList<Mensagem>();

   // Item 2: o Gson faz a conversão objeto <-> JSON
   public static final Gson gson = new Gson();
   private static final DateTimeFormatter formatoDataHora = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");
   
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
   // Item 2: cada linha da tabela vira um objeto Mensagem
   public static void carregarMensagensDesktop() throws Exception {
       Connection conexao = conectarBanco();
       PreparedStatement pstm = conexao.prepareStatement(
           "select id, remetente, destinatario, conteudo, modo, cor, avatar, figurinha, origem, data_hora from mensagens order by data_hora");
       ResultSet rs = pstm.executeQuery();
       synchronized(mensagensDesktop){
           mensagensDesktop.clear();
           while(rs.next()){
               Mensagem mensagem = new Mensagem();
               mensagem.setTipo("MENSAGEM");
               mensagem.setId(rs.getString("id"));
               mensagem.setRemetente(rs.getString("remetente"));
               mensagem.setDestinatario(rs.getString("destinatario"));
               mensagem.setConteudo(rs.getString("conteudo"));
               mensagem.setModo(rs.getString("modo"));
               mensagem.setCor(rs.getString("cor"));
               mensagem.setAvatar(rs.getString("avatar"));
               mensagem.setFigurinha(rs.getString("figurinha"));
               mensagem.setOrigem(rs.getString("origem"));
               mensagem.setDataHora(rs.getTimestamp("data_hora").toLocalDateTime().format(formatoDataHora));
               mensagensDesktop.add(mensagem);
           }
       }
       rs.close();
       pstm.close();
       conexao.close();
   }

   // Item 2: processa o JSON de uma mensagem que chegou de um cliente e devolve o JSON da resposta.
   // 1) desserializa o texto JSON em objeto Mensagem (Gson)
   // 2) confere os campos obrigatórios
   // 3) completa o que é responsabilidade do middleware: origem e data/hora
   // 4) grava no banco e na RAM
   // Se algo falhar, a exceção sobe e a thread responde ERRO ao cliente.
   public static String receberMensagem(String json, String origem) throws Exception {
       Mensagem mensagem = gson.fromJson(json, Mensagem.class);
       if(mensagem == null || !"MENSAGEM".equals(mensagem.getTipo())
               || mensagem.getId() == null || mensagem.getRemetente() == null){
           throw new IllegalArgumentException("JSON de mensagem inválido: " + json);
       }
       if(mensagem.getConteudo() == null) mensagem.setConteudo("");
       if(mensagem.getModo() == null) mensagem.setModo("fala");
       if(mensagem.getDestinatario() == null) mensagem.setDestinatario("TODOS");
       mensagem.setOrigem(origem);
       mensagem.setDataHora(LocalDateTime.now().format(formatoDataHora));
       gravarMensagem(mensagem);
       return gerarResposta("OK", mensagem.getId());
   }

   // Item 1: grava a mensagem nova no banco e depois na RAM (antes gravava no txt).
   // Se o banco falhar, a exceção sobe e o cliente recebe ERRO, como acontecia com o txt.
   // O synchronized mantém a mesma ordem no banco e na RAM.
   // Item 2: o "insert ignore" não grava de novo uma mensagem com id repetido
   // (ex.: o cliente reenviou); nesse caso ela também não é repetida na RAM.
   public static void gravarMensagem(Mensagem mensagem) throws Exception {
       synchronized(mensagensDesktop){
           Connection conexao = conectarBanco();
           PreparedStatement pstm = conexao.prepareStatement(
               "insert ignore into mensagens(id, remetente, destinatario, conteudo, modo, cor, avatar, figurinha, origem, data_hora) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
           pstm.setString(1, mensagem.getId());
           pstm.setString(2, mensagem.getRemetente());
           pstm.setString(3, mensagem.getDestinatario());
           pstm.setString(4, mensagem.getConteudo());
           pstm.setString(5, mensagem.getModo());
           pstm.setString(6, mensagem.getCor());
           pstm.setString(7, mensagem.getAvatar());
           pstm.setString(8, mensagem.getFigurinha());
           pstm.setString(9, mensagem.getOrigem());
           pstm.setTimestamp(10, Timestamp.valueOf(LocalDateTime.parse(mensagem.getDataHora(), formatoDataHora)));
           int gravadas = pstm.executeUpdate();
           pstm.close();
           conexao.close();
           if(gravadas == 1){
               mensagensDesktop.add(mensagem);
           }
       }
   }

   // Item 2: serializa a conversa inteira no JSON {"tipo":"CONVERSA","mensagens":[...]}
   // que o middleware entrega aos clientes (antes entregava os HTMLs concatenados)
   public static String lerMensagensDesktop(){
       JsonObject conversa = new JsonObject();
       conversa.addProperty("tipo", "CONVERSA");
       synchronized(mensagensDesktop){
           conversa.add("mensagens", gson.toJsonTree(mensagensDesktop));
       }
       return gson.toJson(conversa);
   }

   // Item 2: JSON da resposta a uma mensagem recebida: {"tipo":"RESPOSTA","status":"OK","id":"..."}
   // (antes a resposta era o texto "OK" ou "ERRO")
   public static String gerarResposta(String status, String id){
       JsonObject resposta = new JsonObject();
       resposta.addProperty("tipo", "RESPOSTA");
       resposta.addProperty("status", status);
       resposta.addProperty("id", id);
       return gson.toJson(resposta);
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
