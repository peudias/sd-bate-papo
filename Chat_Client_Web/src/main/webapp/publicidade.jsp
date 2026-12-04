<%-- Item 5: espaço da publicidade do cliente Web.
     A página abre um WebSocket com o gateway (PublicidadeWebSocket) e, a cada aviso
     {"tipo":"PUBLICIDADE","arquivo":"..."}, troca a imagem, que é baixada por HTTP da pasta /publicidade. --%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>Publicidade</title>
    </head>
    <body style="margin:0; text-align:center">
        <img id="banner" alt="(aguardando publicidade)" style="max-height:80px">
        <script>
            function conectar() {
                // mesmo servidor e aplicação desta página: ws://servidor:8080/Chat_Client_Web/publicidade
                // Item 3: se a página foi aberta por HTTPS (porta 8181 do GlassFish), usa WSS, o WebSocket com TLS
                var protocolo = (location.protocol === "https:") ? "wss://" : "ws://";
                var ws = new WebSocket(protocolo + location.host + "<%=request.getContextPath()%>/publicidade");
                ws.onmessage = function (evento) {
                    var aviso = JSON.parse(evento.data); // desserializa o JSON do aviso
                    if (aviso.tipo === "PUBLICIDADE") {
                        document.getElementById("banner").src = "/publicidade/" + aviso.arquivo;
                    }
                };
                // se a conexão cair (ex.: redeploy), tenta de novo em 3 segundos
                ws.onclose = function () {
                    setTimeout(conectar, 3000);
                };
            }
            conectar();
        </script>
    </body>
</html>
