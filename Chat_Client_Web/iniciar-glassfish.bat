@echo off
REM Item 6 (sem IDE): sobe o GlassFish e publica o cliente Web sem o NetBeans, com dois cliques.
REM Antes: compilar o projeto (Clean and Build no NetBeans ou "mvn package"), para existir o .war em target.
REM Pasta do GlassFish: troque abaixo ou passe pelo terminal: iniciar-glassfish.bat C:\caminho\GlassFish_Server
set GLASSFISH=%USERPROFILE%\GlassFish_Server
if not "%~1"=="" set GLASSFISH=%~1
set DOCROOT=%GLASSFISH%\glassfish\domains\domain1\docroot
cd /d "%~dp0"

if not exist target\Chat_Client_Web-1.0-SNAPSHOT.war (
    echo Nao achei target\Chat_Client_Web-1.0-SNAPSHOT.war. Compile o projeto antes.
    pause
    exit /b 1
)

REM 1) liga o servidor (se ja estiver ligado, ele so avisa e segue)
call "%GLASSFISH%\bin\asadmin.bat" start-domain domain1

REM 2) pasta publica do servidor web: avatares/figurinhas e propagandas (Item 5)
xcopy /y /i /q ..\figurinhas "%DOCROOT%\figurinhas" >nul
xcopy /y /i /q ..\publicidade "%DOCROOT%\publicidade" >nul

REM 3) publica (deploy) o cliente Web em http://ESTE-PC:8080/Chat_Client_Web/
REM    --force troca a versao anterior, inclusive a publicada pelo NetBeans
call "%GLASSFISH%\bin\asadmin.bat" deploy --force=true --name Chat_Client_Web-1.0-SNAPSHOT --contextroot Chat_Client_Web target\Chat_Client_Web-1.0-SNAPSHOT.war

echo.
echo Cliente Web: http://localhost:8080/Chat_Client_Web/   (nos outros PCs, troque localhost pelo IP deste)
echo Para desligar o GlassFish: "%GLASSFISH%\bin\asadmin.bat" stop-domain domain1
pause
