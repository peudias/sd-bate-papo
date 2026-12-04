package pacote.Threads;

import com.google.gson.JsonObject;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;
import javax.swing.JOptionPane;
import pacote.Util;

// Item 5: Serviço Publicidade. De tempos em tempos envia, por multicast UDP, qual propaganda os clientes devem mostrar.
// Multicast: UM pacote enviado para um endereço de grupo (230.0.0.10:6690) chega ao mesmo tempo em todos os
// clientes que entraram no grupo; é isso que deixa a troca da propaganda sincronizada.
// O aviso é um JSON pequeno: {"tipo":"PUBLICIDADE","arquivo":"propaganda2.png","middleware":"A"}
// Os clientes baixam o arquivo por HTTP na pasta /publicidade do servidor web (GlassFish).
public class PublicidadeThreads implements Runnable {
    private volatile boolean statusServidor = false;
    private MulticastSocket emissor;
    private int proxima = 0;

    @Override
    public void run() {
        try{
            this.emissor = new MulticastSocket();
            this.emissor.setTimeToLive(4); // quantos roteadores o pacote pode atravessar (na rede local basta 1)
            InetAddress grupo = InetAddress.getByName(Util.grupoMulticast);
            while(!this.statusServidor){
                // Item 7: o reserva (B) só envia quando o principal (A) não responde,
                // para os clientes não receberem dois avisos diferentes
                if(Util.nomeMiddleware.equals("A") || !Util.parceiroNoAr()){
                    String arquivo = Util.PROPAGANDAS[this.proxima];
                    this.proxima = (this.proxima + 1) % Util.PROPAGANDAS.length;

                    JsonObject aviso = new JsonObject();
                    aviso.addProperty("tipo", "PUBLICIDADE");
                    aviso.addProperty("arquivo", arquivo);
                    aviso.addProperty("middleware", Util.nomeMiddleware);
                    byte[] dados = Util.gson.toJson(aviso).getBytes(StandardCharsets.UTF_8);

                    this.emissor.send(new DatagramPacket(dados, dados.length, grupo, Util.portaMulticast));
                    System.out.println("PublicidadeThreads: enviado " + arquivo);
                }
                Thread.sleep(Util.intervaloPublicidade * 1000L);
            }
        } catch(Exception error){
            if(!this.statusServidor){
                System.out.println("PublicidadeThreads::run: Error " + error.getMessage());
                Util.registrarErro("publicidade", "PublicidadeThreads:run", error);
                JOptionPane.showMessageDialog(null, "PublicidadeThreads::run: Error " + error.getMessage());
            }
        }
    }

    public void fecharServidor(){
        this.statusServidor = true;
        if(this.emissor != null) this.emissor.close();
    }
}
