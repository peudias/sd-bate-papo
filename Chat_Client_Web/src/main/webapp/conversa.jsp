<%-- 
    Document   : conversa
    Created on : Oct 15, 2026, 7:48:05 AM
    Author     : phpdi
--%>

<%@page import="java.net.HttpURLConnection"%>
<%@page import="java.net.URI"%>
<%@page import="com.google.gson.Gson"%>
<%@page import="com.google.gson.JsonObject"%>
<%@page import="com.google.gson.JsonParser"%>
<%@page import="com.mycompany.chat_client_web.Mensagem"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@include file="/WEB-INF/enviarErro.jspf"%>
<%@include file="/WEB-INF/servidores.jspf"%>
<%!
    // Item 2: o conteúdo agora é texto puro; trocar < > & ' " impede que alguém
    // digite HTML no chat e altere a tela dos outros
    private String escaparHtml(String texto){
        if(texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("'", "&#39;").replace("\"", "&quot;");
    }
%>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta http-equiv="refresh" content="5;conversa.jsp">
        <title>JSP Page</title>
    </head>
    <body>
        <%
            try{
                // Item 7: busca no middleware em uso (A ou B), com troca automática se ele cair
                HttpURLConnection conexao = abrirConexao(2, "/mensagens", "GET");
                String json = new String(conexao.getInputStream().readAllBytes(), "UTF-8");
                conexao.disconnect();

                // Item 2: a conversa chega em JSON {"tipo":"CONVERSA","mensagens":[...]}.
                // Desserialização: texto JSON -> objetos Mensagem; depois monta o HTML de cada uma.
                JsonObject conversa = JsonParser.parseString(json).getAsJsonObject();
                Mensagem[] mensagens = new Gson().fromJson(conversa.get("mensagens"), Mensagem[].class);
                // Item 7: mostra qual middleware está atendendo
                out.print("<p style='color:gray; font-size:small'>conectado ao middleware " + nomeServidorAtual() + "</p>");
                for(Mensagem m : mensagens){
                    String texto = m.getConteudo();
                    out.print("<img src=\"/figurinhas/" + escaparHtml(m.getAvatar()) + "\" width=\"30\" height=\"30\">");
                    out.print("<font size=\"+1\" color=\"" + escaparHtml(m.getCor()) + "\"><b>" + escaparHtml(m.getRemetente()) + "</b></font>");
                    if(m.getModo().equals("grita")){
                        out.print(" <b>grita:</b> <font size=\"+2\">" + escaparHtml(texto.toUpperCase()) + "</font>");
                    } else if(m.getModo().equals("sussurra")){
                        out.print(" <font size=\"-1\"><i>sussurra:</i> " + escaparHtml(texto.toLowerCase()) + "</font>");
                    } else if(m.getModo().equals("xinga")){
                        out.print(" <font color=\"red\"><b><u>xinga: " + escaparHtml(texto.toUpperCase()) + "</u></b></font>");
                    } else if(m.getModo().equals("fala")){
                        out.print(" fala: " + escaparHtml(texto));
                    } else {
                        out.print(" diz: " + escaparHtml(texto));
                    }
                    if(m.getFigurinha() != null){
                        out.print("<img src=\"/figurinhas/" + escaparHtml(m.getFigurinha()) + "\" width=\"30\" height=\"30\">");
                    }
                    out.print("<br>");
                }
                session.removeAttribute("erroConversa");
            } catch(Exception error){
                out.print("<h2 style='color:red'>Servidor em manutenção... aguarde.</h2>");
                // Logs: registra só a primeira falha, porque a página recarrega a cada 5 segundos
                if(session.getAttribute("erroConversa") == null){
                    session.setAttribute("erroConversa", "sim");
                    enviarErro(request, "conversa.jsp:buscarMensagens", error);
                }
            }
        %>
    </body>
</html>
