@echo off
REM Item 7: abre o Middleware B (reserva) sem o NetBeans, com dois cliques.
REM Entra primeiro na pasta deste arquivo (a pasta do projeto), porque a pasta
REM logs usa caminho relativo a ela.
REM Configuracao (troque os IPs para rodar em rede):
REM   NOME      B = reserva
REM   PORTA     porta base. Teste no mesmo PC do A: 6671 (6671..6677, para nao bater com o A)
REM             Gravacao, com o B em outro computador: pode voltar a ser 6661
REM   BANCO_IP  computador do MySQL do B (Banco B, criado com banco\criar_banco_b.sql)
REM   BANCO     banco do B
REM   PARCEIRO  o middleware A, no formato ip:portaBase
REM             Teste no mesmo PC: localhost:6661   |   Gravacao: IP-DO-PC-DO-A:6661
set NOME=B
set PORTA=6661
set BANCO_IP=localhost
set BANCO=chat_sd_b
set PARCEIRO=192.168.2.140:6661
cd /d "%~dp0"
title Middleware %NOME%
java -jar target\Chat_Middeware_Service-1.0-SNAPSHOT.jar %NOME% %PORTA% %BANCO_IP% %BANCO% %PARCEIRO%
REM Mantem a janela aberta se o Middleware fechar, para ler a mensagem de erro.
pause
