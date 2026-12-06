@echo off
REM Item 7: abre o Middleware A (principal) sem o NetBeans, com dois cliques.
REM Entra primeiro na pasta deste arquivo (a pasta do projeto), porque a pasta
REM logs usa caminho relativo a ela.
REM Configuracao (troque os IPs para rodar em rede):
REM   NOME      A = principal
REM   PORTA     porta base; o A usa 6661..6667
REM   BANCO_IP  computador do MySQL do A (Item 1)
REM   BANCO     banco do A
REM   PARCEIRO  o middleware B, no formato ip:portaBase (para onde as mensagens sao replicadas)
REM             Teste no mesmo PC: localhost:6671   |   Gravacao: IP-DO-PC-DO-B:6661
set NOME=A
set PORTA=6661
set BANCO_IP=localhost
set BANCO=chat_sd
set PARCEIRO=192.168.2.136:6661
cd /d "%~dp0"
title Middleware %NOME%
java -jar target\Chat_Middeware_Service-1.0-SNAPSHOT.jar %NOME% %PORTA% %BANCO_IP% %BANCO% %PARCEIRO%
REM Mantem a janela aberta se o Middleware fechar, para ler a mensagem de erro.
pause
