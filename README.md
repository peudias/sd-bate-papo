# sd-bate-papo

**Trabalho 1 de Sistemas Distribuídos (UFCI 2026): evolução da plataforma de bate-papo.**

Este é o chat desenvolvido em aula (middleware Java + cliente desktop Java + cliente web JSP), ampliado com:

| Item do enunciado | Como foi feito |
|---|---|
| 1. Banco de dados remoto | MySQL 8.4 acessado pela rede (JDBC) no lugar do arquivo-texto |
| 2. Protocolo JSON | Mensagens em JSON (Gson no Java, `json` no Python), com id (UUID), tipo, remetente, destinatário, conteúdo e metadados |
| 3. Criptografia | **TLS 1.3** (`TLS_AES_256_GCM_SHA384`) entre todos os clientes e o middleware, e entre os middlewares A e B |
| 4. Cliente em outra linguagem | Cliente gráfico em **Python** (Tkinter), por socket TCP + TLS |
| 5. Publicidade sincronizada | Aviso **multicast UDP** a cada 10 s; imagens baixadas por HTTP do GlassFish; gateway **WebSocket** para o navegador |
| 6. Várias instâncias | Cada cliente abre quantas vezes quiser, por `.bat`, sem IDE |
| 7. Middleware reserva | Middleware **B** com banco próprio, **replicação a cada mensagem** e **failover automático** nos clientes |

## Documentação e videoaula

| Material | Onde |
|---|---|
| **Videoaula** | *link do YouTube: colar aqui depois de publicar* |
| Arquitetura em diagramas (3 níveis: contexto, serviços e fluxos de sequência, em Mermaid) | [docs/ARQUITETURA.md](docs/ARQUITETURA.md) |
| Roteiro da videoaula | [ROTEIRO_VIDEO.md](ROTEIRO_VIDEO.md) |
| Guia de implantação | este arquivo, seção 3 |

---

## 1. Arquitetura

```
                         TLS                                   HTTPS (replicação a cada mensagem)
  Cliente desktop (Java) ───────┐                         ┌──────────────────────────────┐
  Cliente Python (Tkinter) ─────┼──► MIDDLEWARE A ────────┘                              ▼
  GlassFish (cliente web) ──────┘    (principal)                                   MIDDLEWARE B
        ▲      HTTPS                     │  JDBC                                    (reserva)
        │ HTTP/WebSocket                 ▼                                              │ JDBC
   Navegadores                       BANCO A (chat_sd)                         BANCO B (chat_sd_b)

  Se o A cair, os clientes passam sozinhos para o B (linha de contingência).
  Publicidade: o middleware envia {"tipo":"PUBLICIDADE","arquivo":"..."} por multicast 230.0.0.10:6690;
  desktop e Python recebem direto; o GlassFish recebe e repassa aos navegadores por WebSocket.
```

### Pastas

| Pasta | Conteúdo |
|---|---|
| `Chat_Middleware_Service/` | Middleware (Java 21, Maven). Painel de controle na bandeja do Windows. `iniciar-middleware-A.bat` e `iniciar-middleware-B.bat` |
| `Chat_Client_Desktop/` | Cliente desktop (Java Swing). `iniciar-desktop.bat` |
| `Chat_Client_Web/` | Cliente web (JSP, Jakarta EE 10, GlassFish 8). `iniciar-glassfish.bat` |
| `Chat_Client_Python/` | Cliente Python (Tkinter, só biblioteca padrão). `iniciar-python.bat` |
| `docs/` | `ARQUITETURA.md`: diagramas da arquitetura e dos fluxos |
| `banco/` | Scripts do MySQL: `configurar_mysql_windows.ps1`, `criar_banco.sql` (A), `criar_banco_b.sql` (B) |
| `certificados/` | `gerar_certificados.bat` (chaves e certificado do TLS, gerados com o `keytool`) |
| `figurinhas/` | Avatares e figurinhas, publicados na pasta pública do GlassFish |
| `publicidade/` | Imagens e GIF das propagandas, publicados na pasta pública do GlassFish |
| `liberar_firewall_rede.ps1` | Libera as portas no Firewall do Windows |

### Portas

Cada middleware usa uma **porta base** e as 6 seguintes (A: base 6661, B: base 6671 quando os dois rodam no mesmo PC; em PCs diferentes o B também pode usar 6661).

| Porta | Serviço | Protocolo |
|---|---|---|
| base + 0 (6661) | Desktop: buscar a conversa | TLS (ObjectStream + JSON) |
| base + 1 (6662) | Desktop: enviar mensagem | TLS (ObjectStream + JSON) |
| base + 2 (6663) | Web: buscar a conversa | HTTPS + JSON |
| base + 3 (6664) | Web: enviar mensagem | HTTPS + JSON |
| base + 4 (6665) | Coletor de logs de erro dos clientes | HTTPS |
| base + 5 (6666) | Replicação entre A e B | HTTPS + JSON |
| base + 6 (6667) | Cliente Python ("Serviço Terceiro") | TLS (uma linha de JSON) |
| 6690 UDP | Publicidade (grupo multicast 230.0.0.10) | UDP multicast |
| 8080 / 8181 | GlassFish (HTTP / HTTPS) | HTTP / HTTPS |
| 3306 | MySQL | TCP |

---

## 2. Requisitos

| Programa | Versão | Onde |
|---|---|---|
| JDK | **21 ou mais novo** | PCs do middleware, do GlassFish e dos clientes desktop |
| MySQL Server | 8.4 (`winget install Oracle.MySQL`) | PCs dos bancos A e B |
| GlassFish | 8 (com JDK 21) | PC do cliente web |
| Python | 3.10 ou mais novo (o Tkinter vem junto) | PCs dos clientes Python |
| Maven ou NetBeans | qualquer recente | só para compilar |

> **Importante:** o GlassFish deve rodar **no mesmo PC do middleware A**. Os clientes desktop e Python buscam as figurinhas e as propagandas em `http://IP-DO-A:8080/`, e o cliente web fala com o middleware A por `127.0.0.1`.

---

## 3. Implantação, passo a passo

Exemplo de rede usado abaixo (troque pelos IPs reais, vistos com `ipconfig`):

| PC | IP de exemplo | O que roda |
|---|---|---|
| PC 1 | 192.168.0.10 | MySQL (banco A) + middleware A + GlassFish + clientes |
| PC 2 | 192.168.0.11 | MySQL (banco B) + middleware B + clientes |
| PC 3, 4... | | Clientes desktop, Python e navegador |

### 3.1 Bancos de dados (PC 1 e PC 2)

No PowerShell **como Administrador**, na pasta `banco`:

```powershell
powershell -ExecutionPolicy Bypass -File configurar_mysql_windows.ps1
```

Ele configura o MySQL para aceitar conexões da rede, cria o serviço, pede a senha do root, libera a porta 3306 e já roda o `criar_banco.sql` (banco A, `chat_sd`).

No **PC 2**, crie também o banco B, no mesmo PowerShell:

```powershell
Get-Content -Raw criar_banco_b.sql | & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p
```

Os scripts criam a tabela `mensagens` e o usuário `chat` / `chat123` (só `SELECT` e `INSERT`), que o middleware usa.

### 3.2 Certificados do TLS (uma vez, em qualquer PC com JDK)

```
certificados\gerar_certificados.bat 192.168.0.10 192.168.0.11
```

Passe os IPs dos PCs dos middlewares A e B: o certificado só vale para os endereços listados (`localhost` e `127.0.0.1` já entram sempre). Ele gera:

| Arquivo | Conteúdo | Vai para |
|---|---|---|
| `certificados/middleware.p12` | chave **privada** + certificado | só os PCs dos middlewares |
| `certificados/confianca.p12` | certificado público | clientes Java (desktop); também é copiado para `Chat_Client_Web/src/main/webapp/WEB-INF/` |
| `certificados/middleware.pem` | certificado público (formato PEM) | clientes Python |

Copie a pasta do projeto, **com a pasta `certificados`**, para todos os PCs. Os arquivos de chave estão no `.gitignore`: a chave privada nunca vai para o GitHub, e cada instalação gera a sua.

A senha dos arquivos (`sdchat2026`) está no `gerar_certificados.bat` e no `Util.java` do middleware e do desktop, no `servidores.jspf` do web.

### 3.3 Firewall (todos os PCs)

No PowerShell **como Administrador**, na pasta raiz do projeto:

```powershell
powershell -ExecutionPolicy Bypass -File liberar_firewall_rede.ps1
```

Libera TCP 6661–6677 (middlewares), TCP 8080 (GlassFish) e UDP 6690 (multicast).

### 3.4 Configurar os IPs

| Arquivo | O que trocar | Exemplo |
|---|---|---|
| `Chat_Middleware_Service/iniciar-middleware-A.bat` | `BANCO_IP` (MySQL do A) e `PARCEIRO` (middleware B) | `BANCO_IP=localhost`, `PARCEIRO=192.168.0.11:6661` |
| `Chat_Middleware_Service/iniciar-middleware-B.bat` | `PORTA`, `BANCO_IP` (MySQL do B) e `PARCEIRO` (middleware A) | `PORTA=6661`, `BANCO_IP=localhost`, `PARCEIRO=192.168.0.10:6661` |
| `Chat_Client_Desktop/iniciar-desktop.bat` | `SERVIDOR_A` e `SERVIDOR_B` | `192.168.0.10:6661` e `192.168.0.11:6661` |
| `Chat_Client_Python/iniciar-python.bat` | `SERVIDOR_A` e `SERVIDOR_B` | `192.168.0.10:6661` e `192.168.0.11:6661` |
| `Chat_Client_Web/src/main/webapp/WEB-INF/servidores.jspf` | segundo endereço de `SERVIDORES` (o B) | `{"127.0.0.1:6661", "192.168.0.11:6661"}` |

Os `.bat` dos clientes também aceitam os endereços pelo terminal, sem editar: `iniciar-desktop.bat 192.168.0.10:6661 192.168.0.11:6661`.

### 3.5 Compilar

No NetBeans: **Clean and Build** em `Chat_Middleware_Service`, `Chat_Client_Desktop` e `Chat_Client_Web`. Ou, em cada pasta, com o Maven:

```
mvn clean package
```

Compile o `Chat_Client_Web` **depois** de gerar os certificados (o `.war` leva o `confianca.p12`) e de configurar o `servidores.jspf`.

### 3.6 Subir tudo, com a IDE fechada

1. **PC 1:** `Chat_Client_Web\iniciar-glassfish.bat`: liga o GlassFish, copia `figurinhas` e `publicidade` para a pasta pública e publica o cliente web. Se o GlassFish não estiver em `%USERPROFILE%\GlassFish_Server`, passe o caminho: `iniciar-glassfish.bat C:\caminho\GlassFish_Server`.
2. **PC 1:** `Chat_Middleware_Service\iniciar-middleware-A.bat`.
3. **PC 2:** `Chat_Middleware_Service\iniciar-middleware-B.bat`. Ao ligar, ele copia do A as mensagens que ainda não tem.
4. Em cada middleware: clicar no **ícone da bandeja** (perto do relógio) → painel de controle → **Ativar** os serviços Desktop, Web, Terceiro, Logs e Publicidade.
5. Clientes, em quantos PCs e janelas quiser:
   - desktop: `Chat_Client_Desktop\iniciar-desktop.bat`;
   - Python: `Chat_Client_Python\iniciar-python.bat`;
   - web: `http://192.168.0.10:8080/Chat_Client_Web/` no navegador.

Para desligar o GlassFish: `asadmin stop-domain domain1` (na pasta `bin` do GlassFish).

---

## 4. Como conferir que está funcionando

| O que | Onde ver |
|---|---|
| Criptografia | Na janela do middleware, a cada mensagem: `TLS desktop 192.168.0.x: TLSv1.3 TLS_AES_256_GCM_SHA384` (e `web`, `python`, `replicacao`) |
| Replicação | As duas consultas devem ter as mesmas mensagens: `SELECT remetente, conteudo, origem FROM chat_sd.mensagens;` (PC 1) e `... FROM chat_sd_b.mensagens;` (PC 2) |
| Failover | Fechar a janela do middleware A: em poucos segundos os clientes mostram "conectado ao middleware B" e a conversa continua |
| Publicidade | A propaganda troca ao mesmo tempo nos três tipos de cliente, a cada 10 s; a janela do middleware mostra `PublicidadeThreads: enviado propagandaX.png` |

---

## 5. Problemas comuns

| Sintoma | Causa provável |
|---|---|
| "Servidor em manutenção" | Middleware desligado, serviço não ativado no painel, IP errado no `.bat` ou firewall bloqueando |
| Middleware fecha com "Certificados do TLS não encontrados" | Falta rodar `certificados\gerar_certificados.bat`, ou a pasta `certificados` não foi copiada |
| Cliente não conecta e o erro fala de certificado ou "No subject alternative names matching IP" | O certificado foi gerado sem o IP daquele middleware: gere de novo com os IPs certos e copie para todos |
| Web mostra a página antiga (sem a propaganda, por exemplo) | Cache do navegador: abra numa janela anônima ou faça o login de novo |
| Propaganda não chega em um PC | Firewall (UDP 6690) ou o PC tem várias placas de rede (VPN, VirtualBox): desative as que não são a da rede do grupo |
| `UnsupportedClassVersionError` | Java antigo: instale o JDK 21 ou mais novo |
