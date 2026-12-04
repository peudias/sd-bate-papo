# Item 1: configura o MySQL Server 8.4 (instalado com: winget install Oracle.MySQL)
# e cria o banco do bate-papo. Rodar UMA VEZ, num PowerShell aberto como Administrador:
#   powershell -ExecutionPolicy Bypass -File configurar_mysql_windows.ps1
# Serve para o computador do Banco A e para o do Banco B.

$ErrorActionPreference = "Stop"
$bin  = "C:\Program Files\MySQL\MySQL Server 8.4\bin"
$base = "C:\ProgramData\MySQL\MySQL Server 8.4"
$ini  = "$base\my.ini"

# 1. Configuração: porta 3306, aceitando conexões da rede (bind 0.0.0.0) e UTF-8 completo (emojis)
New-Item -ItemType Directory -Force $base | Out-Null
@"
[mysqld]
basedir="C:/Program Files/MySQL/MySQL Server 8.4"
datadir="C:/ProgramData/MySQL/MySQL Server 8.4/Data"
port=3306
bind-address=0.0.0.0
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci

[client]
port=3306
default-character-set=utf8mb4
"@ | Out-File -Encoding ascii $ini

# 2. Cria a pasta de dados (o root começa sem senha; a senha é definida no passo 4)
& "$bin\mysqld.exe" --defaults-file="$ini" --initialize-insecure --console

# 3. Registra e inicia o serviço do Windows (sobe sozinho quando o PC liga)
& "$bin\mysqld.exe" --install MySQL84 --defaults-file="$ini"
Start-Service MySQL84

# 4. Define a senha do root
$senha = Read-Host "Escolha a senha do usuario root do MySQL"
& "$bin\mysql.exe" -u root -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$senha';"

# 5. Cria o banco chat_sd, a tabela mensagens e o usuário 'chat' do middleware
Get-Content -Raw "$PSScriptRoot\criar_banco.sql" | & "$bin\mysql.exe" -u root "--password=$senha"

# 6. Libera a porta 3306 no firewall, para um middleware em outro computador acessar este banco
New-NetFirewallRule -DisplayName "MySQL 3306 (bate-papo)" -Direction Inbound -Protocol TCP -LocalPort 3306 -Action Allow | Out-Null

Write-Host "Pronto: MySQL rodando na porta 3306 com o banco chat_sd."
