@echo off
REM Item 6: abre o Middleware sem o NetBeans, com dois cliques.
REM Entra primeiro na pasta deste arquivo (a pasta do projeto), porque a pasta
REM logs usa caminho relativo a ela.
REM Item 1: para usar um banco em outro computador, passe o IP do servidor MySQL:
REM   iniciar-middleware.bat 192.168.0.20
cd /d "%~dp0"
java -jar target\Chat_Middeware_Service-1.0-SNAPSHOT.jar %1
REM Mantem a janela aberta se o Middleware fechar, para ler a mensagem de erro.
pause
