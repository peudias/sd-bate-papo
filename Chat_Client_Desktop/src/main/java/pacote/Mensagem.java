package pacote;

// Item 2: uma mensagem do bate-papo. É o objeto que vira JSON (serialização)
// e que volta a ser objeto quando o JSON chega (desserialização), usando o Gson.
// Os nomes dos atributos são os nomes dos campos no JSON:
// {"tipo":"MENSAGEM","id":"...","remetente":"pedro","destinatario":"TODOS","conteudo":"oi",
//  "modo":"fala","cor":"blue","avatar":"AvatarHomem.png","figurinha":null,"origem":"desktop","dataHora":"..."}
// Mantém um formato padronizado de mensagem entre os
// clientes Desktop, Web e Python, facilitando a
// comunicação entre as diferentes implementações.
public class Mensagem {
    private String tipo;          // operação: MENSAGEM
    private String id;            // UUID criado pelo cliente; evita gravar a mesma mensagem duas vezes
    private String remetente;     // nickname de quem enviou
    private String destinatario;  // TODOS (sala única)
    private String conteudo;      // só o texto digitado, sem HTML
    private String modo;          // fala, grita, sussurra, xinga ou diz
    private String cor;           // cor do nickname
    private String avatar;        // arquivo do avatar
    private String figurinha;     // arquivo da figurinha/GIF, ou null
    private String origem;        // identifica o cliente de origem: desktop, web ou python
    private String dataHora;      // quando o middleware recebeu; preenchido pelo middleware

    public String getTipo(){
        return this.tipo;
    }

    public void setTipo(String tipo){
        this.tipo = tipo;
    }

    public String getId(){
        return this.id;
    }

    // Preserva o identificador original da mensagem para
    // auxiliar no controle de duplicidade durante o processamento.

    public void setId(String id){
        this.id = id;
    }

    public String getRemetente(){
        return this.remetente;
    }

    public void setRemetente(String remetente){
        this.remetente = remetente;
    }

    public String getDestinatario(){
        return this.destinatario;
    }

    public void setDestinatario(String destinatario){
        this.destinatario = destinatario;
    }

    public String getConteudo(){
        return this.conteudo;
    }

    public void setConteudo(String conteudo){
        this.conteudo = conteudo;
    }

    public String getModo(){
        return this.modo;
    }

    public void setModo(String modo){
        this.modo = modo;
    }

    public String getCor(){
        return this.cor;
    }

    public void setCor(String cor){
        this.cor = cor;
    }

    public String getAvatar(){
        return this.avatar;
    }

    public void setAvatar(String avatar){
        this.avatar = avatar;
    }

    public String getFigurinha(){
        return this.figurinha;
    }

    public void setFigurinha(String figurinha){
        this.figurinha = figurinha;
    }

    public String getOrigem(){
        return this.origem;
    }

    public void setOrigem(String origem){
        this.origem = origem;
    }

    public String getDataHora(){
        return this.dataHora;
    }

    public void setDataHora(String dataHora){
        this.dataHora = dataHora;
    }
}
