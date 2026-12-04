@echo off
REM Item 3: gera as chaves e o certificado do TLS com o keytool (vem junto com o JDK).
REM Rodar UMA vez, antes de compilar o cliente Web e de abrir os programas:
REM   gerar_certificados.bat                          (teste no mesmo PC: so localhost)
REM   gerar_certificados.bat 192.168.0.10 192.168.0.11 (gravacao: IPs dos PCs do middleware A e do B)
REM Depois copie a pasta certificados inteira para os outros PCs do grupo.
REM
REM Arquivos gerados nesta pasta:
REM   middleware.p12  chave PRIVADA + certificado. Fica so com os middlewares A e B. Nunca vai para o GitHub.
REM   confianca.p12   so o certificado PUBLICO, para os clientes Java (desktop e GlassFish) confiarem no middleware
REM   middleware.pem  o mesmo certificado publico, no formato que o Python le
set SENHA=sdchat2026
cd /d "%~dp0"

REM acha o keytool: primeiro no JAVA_HOME, senao em qualquer JDK de C:\Program Files\Java
set KEYTOOL=
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\keytool.exe" set KEYTOOL=%JAVA_HOME%\bin\keytool.exe
if not defined KEYTOOL for /d %%J in ("C:\Program Files\Java\jdk*") do if exist "%%J\bin\keytool.exe" set KEYTOOL=%%J\bin\keytool.exe
if not defined KEYTOOL (
    echo keytool nao encontrado. Instale um JDK ou defina o JAVA_HOME.
    pause
    exit /b 1
)

REM O certificado diz para quais enderecos ele vale (SAN). O cliente confere se o IP em que
REM conectou esta na lista; se nao estiver, recusa a conexao (protege contra servidor falso).
set SAN=dns:localhost,ip:127.0.0.1
:proximoIp
if "%~1"=="" goto gerar
set SAN=%SAN%,ip:%~1
shift
goto proximoIp

:gerar
echo Certificado valido para: %SAN%
if exist middleware.p12 del middleware.p12
if exist confianca.p12 del confianca.p12
if exist middleware.pem del middleware.pem

REM 1) par de chaves RSA (privada + publica) e certificado autoassinado, valido por 1 ano
"%KEYTOOL%" -genkeypair -alias middleware -keyalg RSA -keysize 2048 -validity 365 -dname "CN=Middleware Bate-Papo, OU=Sistemas Distribuidos, O=UFCI, C=BR" -ext "SAN=%SAN%" -keystore middleware.p12 -storetype PKCS12 -storepass %SENHA%
REM 2) exporta so o certificado publico (sem a chave privada)
"%KEYTOOL%" -exportcert -alias middleware -keystore middleware.p12 -storepass %SENHA% -rfc -file middleware.pem
REM 3) cria o arquivo de confianca dos clientes Java com esse certificado
"%KEYTOOL%" -importcert -noprompt -alias middleware -file middleware.pem -keystore confianca.p12 -storetype PKCS12 -storepass %SENHA%
REM 4) o cliente Web leva o arquivo de confianca dentro da aplicacao (depois: Clean and Build e deploy)
copy /y confianca.p12 ..\Chat_Client_Web\src\main\webapp\WEB-INF\confianca.p12 >nul

echo.
"%KEYTOOL%" -list -keystore middleware.p12 -storepass %SENHA%
echo Pronto. Recompile o Chat_Client_Web e reabra os middlewares e os clientes.
pause
