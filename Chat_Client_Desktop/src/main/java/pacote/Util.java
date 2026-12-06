
package pacote;

public class Util {
    public static String nickname = "";    
    public static String cor = "";    
    public static String avatar = "";
    // Item 7: o cliente conhece os dois middlewares, no formato ip:portaBase.
    // [0] = A (principal), [1] = B (reserva); trocados pelos argumentos do java -jar
    public static String[] servidores = {"localhost:6661", "localhost:6671"};
    public static final String[] NOMES_SERVIDORES = {"A", "B"};
    // qual dos dois está sendo usado agora (começa pelo principal)
    public static volatile int servidorAtual = 0;
    public static String urlFigurinhas = "http://localhost:8080/figurinhas/";
    public static String urlLogs = "https://localhost:6665/logs/desktop"; // Item 3: HTTPS
    // Item 5: grupo multicast onde o middleware avisa a propaganda da vez, e a pasta das imagens no GlassFish
    public static String grupoMulticast = "230.0.0.10";
    public static int portaMulticast = 6690;
    public static String urlPublicidade = "http://localhost:8080/publicidade/";
    // Item 2: o Gson faz a conversão objeto <-> JSON
    public static final com.google.gson.Gson gson = new com.google.gson.Gson();

    // Item 3: criptografia com TLS. O cliente só conversa com o middleware que apresentar o certificado
    // guardado no confianca.p12 (gerado pelo certificados/gerar_certificados.bat). Assim a conversa
    // trafega cifrada (AES-GCM) e ninguém consegue se passar pelo middleware.
    private static String pastaCertificados = "../certificados/";
    private static final String SENHA_CERTIFICADOS = "sdchat2026";
    private static javax.net.ssl.SSLContext contextoTLS;

    // Reutiliza o contexto TLS nas próximas conexões,
    // evitando carregar o certificado a cada nova solicitação.
    // O synchronized evita inicializações simultâneas.
    
    public static synchronized javax.net.ssl.SSLContext getContextoTLS() throws Exception {
        if (contextoTLS == null) {
            java.security.KeyStore confianca = java.security.KeyStore.getInstance("PKCS12");
            try (java.io.FileInputStream arquivo = new java.io.FileInputStream(pastaCertificados + "confianca.p12")) {
                confianca.load(arquivo, SENHA_CERTIFICADOS.toCharArray());
            }
            javax.net.ssl.TrustManagerFactory gerenteConfianca = javax.net.ssl.TrustManagerFactory.getInstance(
                    javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());
            gerenteConfianca.init(confianca);
            contextoTLS = javax.net.ssl.SSLContext.getInstance("TLS");
            contextoTLS.init(null, gerenteConfianca.getTrustManagers(), null);
        }
        return contextoTLS;
    }

    // Item 7: failover automático. Abre o socket no middleware que está em uso;
    // se ele não responder, tenta o outro e passa a usar esse.
    // deslocamento: 0 = buscar a conversa (antes 6661), 1 = enviar mensagem (antes 6662)
    public static java.net.Socket conectar(int deslocamento) throws Exception {
        Exception ultimoErro = null;
        for (int tentativa = 0; tentativa < servidores.length; tentativa++) {
            // Prioriza o middleware atual e tenta o outro
            // caso ocorra alguma falha na conexão.
            int indice = (servidorAtual + tentativa) % servidores.length;
            String ip = servidores[indice].split(":")[0];
            int porta = Integer.parseInt(servidores[indice].split(":")[1]) + deslocamento;
            try {
                // Item 3: socket TLS no lugar do new Socket()
                javax.net.ssl.SSLSocket client = (javax.net.ssl.SSLSocket) getContextoTLS().getSocketFactory().createSocket();
                // confere se o IP em que conectou está no certificado (como o navegador faz no HTTPS)
                javax.net.ssl.SSLParameters parametros = client.getSSLParameters();
                parametros.setEndpointIdentificationAlgorithm("HTTPS");
                client.setSSLParameters(parametros);
                // Limita o tempo de conexão e leitura para evitar
                // esperas prolongadas quando o middleware fica indisponível.
                client.connect(new java.net.InetSocketAddress(ip, porta), 2000);
                client.setSoTimeout(3000);
                client.startHandshake(); // handshake: confere o certificado e combina a chave da sessão
                // Atualiza o middleware ativo somente após estabelecer
                // uma conexão segura e concluir o handshake.
                if (indice != servidorAtual) {
                    System.out.println("Util::conectar: middleware " + NOMES_SERVIDORES[servidorAtual]
                            + " indisponível, usando o middleware " + NOMES_SERVIDORES[indice]);
                    servidorAtual = indice;
                }
                return client;
            } catch (Exception error) {
                ultimoErro = error;
            }
        }
        throw ultimoErro;
    }

    // Envia a exceção ao coletor em outra thread, para não travar a tela.
    // Uma falha aqui só é mostrada no console: o erro do log não pode derrubar o chat.
    public static void enviarErro(String classeMetodo, Exception erro) {
        Thread.startVirtualThread(() -> {
            try {
                java.net.InetAddress maquina = java.net.InetAddress.getLocalHost();
                String registro = maquina.getHostName() + " | " + maquina.getHostAddress() + " | " + classeMetodo + " | " + erro;
                javax.net.ssl.HttpsURLConnection conexao = (javax.net.ssl.HttpsURLConnection) java.net.URI.create(urlLogs).toURL().openConnection();
                conexao.setSSLSocketFactory(getContextoTLS().getSocketFactory()); // Item 3
                conexao.setConnectTimeout(2000);
                conexao.setReadTimeout(2000);
                conexao.setRequestMethod("POST");
                conexao.setDoOutput(true);
                conexao.getOutputStream().write(registro.getBytes("UTF-8"));
                conexao.getResponseCode();
                conexao.disconnect();
            } catch (Exception error) {
                System.out.println("Util::enviarErro: Error " + error.getMessage());
            }
        });
    }
}
