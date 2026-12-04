package pacote;

import pacote.Threads.DesktopRecepcaoThreads;
import pacote.Threads.DesktopEnvioThreads;
import pacote.Threads.WebRecepcaoThreads;
import pacote.Threads.WebEnvioThreads;
import pacote.Threads.LogRecepcaoThreads;
import pacote.Threads.ReplicacaoThreads;
import pacote.Threads.TerceiroThreads;
import pacote.Threads.PublicidadeThreads;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.io.File;
import java.io.FileWriter;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.io.FileInputStream;
import java.security.KeyStore;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManagerFactory;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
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
   private static int portaReplicacao = 6666;
   private static int portaTerceiro = 6667;

   private static String pathLogs = "logs/";

   // Item 1: banco de dados no lugar do RepositorioDesktop.txt.
   // O servidor do banco é trocado pelo argumento do java -jar, para rodar em rede
   public static String servidorBanco = "localhost";
   // Item 7: cada middleware tem o seu banco (A: chat_sd, B: chat_sd_b)
   public static String nomeBanco = "chat_sd";
   private static String usuarioBanco = "chat";
   private static String senhaBanco = "chat123";

   // Item 7: nome deste middleware (A = principal, B = reserva) e endereço do outro middleware
   // no formato ip:portaBase (ex.: 192.168.2.140:6671). Sem parceiro, não há replicação.
   public static String nomeMiddleware = "A";
   public static String parceiro = null;
   public static ReplicacaoThreads threadReplicacaoThreads;
   public static TerceiroThreads threadTerceiroThreads;
   public static PublicidadeThreads threadPublicidadeThreads;

   // Item 5: publicidade por multicast. Endereço do grupo (faixa 224.0.0.0 a 239.255.255.255) e porta UDP,
   // iguais para A e B, porque os clientes escutam um grupo só.
   public static String grupoMulticast = "230.0.0.10";
   public static int portaMulticast = 6690;
   // de quantos em quantos segundos a propaganda muda
   public static int intervaloPublicidade = 10;
   // arquivos da pasta /publicidade do GlassFish, mostrados nesta ordem
   public static final String[] PROPAGANDAS = {"propaganda5.gif", "propaganda2.png", "propaganda3.png", "propaganda4.png"};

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

   public int getPortaReplicacao(){
       return this.portaReplicacao;
   }

   public int getPortaTerceiro(){
       return this.portaTerceiro;
   }

   // Item 7: todas as portas são contadas a partir da porta base, na mesma ordem de antes.
   // A usa 6661..6667 e B usa 6671..6677; assim os dois podem rodar até no mesmo computador.
   public static void definirPortas(int portaBase){
       portaEnvioDesktop = portaBase;
       portaRecepcaoDesktop = portaBase + 1;
       portaEnvioWeb = portaBase + 2;
       portaRecepcaoWeb = portaBase + 3;
       portaRecepcaoLog = portaBase + 4;
       portaReplicacao = portaBase + 5;
       portaTerceiro = portaBase + 6;   // Item 4
   }

   // Item 3: criptografia com TLS (o mesmo protocolo do HTTPS).
   // O TLS cifra o canal inteiro: tudo o que passa pelo socket (o JSON das mensagens) vira bytes ilegíveis na rede.
   // No começo de cada conexão acontece o "handshake": o middleware mostra o seu certificado, o cliente confere
   // se confia nele, e os dois combinam uma chave de sessão nova. Daí em diante tudo é cifrado com AES-GCM.
   // Arquivos gerados pelo certificados/gerar_certificados.bat:
   //   middleware.p12 = chave privada + certificado (só os middlewares têm)
   //   confianca.p12  = certificado público (para o middleware conferir o parceiro na replicação)
   private static String pastaCertificados = "../certificados/";
   private static final String SENHA_CERTIFICADOS = "sdchat2026";
   private static SSLContext contextoTLS;

   public static synchronized SSLContext getContextoTLS() throws Exception {
       if(contextoTLS == null){
           char[] senha = SENHA_CERTIFICADOS.toCharArray();
           // chave privada + certificado: usados para provar aos clientes que este é o middleware de verdade
           KeyStore chaves = KeyStore.getInstance("PKCS12");
           try(FileInputStream arquivo = new FileInputStream(pastaCertificados + "middleware.p12")){
               chaves.load(arquivo, senha);
           }
           KeyManagerFactory gerenteChaves = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
           gerenteChaves.init(chaves, senha);
           // certificado em que este middleware confia, quando ele é o cliente (replicação com o parceiro)
           KeyStore confianca = KeyStore.getInstance("PKCS12");
           try(FileInputStream arquivo = new FileInputStream(pastaCertificados + "confianca.p12")){
               confianca.load(arquivo, senha);
           }
           TrustManagerFactory gerenteConfianca = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
           gerenteConfianca.init(confianca);
           contextoTLS = SSLContext.getInstance("TLS");
           contextoTLS.init(gerenteChaves.getKeyManagers(), gerenteConfianca.getTrustManagers(), null);
       }
       return contextoTLS;
   }

   // Item 3: ServerSocket com TLS, no lugar do new ServerSocket() (serviços Desktop e Terceiro)
   public static ServerSocket criarServerSocketTLS(int porta) throws Exception {
       ServerSocket servidor = getContextoTLS().getServerSocketFactory().createServerSocket();
       servidor.setReuseAddress(true);
       servidor.bind(new InetSocketAddress(porta));
       return servidor;
   }

   // Item 3: servidor HTTPS, no lugar do HttpServer.create() (serviços Web, Logs e Replicação)
   public static HttpsServer criarServidorHttps(int porta) throws Exception {
       HttpsServer servidor = HttpsServer.create(new InetSocketAddress(porta), 0);
       servidor.setHttpsConfigurator(new HttpsConfigurator(getContextoTLS()));
       return servidor;
   }

   // Item 3: mostra no console a versão do TLS e o conjunto de algoritmos combinados no handshake
   // (ex.: TLSv1.3 TLS_AES_256_GCM_SHA384 = AES de 256 bits no modo GCM, com SHA-384)
   public static void mostrarTLS(String servico, InetAddress cliente, SSLSession sessao){
       System.out.println("TLS " + servico + " " + cliente.getHostAddress() + ": "
               + sessao.getProtocol() + " " + sessao.getCipherSuite());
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
       return DriverManager.getConnection("jdbc:mysql://" + servidorBanco + ":3306/" + nomeBanco, usuarioBanco, senhaBanco);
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
       // Item 7: repassa ao middleware reserva ANTES de responder OK ao cliente;
       // assim, a mensagem confirmada ao usuário já está nos dois bancos
       replicarMensagem(mensagem);
       return gerarResposta("OK", mensagem.getId());
   }

   // Item 7: mensagem que chegou do outro middleware (replicação).
   // Já vem completa (id, origem, data/hora), então só é gravada.
   // Não é repassada de novo, senão A e B ficariam mandando a mesma mensagem um para o outro.
   public static String receberReplica(String json) throws Exception {
       Mensagem mensagem = gson.fromJson(json, Mensagem.class);
       if(mensagem == null || mensagem.getId() == null || mensagem.getDataHora() == null){
           throw new IllegalArgumentException("JSON de réplica inválido: " + json);
       }
       gravarMensagem(mensagem);
       return gerarResposta("OK", mensagem.getId());
   }

   // Item 7: endereço do serviço de replicação do parceiro (porta base + 5)
   private static String urlReplicacaoParceiro(){
       String ip = parceiro.split(":")[0];
       int portaBase = Integer.parseInt(parceiro.split(":")[1]);
       return "https://" + ip + ":" + (portaBase + 5) + "/replicacao"; // Item 3: HTTPS
   }

   // Item 7: replicação contínua. Envia a mensagem em JSON ao outro middleware, que grava no banco dele.
   // Se o parceiro estiver fora do ar, o chat continua: só registra o erro no log.
   // O id da mensagem e o "insert ignore" impedem duplicação se ela chegar mais de uma vez.
   public static void replicarMensagem(Mensagem mensagem){
       if(parceiro == null) return;
       try{
           HttpsURLConnection conexao = (HttpsURLConnection) URI.create(urlReplicacaoParceiro()).toURL().openConnection();
           // Item 3: a replicação entre A e B também é cifrada; o certificado do parceiro é conferido
           conexao.setSSLSocketFactory(getContextoTLS().getSocketFactory());
           conexao.setConnectTimeout(1000);
           conexao.setReadTimeout(3000);
           conexao.setRequestMethod("POST");
           conexao.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
           conexao.setDoOutput(true);
           conexao.getOutputStream().write(gson.toJson(mensagem).getBytes("UTF-8"));
           int status = conexao.getResponseCode();
           conexao.disconnect();
           if(status != 200){
               throw new Exception("parceiro respondeu HTTP " + status);
           }
       } catch(Exception error){
           System.out.println("Util::replicarMensagem: parceiro " + parceiro + " indisponível: " + error.getMessage());
           registrarErro("replicacao", "Util:replicarMensagem", error);
       }
   }

   // Item 7 / Item 5: testa se o outro middleware está no ar (abre e fecha uma conexão no serviço de replicação)
   public static boolean parceiroNoAr(){
       if(parceiro == null) return false;
       try(java.net.Socket teste = new java.net.Socket()){
           String ip = parceiro.split(":")[0];
           int portaBase = Integer.parseInt(parceiro.split(":")[1]);
           teste.connect(new java.net.InetSocketAddress(ip, portaBase + 5), 1000);
           return true;
       } catch(Exception error){
           return false;
       }
   }

   // Item 7: sincronização ao ligar. Busca a conversa inteira do parceiro e grava o que faltar.
   // Serve para o B que liga depois do A e para o A que volta depois de ter caído.
   // Se o parceiro estiver desligado, segue só com o próprio banco.
   public static void sincronizarComParceiro(){
       if(parceiro == null) return;
       try{
           HttpsURLConnection conexao = (HttpsURLConnection) URI.create(urlReplicacaoParceiro()).toURL().openConnection();
           // Item 3: a replicação entre A e B também é cifrada; o certificado do parceiro é conferido
           conexao.setSSLSocketFactory(getContextoTLS().getSocketFactory());
           conexao.setConnectTimeout(1000);
           conexao.setReadTimeout(5000);
           String json = new String(conexao.getInputStream().readAllBytes(), "UTF-8");
           conexao.disconnect();
           JsonObject conversa = JsonParser.parseString(json).getAsJsonObject();
           Mensagem[] mensagens = gson.fromJson(conversa.get("mensagens"), Mensagem[].class);
           for(Mensagem m : mensagens){
               gravarMensagem(m);
           }
           System.out.println("Util::sincronizarComParceiro: " + mensagens.length + " mensagens conferidas com " + parceiro);
       } catch(Exception error){
           System.out.println("Util::sincronizarComParceiro: parceiro " + parceiro + " indisponível: " + error.getMessage());
       }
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
