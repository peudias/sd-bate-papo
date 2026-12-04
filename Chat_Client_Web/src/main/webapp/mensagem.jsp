<%-- 
    Document   : mensagem
    Created on : Oct 15, 2026, 7:48:11 AM
    Author     : phpdi
--%>

<%@page import="java.net.HttpURLConnection"%>
<%@page import="java.net.URI"%>
<%@page import="java.util.UUID"%>
<%@page import="com.google.gson.Gson"%>
<%@page import="com.google.gson.JsonObject"%>
<%@page import="com.google.gson.JsonParser"%>
<%@page import="com.mycompany.chat_client_web.Mensagem"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@include file="/WEB-INF/enviarErro.jspf"%>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>JSP Page</title>
    </head>
    <body>
        <% // Scriptlet
            if(request.getParameter("btnEnviar") != null){
                // Item 2: em vez de montar um HTML pronto, monta um objeto Mensagem só com os dados
                // e o envia em JSON. A formatação é feita na hora de exibir (conversa.jsp).
                Mensagem mensagem = new Mensagem();
                mensagem.setTipo("MENSAGEM");
                mensagem.setId(UUID.randomUUID().toString());
                mensagem.setRemetente((String) session.getAttribute("nickname"));
                mensagem.setDestinatario("TODOS");
                mensagem.setConteudo(request.getParameter("txtMsg"));
                mensagem.setModo("diz");
                mensagem.setCor((String) session.getAttribute("cor"));
                mensagem.setAvatar((String) session.getAttribute("avatar"));
                if(!request.getParameter("cbEmoji").isEmpty()){
                    // o combo traz o caminho (/figurinhas/coracao.png); no JSON vai só o nome do arquivo
                    mensagem.setFigurinha(request.getParameter("cbEmoji").replace("/figurinhas/", ""));
                }
                mensagem.setOrigem("web");

                // Serialização: objeto Mensagem -> texto JSON
                String json = new Gson().toJson(mensagem);

                try{
                    HttpURLConnection conexao = (HttpURLConnection) URI.create("http://127.0.0.1:6664/mensagens").toURL().openConnection();
                    conexao.setReadTimeout(3000);
                    conexao.setRequestMethod("POST");
                    conexao.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    conexao.setDoOutput(true);
                    conexao.getOutputStream().write(json.getBytes("UTF-8"));
                    int status = conexao.getResponseCode();
                    String statusResposta = "ERRO";
                    if(status == 200){
                        // Desserialização da resposta {"tipo":"RESPOSTA","status":"OK","id":"..."}
                        JsonObject resposta = JsonParser.parseString(new String(conexao.getInputStream().readAllBytes(), "UTF-8")).getAsJsonObject();
                        statusResposta = resposta.get("status").getAsString();
                    }
                    conexao.disconnect();
                    if(!statusResposta.equals("OK")){
                        out.print("<p style='color:red'>A mensagem não foi gravada no servidor. Tente enviar novamente.</p>");
                    }
                } catch(Exception error){
                    out.print("<p style='color:red'>Servidor em manutenção... aguarde.</p>");
                    enviarErro(request, "mensagem.jsp:enviarMensagem", error);
                }
            }
        %>
        <form name="frmMsg" method="post" actions="mensagem.jsp">
            <label for="txtMsg">Mensagem:</label>
            <input type="text" name ="txtMsg" size="220" maxlength="200">
            <label for="cbEmoji">Emoji:</label>
            <select name="cbEmoji">
                <option value="">Selecione</option>
                <option value="/figurinhas/coracao.png">Coração</option>
                <option value="/figurinhas/beijo.png">Beijo</option>
                <option value="/figurinhas/dinheiro.png">Dinheiro</option>
            </select>
            <input type="submit" name="btnEnviar" value="Enviar">
        </form>
    </body>
</html>
