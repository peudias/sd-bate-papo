package pacote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.event.KeyEvent;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.UUID;
import javax.swing.JOptionPane;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;

public class frmChat extends javax.swing.JFrame {

    public String msg = "";
    private static final Object[][] EMOJIS = {
        {":-)", 0x1F600}, {";-)", 0x1F609}, {"x-x", 0x1F635}, {":-(", 0x1F627},
        {";-;", 0x1F62D}, {"<3", 0x2764}, {"$$", 0x1F4B0}, {":*", 0x1F618},
        {":D", 0x1F601}, {":P", 0x1F61B}, {"B-)", 0x1F60E}, {":o", 0x1F62E}
    };
    private javax.swing.JPopupMenu popupEmojis = new javax.swing.JPopupMenu();
    private static final String[] FIGURINHAS = {"coracao.png", "dinheiro.png", "beijo.png"};
    private static final String[] GIFS = {"funny.gif", "sonic-thumbs-up.gif", "danca.gif"};
    private String figurinhaSelecionada = null;
    private javax.swing.JLabel lblPublicidade = new javax.swing.JLabel(); // Item 5
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(frmChat.class.getName());

    /**
     * Creates new form frmChat
     */
    public frmChat() {
        initComponents();
        montarPopupEmojis();
        montarEspacoPublicidade();
        Thread.startVirtualThread(this::receberPublicidade);
        Thread.startVirtualThread(() -> {
            String ultimoConteudo = null;
            boolean erroEnviado = false;
            while (true) {
                try {
                    // Socket client = new Socket("200.128.141.103", 6661);
                    // Item 7: conecta no middleware em uso (A ou B), com troca automática se ele cair
                    Socket client = Util.conectar(0);
                    client.setSoTimeout(3000);
                    ObjectInputStream input = new ObjectInputStream(client.getInputStream());
                    // Item 2: a conversa chega em JSON. readObject em vez de readUTF,
                    // porque o readUTF só aceita até 64 KB e a conversa em JSON passa disso
                    String msgs = (String) input.readObject();
                    input.close();
                    client.close();
                    erroEnviado = false;
                    // Item 7: mostra no título qual middleware está atendendo
                    String titulo = "Chat - conectado ao middleware " + Util.NOMES_SERVIDORES[Util.servidorAtual];
                    javax.swing.SwingUtilities.invokeLater(() -> setTitle(titulo));
                    // Só redesenha quando algo mudou, evitando que a tela pisque
                    if (!msgs.equals(ultimoConteudo)) {
                        ultimoConteudo = msgs;
                        javax.swing.SwingUtilities.invokeLater(() -> {
                            try {
                                edtConversa.setText("");
                                HTMLEditorKit kit = (HTMLEditorKit) edtConversa.getEditorKit();
                                HTMLDocument doc = (HTMLDocument) edtConversa.getDocument();
                                kit.insertHTML(doc, doc.getLength(), montarHtml(msgs), 0, 0, null);
                            } catch (Exception ex) {
                                System.out.println("FrmChat::FrmChat: Error " + ex.getMessage());
                                Util.enviarErro("frmChat:frmChat", ex);
                            }
                        });
                    }
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException ex) {
                    }
                } catch (Exception error) {
                    System.out.println("FrmChat::FrmChat: Error " + error.getMessage());
                    // registra só a primeira falha, porque a consulta se repete a cada 2 segundos
                    if (!erroEnviado) {
                        erroEnviado = true;
                        Util.enviarErro("frmChat:frmChat", error);
                    }
                    ultimoConteudo = null;
                    javax.swing.SwingUtilities.invokeLater(()
                            -> edtConversa.setText("<h2 style='color:red'>Servidor em manutenção... aguarde.</h2>"));
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException ex) {
                    }
                    //JOptionPane.showMessageDialog(null, "FrmChat::FrmChat: Error " + error.getMessage());
                }
            }
        });
    }

    // Item 5: espaço da publicidade no topo da janela. A tela gerada pelo NetBeans fica intacta:
    // ela é colocada no centro de um painel novo, e a propaganda vai em cima.
    private void montarEspacoPublicidade() {
        lblPublicidade.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblPublicidade.setPreferredSize(new java.awt.Dimension(600, 84));
        lblPublicidade.setText("(aguardando publicidade)");
        javax.swing.JPanel tela = new javax.swing.JPanel(new java.awt.BorderLayout());
        tela.add(lblPublicidade, java.awt.BorderLayout.NORTH);
        tela.add(getContentPane(), java.awt.BorderLayout.CENTER);
        setContentPane(tela);
        pack();
    }

    // Item 5: entra no grupo multicast e espera os avisos do middleware.
    // Cada aviso {"tipo":"PUBLICIDADE","arquivo":"..."} diz qual imagem baixar por HTTP do GlassFish.
    private void receberPublicidade() {
        try (java.net.MulticastSocket receptor = new java.net.MulticastSocket(Util.portaMulticast)) {
            java.net.InetAddress grupo = java.net.InetAddress.getByName(Util.grupoMulticast);
            receptor.joinGroup(new java.net.InetSocketAddress(grupo, Util.portaMulticast), null);
            byte[] buffer = new byte[1024];
            while (true) {
                java.net.DatagramPacket pacote = new java.net.DatagramPacket(buffer, buffer.length);
                receptor.receive(pacote); // fica parado aqui até chegar um aviso
                String json = new String(pacote.getData(), 0, pacote.getLength(), "UTF-8");
                JsonObject aviso = JsonParser.parseString(json).getAsJsonObject();
                if (aviso.get("tipo").getAsString().equals("PUBLICIDADE")) {
                    String arquivo = aviso.get("arquivo").getAsString();
                    javax.swing.ImageIcon imagem = new javax.swing.ImageIcon(java.net.URI.create(Util.urlPublicidade + arquivo).toURL());
                    javax.swing.SwingUtilities.invokeLater(() -> {
                        lblPublicidade.setText(null);
                        lblPublicidade.setIcon(imagem);
                    });
                }
            }
        } catch (Exception error) {
            System.out.println("FrmChat::receberPublicidade: Error " + error.getMessage());
            Util.enviarErro("frmChat:receberPublicidade", error);
        }
    }

    // Item 2: recebe o JSON {"tipo":"CONVERSA","mensagens":[...]} do middleware,
    // desserializa cada mensagem em objeto e monta o HTML que aparece na tela.
    // As imagens (avatar e figurinhas) vêm da pasta /figurinhas do servidor Web.
    private String montarHtml(String json) {
        JsonObject conversa = JsonParser.parseString(json).getAsJsonObject();
        // Desserialização: texto JSON -> objetos Mensagem
        Mensagem[] mensagens = Util.gson.fromJson(conversa.get("mensagens"), Mensagem[].class);

        String html = "";
        for (Mensagem m : mensagens) {
            String texto = m.getConteudo();
            html += "<img src='" + Util.urlFigurinhas + escaparHtml(m.getAvatar()) + "' width='24px' height='24px'> ";
            html += "<font color='" + escaparHtml(m.getCor()) + "'><b>" + escaparHtml(m.getRemetente()) + " </b></font>";

            if (m.getModo().equals("fala")) {
                html += "fala: " + escaparHtml(texto);
            } else if (m.getModo().equals("grita")) {
                html += "<b>grita: </b> <font size='+2'>" + escaparHtml(texto.toUpperCase()) + "</font>";
            } else if (m.getModo().equals("sussurra")) {
                html += "<font size='-1'><i>sussura: </i>" + escaparHtml(texto.toLowerCase()) + "</font>";
            } else if (m.getModo().equals("xinga")) {
                html += "<font size='+1' color='red'><b><u>xinga: " + escaparHtml(texto.toUpperCase()) + "</u></b></font>";
            } else if (m.getModo().equals("diz")) {
                html += "diz: " + escaparHtml(texto);
            }

            if (m.getFigurinha() != null) {
                html += "<br><img src='" + Util.urlFigurinhas + escaparHtml(m.getFigurinha()) + "' width='64' height='64'>";
            }

            html += "<br>";
        }
        return html;
    }

    // Item 2: o conteúdo agora é texto puro; trocar < > & ' " impede que alguém
    // digite HTML no chat e altere a tela dos outros
    private String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("'", "&#39;").replace("\"", "&quot;");
    }
    
    // Etapa 3: as figurinhas saíram do .jar e agora são carregadas por URL do servidor Web.
    private java.net.URL urlFigurinha(String nome) {
        try {
            return java.net.URI.create(Util.urlFigurinhas + nome).toURL();
        } catch (Exception error) {
            System.out.println("FrmChat::urlFigurinha: Error " + error.getMessage());
            Util.enviarErro("frmChat:urlFigurinha", error);
            return null;
        }
    }
    
    private void montarPopupEmojis() {
        javax.swing.JPanel grade = new javax.swing.JPanel(new java.awt.GridLayout(0, 4, 2, 2));
        javax.swing.JPanel gradeFigurinhas = new javax.swing.JPanel(new java.awt.GridLayout(0, 3, 2, 2));
        javax.swing.JPanel gradeGifs = new javax.swing.JPanel(new java.awt.GridLayout(0, 3, 2, 2));
        javax.swing.JTabbedPane abas = new javax.swing.JTabbedPane();

        for (Object[] e : EMOJIS) {
            String codigo = (String) e[0];
            int cp = (int) e[1];

            javax.swing.JButton b = new javax.swing.JButton(new String(Character.toChars(cp)));
            b.setFont(new java.awt.Font("Segoe UI Emoji", java.awt.Font.PLAIN, 18));
            b.setMargin(new java.awt.Insets(2, 2, 2, 2));
            b.setFocusable(false);
            b.setToolTipText(codigo);

            b.addActionListener(ev -> {
                inputTxtMensagem.replaceSelection(codigo);
                popupEmojis.setVisible(false);
                inputTxtMensagem.requestFocus();
            });
            grade.add(b);
        }
        // popupEmojis.add(grade);
        abas.addTab("Emojis", grade);

        for (String nome : FIGURINHAS) {
            java.net.URL url = urlFigurinha(nome);
            java.awt.Image img = new javax.swing.ImageIcon(url).getImage().getScaledInstance(48, 48, java.awt.Image.SCALE_SMOOTH);
            javax.swing.JButton b = new javax.swing.JButton(new javax.swing.ImageIcon(img));
            b.setFocusable(false);
            b.setToolTipText(nome);

            b.addActionListener(ev -> {
                figurinhaSelecionada = nome;
                popupEmojis.setVisible(false);
                inputTxtMensagem.requestFocus();
            });
            gradeFigurinhas.add(b);
        }
        abas.addTab("Figurinhas", gradeFigurinhas);

        for (String nome : GIFS) {
            java.net.URL url = urlFigurinha(nome);
            java.awt.Image img = new javax.swing.ImageIcon(url).getImage().getScaledInstance(64, 64, java.awt.Image.SCALE_DEFAULT);
            javax.swing.JButton b = new javax.swing.JButton(new javax.swing.ImageIcon(img));
            b.setFocusable(false);
            b.setToolTipText(nome);

            b.addActionListener(ev -> {
                figurinhaSelecionada = nome;
                popupEmojis.setVisible(false);
                inputTxtMensagem.requestFocus();
            });
            gradeGifs.add(b);
        }
        abas.addTab("GIFs", gradeGifs);

        popupEmojis.add(abas);
    }

    // Item 2: em vez de montar um HTML pronto, monta um objeto Mensagem só com os dados
    // e o envia em JSON. A formatação (cores, tamanhos, imagens) é feita por cada cliente
    // na hora de exibir (ver montarHtml).
    public void gerarAndEnviarMsg() {
        // Os códigos de emoji digitados (:-) <3 ...) viram o próprio caractere do emoji
        String texto = this.inputTxtMensagem.getText();
        for (Object[] e : EMOJIS) {
            texto = texto.replace((String) e[0], new String(Character.toChars((int) e[1])));
        }

        Mensagem mensagem = new Mensagem();
        mensagem.setTipo("MENSAGEM");
        mensagem.setId(UUID.randomUUID().toString());
        mensagem.setRemetente(Util.nickname);
        mensagem.setDestinatario("TODOS");
        mensagem.setConteudo(texto);
        mensagem.setModo(selectModo.getSelectedItem().toString().toLowerCase()); // fala, grita, sussurra, xinga
        mensagem.setCor(Util.cor);
        mensagem.setAvatar(Util.avatar);
        mensagem.setFigurinha(figurinhaSelecionada);
        mensagem.setOrigem("desktop");

        // Serialização: objeto Mensagem -> texto JSON
        this.msg = Util.gson.toJson(mensagem);

        try {
            // Item 7: envia para o middleware em uso (A ou B), com troca automática se ele cair
            Socket client = Util.conectar(1);
            client.setSoTimeout(3000);

            ObjectOutputStream output = new ObjectOutputStream(client.getOutputStream());
            output.writeUTF(this.msg);
            output.flush();

            ObjectInputStream input = new ObjectInputStream(client.getInputStream());
            String json = input.readUTF();
            input.close();
            client.close();

            // Desserialização da resposta {"tipo":"RESPOSTA","status":"OK","id":"..."}
            JsonObject resposta = JsonParser.parseString(json).getAsJsonObject();
            if(resposta.get("status").getAsString().equals("OK")){
                inputTxtMensagem.setText("");
                selectModo.setSelectedIndex(0);
                // selectEmoji.setSelectedIndex(0);
                figurinhaSelecionada = null;
            } else {
                JOptionPane.showMessageDialog(null, "A mensagem não foi gravada no servidor. Tente enviar novamente.");
            }
            
        } catch (Exception e) {
            Util.enviarErro("frmChat:gerarAndEnviarMsg", e);
            JOptionPane.showMessageDialog(null, "FrmChat::gerarAndEnviarMsg(): Erro " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        scrConversa = new javax.swing.JScrollPane();
        edtConversa = new javax.swing.JEditorPane();
        lblMensagem = new javax.swing.JLabel();
        inputTxtMensagem = new javax.swing.JTextField();
        lblModo = new javax.swing.JLabel();
        selectModo = new javax.swing.JComboBox<>();
        lblEmoji = new javax.swing.JLabel();
        selectEmoji = new javax.swing.JComboBox<>();
        btnEnviar = new javax.swing.JButton();
        btnEmoji = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Chat");
        setName("fmrChat"); // NOI18N

        scrConversa.setName("scrConversa"); // NOI18N

        edtConversa.setContentType("text/html"); // NOI18N
        scrConversa.setViewportView(edtConversa);

        lblMensagem.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        lblMensagem.setText("Mensagem:");
        lblMensagem.setName("lblMensagem"); // NOI18N

        inputTxtMensagem.setName("inputTxtMensagem"); // NOI18N
        inputTxtMensagem.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                inputTxtMensagemKeyPressed(evt);
            }
        });

        lblModo.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        lblModo.setText("Modo:");
        lblModo.setName("lblModo"); // NOI18N

        selectModo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Fala", "Grita", "Sussurra", "Xinga" }));
        selectModo.setName("selectModo"); // NOI18N

        lblEmoji.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        lblEmoji.setText("Emoji:");
        lblEmoji.setName("lblEmoji"); // NOI18N

        selectEmoji.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Nenhum", "Coracao", "Dinheiro", "Beijo", " " }));
        selectEmoji.setName("selectEmoji"); // NOI18N

        btnEnviar.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        btnEnviar.setText("Enviar");
        btnEnviar.setName("btnEnviar"); // NOI18N
        btnEnviar.addActionListener(this::btnEnviarActionPerformed);

        btnEmoji.setText(":-)");
        btnEmoji.addActionListener(this::btnEmojiActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(scrConversa))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(17, 17, 17)
                        .addComponent(lblMensagem, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(inputTxtMensagem, javax.swing.GroupLayout.PREFERRED_SIZE, 276, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(lblModo)
                        .addGap(12, 12, 12)
                        .addComponent(selectModo, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(lblEmoji)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(selectEmoji, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnEmoji)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 47, Short.MAX_VALUE)
                                .addComponent(btnEnviar, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrConversa, javax.swing.GroupLayout.PREFERRED_SIZE, 322, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMensagem, javax.swing.GroupLayout.DEFAULT_SIZE, 40, Short.MAX_VALUE)
                    .addComponent(inputTxtMensagem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblModo)
                    .addComponent(selectModo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEmoji)
                    .addComponent(btnEnviar)
                    .addComponent(btnEmoji))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(selectEmoji, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnEnviarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEnviarActionPerformed
        this.gerarAndEnviarMsg();
    }//GEN-LAST:event_btnEnviarActionPerformed

    private void inputTxtMensagemKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_inputTxtMensagemKeyPressed
        if (evt.getKeyCode() == KeyEvent.VK_ENTER) {
            this.gerarAndEnviarMsg();
        }
    }//GEN-LAST:event_inputTxtMensagemKeyPressed

    private void btnEmojiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEmojiActionPerformed
        // TODO add your handling code here:
        popupEmojis.show(btnEmoji, 0, -popupEmojis.getPreferredSize().height);
    }//GEN-LAST:event_btnEmojiActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
            Util.enviarErro("frmChat:main", ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new frmChat().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnEmoji;
    private javax.swing.JButton btnEnviar;
    private javax.swing.JEditorPane edtConversa;
    private javax.swing.JTextField inputTxtMensagem;
    private javax.swing.JLabel lblEmoji;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblModo;
    private javax.swing.JScrollPane scrConversa;
    private javax.swing.JComboBox<String> selectEmoji;
    private javax.swing.JComboBox<String> selectModo;
    // End of variables declaration//GEN-END:variables
}
