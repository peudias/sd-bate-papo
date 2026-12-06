@echo off
REM Item 4: abre o cliente Python sem IDE, com dois cliques (pode abrir mais de uma vez).
REM Precisa do Python 3 instalado (o Tkinter ja vem junto).
REM Item 7: o cliente conhece os dois middlewares (ip:portaBase); usa o A e, se ele cair, passa para o B.
REM   Teste no mesmo PC:  A = localhost:6661   B = localhost:6671
REM   Gravacao em rede:   A = IP-DO-PC-DO-A:6661   B = IP-DO-PC-DO-B:6661 (ou a porta que o B usar)
REM Tambem da para passar pelo terminal: iniciar-python.bat 192.168.2.140:6661 192.168.2.50:6661
set SERVIDOR_A=192.168.2.140:6661
set SERVIDOR_B=192.168.2.136:6661
if not "%~1"=="" set SERVIDOR_A=%~1
if not "%~2"=="" set SERVIDOR_B=%~2
cd /d "%~dp0"
python cliente_chat.py %SERVIDOR_A% %SERVIDOR_B%
REM Mantem a janela aberta se o cliente fechar com erro, para ler a mensagem.
pause
