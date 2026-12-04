# Libera no Firewall do Windows as portas do bate-papo, para a demonstração em rede.
# Rodar UMA vez em cada computador do grupo, no PowerShell como Administrador:
#   powershell -ExecutionPolicy Bypass -File liberar_firewall_rede.ps1
# (o MySQL 3306 já é liberado pelo banco\configurar_mysql_windows.ps1)

# Middleware A (6661-6667) e B (6671-6677): desktop, web, logs, replicação e cliente Python
New-NetFirewallRule -DisplayName "Bate-papo middleware (TCP 6661-6677)" -Direction Inbound -Protocol TCP -LocalPort 6661-6677 -Action Allow -Profile Any

# GlassFish: cliente web, figurinhas e publicidade
New-NetFirewallRule -DisplayName "Bate-papo GlassFish (TCP 8080)" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Any

# Item 5: avisos de publicidade por multicast UDP
New-NetFirewallRule -DisplayName "Bate-papo publicidade multicast (UDP 6690)" -Direction Inbound -Protocol UDP -LocalPort 6690 -Action Allow -Profile Any

Write-Host "Regras criadas. Confira em: Firewall do Windows > Configuracoes avancadas > Regras de Entrada."
