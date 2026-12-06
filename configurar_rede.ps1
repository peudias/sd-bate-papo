# Prepara a demonstracao em rede: troca os IPs nos .bat e no cliente Web, gera os
# certificados do TLS com os dois IPs e recompila/republica o cliente Web.
# Rodar no PC do middleware A (o do GlassFish), na pasta raiz do projeto:
#   powershell -ExecutionPolicy Bypass -File configurar_rede.ps1 -IpA 192.168.2.140 -IpB 192.168.2.50
# Depois, copiar a pasta do projeto inteira (com a pasta certificados) para os outros PCs.
param(
    [Parameter(Mandatory = $true)][string]$IpA,
    [Parameter(Mandatory = $true)][string]$IpB
)
$ErrorActionPreference = "Stop"
$raiz = $PSScriptRoot
$utf8 = New-Object System.Text.UTF8Encoding($false)

function Set-Linha($arquivo, $padrao, $novo) {
    $caminho = Join-Path $raiz $arquivo
    $texto = [IO.File]::ReadAllText($caminho, $utf8)
    if ($texto -notmatch $padrao) { throw "Nao achei '$padrao' em $arquivo" }
    [IO.File]::WriteAllText($caminho, ($texto -replace $padrao, $novo), $utf8)
    Write-Host "  $arquivo -> $novo"
}

Write-Host "1) IPs: middleware A = ${IpA}:6661, middleware B = ${IpB}:6661"
Set-Linha "Chat_Middleware_Service\iniciar-middleware-A.bat" "(?m)^set PARCEIRO=.*$" "set PARCEIRO=${IpB}:6661"
Set-Linha "Chat_Middleware_Service\iniciar-middleware-B.bat" "(?m)^set PORTA=.*$"    "set PORTA=6661"
Set-Linha "Chat_Middleware_Service\iniciar-middleware-B.bat" "(?m)^set PARCEIRO=.*$" "set PARCEIRO=${IpA}:6661"
foreach ($bat in "Chat_Client_Desktop\iniciar-desktop.bat", "Chat_Client_Python\iniciar-python.bat") {
    Set-Linha $bat "(?m)^set SERVIDOR_A=.*$" "set SERVIDOR_A=${IpA}:6661"
    Set-Linha $bat "(?m)^set SERVIDOR_B=.*$" "set SERVIDOR_B=${IpB}:6661"
}
# O GlassFish roda no PC do A, entao fala com o A por 127.0.0.1
Set-Linha "Chat_Client_Web\src\main\webapp\WEB-INF\servidores.jspf" 'SERVIDORES = \{[^}]*\}' "SERVIDORES = {`"127.0.0.1:6661`", `"${IpB}:6661`"}"

Write-Host "2) Certificados do TLS para $IpA e $IpB"
cmd /c "echo.| call `"$raiz\certificados\gerar_certificados.bat`" $IpA $IpB"

Write-Host "3) Recompilando o cliente Web (leva o confianca.p12 e o servidores.jspf novos)"
$mvn = "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd"
if (Get-Command mvn -ErrorAction SilentlyContinue) { $mvn = "mvn" }
& $mvn -q -f "$raiz\Chat_Client_Web\pom.xml" clean package
if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar o Chat_Client_Web" }

Write-Host "4) Republicando no GlassFish"
cmd /c "echo.| call `"$raiz\Chat_Client_Web\iniciar-glassfish.bat`""

Write-Host ""
Write-Host "Pronto. Copie a pasta do projeto (com certificados) para o PC do B e os PCs dos clientes."
Write-Host "Cliente Web nos outros PCs: http://${IpA}:8080/Chat_Client_Web/"
