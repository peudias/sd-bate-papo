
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
    public static String urlLogs = "http://localhost:6665/logs/desktop";
    // Item 5: grupo multicast onde o middleware avisa a propaganda da vez, e a pasta das imagens no GlassFish
    public static String grupoMulticast = "230.0.0.10";
    public static int portaMulticast = 6690;
    public static String urlPublicidade = "http://localhost:8080/publicidade/";
    // Item 2: o Gson faz a conversão objeto <-> JSON
    public static final com.google.gson.Gson gson = new com.google.gson.Gson();

    // Item 7: failover automático. Abre o socket no middleware que está em uso;
    // se ele não responder, tenta o outro e passa a usar esse.
    // deslocamento: 0 = buscar a conversa (antes 6661), 1 = enviar mensagem (antes 6662)
    public static java.net.Socket conectar(int deslocamento) throws Exception {
        Exception ultimoErro = null;
        for (int tentativa = 0; tentativa < servidores.length; tentativa++) {
            int indice = (servidorAtual + tentativa) % servidores.length;
            String ip = servidores[indice].split(":")[0];
            int porta = Integer.parseInt(servidores[indice].split(":")[1]) + deslocamento;
            try {
                java.net.Socket client = new java.net.Socket();
                client.connect(new java.net.InetSocketAddress(ip, porta), 2000);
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
                java.net.HttpURLConnection conexao = (java.net.HttpURLConnection) java.net.URI.create(urlLogs).toURL().openConnection();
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
