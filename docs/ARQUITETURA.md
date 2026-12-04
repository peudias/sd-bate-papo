# Arquitetura do bate-papo distribuído

Este documento descreve o sistema em **três níveis de detalhe**, do mais geral ao mais específico. Cada nível responde a uma pergunta diferente e aponta para o nível seguinte:

| Nível | Pergunta que responde | Tipo de diagrama | Onde usar no vídeo |
|---|---|---|---|
| [1. Contexto](#nível-1--contexto-o-sistema-inteiro) | Quais programas existem, em que computador rodam e como conversam? | blocos (flowchart) | Partes 1 e 2 (infraestrutura e arquitetura) |
| [2. Serviços](#nível-2--serviços-por-dentro-de-cada-programa) | O que tem dentro de cada programa: quais threads, portas e classes? | blocos (flowchart) | Parte 2 e o começo de cada item |
| [3. Fluxos](#nível-3--fluxos-diagramas-de-sequência) | O que acontece, passo a passo e em ordem, em cada operação? | sequência (sequenceDiagram) | na explicação do código de cada item (Partes 3 a 8) |

Documentos relacionados:
- [README.md](../README.md): como instalar e subir tudo (portas, IPs, scripts).
- [ROTEIRO_VIDEO.md](../ROTEIRO_VIDEO.md): o roteiro da videoaula, que usa estes diagramas.
- O código: cada caixa dos níveis 2 e 3 tem o nome da classe ou do arquivo; os trechos novos estão marcados com comentários `// Item N`.

Os diagramas usam [Mermaid](https://mermaid.js.org/): o GitHub mostra o desenho pronto ao abrir este arquivo.

---

## Nível 1 — Contexto: o sistema inteiro

**O que mostra:** os programas (caixas) e as conexões entre eles (setas), com o protocolo e a porta. É a visão de quem olha a rede de fora.

**Como ler:**
- Todo cliente fala **só com o middleware**, nunca direto com outro cliente. O middleware é o centro da comunicação.
- Cada middleware tem **o seu banco**. O A copia cada mensagem para o B (replicação).
- A linha tracejada é a **contingência**: se o A cair, os clientes passam sozinhos para o B.
- O GlassFish tem dois papéis: é o **cliente web** (fala com o middleware no lugar do navegador, e também passa para o B se o A cair) e é o **servidor web** das imagens (figurinhas e propagandas), que os clientes baixam por HTTP. Essas setas de download ficaram de fora para o desenho não poluir; elas aparecem no [fluxo 3.5](#35-publicidade-sincronizada-item-5).
- A publicidade é o único tráfego que sai do middleware **sem ninguém pedir**: um aviso multicast para todos ao mesmo tempo.

```mermaid
flowchart LR
    subgraph CLIENTES["Clientes, em qualquer PC"]
        D["Desktop Java<br/>Swing"]
        P["Python<br/>Tkinter"]
        N["Navegador"]
    end
    subgraph PC1["PC 1"]
        GF["GlassFish<br/>cliente web + imagens<br/>porta 8080"]
        A["Middleware A<br/>principal<br/>portas 6661-6667"]
        BA[("Banco A<br/>MySQL chat_sd")]
    end
    subgraph PC2["PC 2"]
        B["Middleware B<br/>reserva<br/>portas 6661-6667"]
        BB[("Banco B<br/>MySQL chat_sd_b")]
    end
    MC(["Grupo multicast<br/>230.0.0.10:6690"])

    D -- "TLS: ObjectStream + JSON" --> A
    P -- "TLS: uma linha de JSON" --> A
    N -- "HTTP: páginas JSP" --> GF
    GF -- "HTTPS + JSON" --> A
    A -- "JDBC" --> BA
    A == "HTTPS: replicação a cada mensagem" ==> B
    B -- "JDBC" --> BB
    CLIENTES -. "contingência: se o A cair" .-> B
    A -. "aviso de publicidade (UDP)" .-> MC
    MC -.-> D & P & GF
    GF -. "WebSocket: aviso" .-> N
```

**Relação com os outros níveis:** cada caixa deste desenho é aberta no **nível 2** (o middleware tem 8 serviços; cada cliente tem as suas classes de rede). Cada seta vira um ou mais **fluxos do nível 3**: a seta "TLS" é o handshake do [fluxo 3.6](#36-handshake-tls-item-3), a seta "replicação" aparece no [fluxo 3.1](#31-enviar-uma-mensagem-itens-1-2-3-e-7) e a seta tracejada é o [fluxo 3.3](#33-failover-o-middleware-a-cai-item-7).

---

## Nível 2 — Serviços: por dentro de cada programa

### 2.1 Middleware

**O que mostra:** o middleware não é um servidor só. Ele tem **um serviço (uma thread) por porta**, ligado e desligado pelo painel de controle. Todos os serviços usam a mesma classe `Util`, que guarda a conversa na memória (RAM), grava no banco, replica e cuida do TLS.

```mermaid
flowchart TB
    RUN["Run.java<br/>lê os argumentos: nome, porta base, banco, parceiro<br/>carrega o TLS, sincroniza com o parceiro, carrega a conversa"]
    PAINEL["PainelDeControle + MenuService<br/>ícone na bandeja, botões Ativar/Desativar"]

    subgraph SERVICOS["Serviços (uma thread cada)"]
        DE["DesktopEnvioThreads<br/>base+0: entrega a conversa"]
        DR["DesktopRecepcaoThreads<br/>base+1: recebe mensagem"]
        WE["WebEnvioThreads<br/>base+2: GET /mensagens"]
        WR["WebRecepcaoThreads<br/>base+3: POST /mensagens"]
        LG["LogRecepcaoThreads<br/>base+4: POST /logs/tipo"]
        RP["ReplicacaoThreads<br/>base+5: GET e POST /replicacao"]
        TE["TerceiroThreads<br/>base+6: cliente Python"]
        PU["PublicidadeThreads<br/>multicast a cada 10 s"]
    end

    UTIL["Util.java<br/>receberMensagem, gravarMensagem, replicarMensagem<br/>lerMensagensDesktop: conversa da RAM em JSON<br/>getContextoTLS: chave e certificado"]
    RAM[("RAM: lista de Mensagem")]
    BANCO[("Banco deste middleware")]
    PARCEIRO["Middleware parceiro"]

    RUN --> PAINEL
    RUN --> RP
    PAINEL --> DE & DR & WE & WR & LG & TE & PU
    DE & WE & TE --> UTIL
    DR & WR & TE & RP --> UTIL
    UTIL --> RAM
    UTIL --> BANCO
    UTIL -- "HTTPS" --> PARCEIRO
    LG --> ARQ[("pasta logs/")]
```

**Pontos para explicar:**
- **Ler não toca no banco:** `lerMensagensDesktop()` monta o JSON a partir da RAM. O banco só é lido ao ligar (`carregarMensagensDesktop()`), e é gravado a cada mensagem nova (`gravarMensagem()`, com `insert ignore`).
- **A replicação liga sozinha** (`Run.java`), porque o parceiro precisa conseguir mandar mensagens mesmo antes de alguém clicar no painel.
- **Os servidores com TLS** são criados em um lugar só: `Util.criarServerSocketTLS()` (sockets: desktop e Python) e `Util.criarServidorHttps()` (HTTP: web, logs e replicação).

### 2.2 Clientes

**O que mostra:** os três clientes têm a mesma estrutura: **uma parte que busca a conversa de tempos em tempos** (polling), **uma parte que envia** e **uma parte que escuta a publicidade**. Todos sabem os endereços dos dois middlewares e passam pelo mesmo tipo de função de conexão com failover.

```mermaid
flowchart LR
    subgraph DESK["Cliente desktop (Java Swing)"]
        DL["frmLogin<br/>nickname, cor, avatar<br/>IPs dos middlewares (argumentos)"]
        DC["frmChat<br/>thread de polling a cada 0,5 s<br/>botão Enviar<br/>receberPublicidade: multicast"]
        DU["Util.conectar<br/>SSLSocket + failover A/B"]
        DL --> DC --> DU
    end
    subgraph WEB["Cliente web (JSP no GlassFish)"]
        WI["index.jsp<br/>login"]
        WC["chat.jsp: 4 iframes<br/>topo, publicidade, conversa, mensagem"]
        WV["conversa.jsp<br/>atualiza a cada 5 s"]
        WM["mensagem.jsp<br/>envia"]
        WS["servidores.jspf<br/>abrirConexao: HTTPS + failover A/B"]
        WG["PublicidadeGateway<br/>multicast para WebSocket"]
        WP["publicidade.jsp<br/>WebSocket no navegador"]
        WI --> WC --> WV & WM & WP
        WV & WM --> WS
        WG --> WP
    end
    subgraph PY["Cliente Python (Tkinter)"]
        PL["TelaLogin"]
        PC["TelaChat<br/>thread buscar_conversa a cada 1 s<br/>thread receber_publicidade<br/>fila + processar_fila na tela"]
        PCN["conectar<br/>ssl.wrap_socket + failover A/B"]
        PL --> PC --> PCN
    end
    DU & WS & PCN --> MW["Middleware A ou B"]
```

**Pontos para explicar:**
- **Por que polling:** o protocolo da aula é "pergunta e resposta": o cliente pergunta "qual é a conversa?" de tempos em tempos. O desktop pergunta a cada 0,5 s, o Python a cada 1 s e a página web a cada 5 s.
- **No Python, só a thread principal mexe na tela** (regra do Tkinter). As threads de rede colocam o resultado numa `queue`, e a tela lê a fila a cada 200 ms (`processar_fila`).
- **No web, o navegador não fala com o middleware:** quem fala é o GlassFish, por isso o failover e o TLS ficam no `servidores.jspf`, do lado do servidor.

**Relação com os outros níveis:** as funções de conexão (`Util.conectar`, `abrirConexao`, `conectar`) são as setas "TLS" e "contingência" do **nível 1**; o que acontece dentro delas está nos **fluxos 3.3 e 3.6**.

---

## Nível 3 — Fluxos: diagramas de sequência

**O que mostra:** a ordem exata das chamadas em cada operação. O tempo corre **de cima para baixo**; cada coluna é um programa (ou uma classe), e cada seta é uma chamada ou uma mensagem na rede.

### 3.1 Enviar uma mensagem (itens 1, 2, 3 e 7)

O caminho mais importante do sistema. O desktop é o exemplo; o web (`mensagem.jsp` → `WebRecepcaoThreads`) e o Python (`TerceiroThreads`) seguem o mesmo caminho a partir do `Util.receberMensagem`.

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuário
    participant C as frmChat (desktop)
    participant A as Middleware A<br/>DesktopRecepcaoThreads
    participant UT as Util (A)
    participant BA as Banco A
    participant B as Middleware B<br/>ReplicacaoThreads
    participant BB as Banco B

    U->>C: digita e clica em Enviar
    C->>C: cria a Mensagem com id UUID e serializa em JSON (Gson)
    C->>A: Util.conectar(1): socket TLS na porta base+1
    Note over C,A: handshake TLS (fluxo 3.6), depois tudo é cifrado com AES-256-GCM
    C->>A: writeUTF(json)
    A->>UT: receberMensagem(json, "desktop")
    UT->>UT: desserializa e valida (tipo, id, remetente)
    UT->>BA: gravarMensagem: insert ignore (o id evita duplicar)
    UT->>UT: acrescenta na RAM
    UT->>B: replicarMensagem: HTTPS POST /replicacao
    B->>BB: receberReplica: insert ignore
    B-->>UT: {"tipo":"RESPOSTA","status":"OK"}
    UT-->>A: {"tipo":"RESPOSTA","status":"OK","id":"..."}
    A-->>C: writeUTF(resposta)
    Note over C,BB: o OK só volta depois que a mensagem está nos DOIS bancos
```

**Pontos para explicar:**
- **Passos 2 e 6:** serialização e desserialização do JSON (item 2).
- **Passo 7:** banco na rede, gravado pelo middleware (item 1).
- **Passos 9 a 11:** replicação **antes** de responder OK (item 7). Se o B estiver fora do ar, o erro é registrado no log e o chat continua só com o A.
- **Passo 3:** o canal inteiro é TLS (item 3); o código do `writeUTF` não mudou.

### 3.2 Buscar a conversa: polling (itens 2 e 3)

```mermaid
sequenceDiagram
    autonumber
    participant C as frmChat: thread de polling
    participant A as Middleware A<br/>DesktopEnvioThreads
    participant UT as Util (A)

    loop a cada 0,5 s
        C->>A: Util.conectar(0): socket TLS na porta base+0
        A->>UT: lerMensagensDesktop()
        UT-->>A: {"tipo":"CONVERSA","mensagens":[...]} montado da RAM
        A-->>C: writeObject(json)
        C->>C: desserializa e, se mudou, redesenha a conversa (edtConversa)
    end
```

**Pontos para explicar:** a leitura vem da **RAM**, não do banco, para não consultar o MySQL duas vezes por segundo para cada cliente. O web faz o mesmo com `conversa.jsp` → `GET /mensagens` (porta base+2), e o Python com `{"tipo":"BUSCAR"}` (porta base+6).

### 3.3 Failover: o middleware A cai (item 7)

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente<br/>Util.conectar / abrirConexao / conectar
    participant A as Middleware A
    participant B as Middleware B

    C->>A: conectar (middleware em uso = A)
    A-->>C: conversa
    Note over A: a janela do A é fechada
    C-xA: conectar: conexão recusada ou tempo esgotado (2 s)
    C->>B: tenta o próximo da lista: B
    B-->>C: conversa (cópia replicada, nada se perdeu)
    C->>C: servidorAtual = B e o título muda para "conectado ao middleware B"
    loop daqui em diante
        C->>B: buscar e enviar mensagens
    end
    Note over C,B: se o A voltar, o cliente continua no B (só troca se o B cair)
```

**Pontos para explicar:** ninguém escolhe o servidor à mão. Cada cliente conhece a lista dos dois endereços e tenta **primeiro o que está em uso**; se falhar, passa para o outro e **fica nele**. O mesmo código vale para a conexão inicial e para uma queda no meio do uso.

### 3.4 Middleware ligando: sincronização (item 7)

```mermaid
sequenceDiagram
    autonumber
    participant R as Run (middleware que está ligando)
    participant UT as Util
    participant P as Middleware parceiro<br/>ReplicacaoThreads
    participant BD as Banco deste middleware

    R->>UT: getContextoTLS(): carrega middleware.p12 e confianca.p12
    R->>UT: sincronizarComParceiro()
    UT->>P: HTTPS GET /replicacao
    alt parceiro no ar
        P-->>UT: conversa inteira em JSON
        UT->>BD: gravarMensagem de cada uma (insert ignore: só entra o que falta)
    else parceiro fora do ar
        UT->>UT: segue só com o próprio banco
    end
    R->>UT: carregarMensagensDesktop(): banco para a RAM
    R->>R: liga a ReplicacaoThreads e o ícone do painel
```

**Pontos para explicar:** isso cobre o B que liga depois do A **e** o A que volta depois de ter caído (ele busca no B as mensagens que perdeu). O `insert ignore` com o id da mensagem impede duplicação.

### 3.5 Publicidade sincronizada (item 5)

```mermaid
sequenceDiagram
    autonumber
    participant PU as PublicidadeThreads (A)
    participant G as Grupo multicast<br/>230.0.0.10:6690
    participant D as Desktop<br/>receberPublicidade
    participant P as Python<br/>receber_publicidade
    participant GW as GlassFish<br/>PublicidadeGateway
    participant WS as PublicidadeWebSocket
    participant N as Navegador<br/>publicidade.jsp
    participant H as GlassFish<br/>pasta /publicidade

    loop a cada 10 s
        PU->>G: {"tipo":"PUBLICIDADE","arquivo":"propaganda2.png"} (UDP, um pacote só)
        par a rede entrega uma cópia a cada membro do grupo
            G->>D: aviso
            G->>P: aviso
            G->>GW: aviso
        end
        D->>H: HTTP GET /publicidade/propaganda2.png
        P->>H: HTTP GET /publicidade/propaganda2.png
        GW->>WS: enviarATodos(json)
        WS->>N: WebSocket: o mesmo aviso
        N->>H: img.src = /publicidade/propaganda2.png
    end
    Note over PU: no B, a thread só envia quando o A está fora do ar (parceiroNoAr)
```

**Pontos para explicar:** o aviso leva **só o nome** da imagem; cada cliente baixa o arquivo por HTTP. O navegador não recebe UDP, por isso o GlassFish entra no grupo **no lugar dele** e repassa o aviso por WebSocket (o gateway que o enunciado permite).

### 3.6 Handshake TLS (item 3)

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente<br/>confianca.p12 ou middleware.pem
    participant M as Middleware<br/>middleware.p12 (chave privada)

    C->>M: ClientHello: versões e algoritmos que aceita + parte da troca de chaves
    M-->>C: ServerHello: escolhe TLS 1.3 e TLS_AES_256_GCM_SHA384 + parte da troca de chaves
    M-->>C: Certificado do middleware + assinatura feita com a chave privada
    C->>C: o certificado é o que eu confio? o IP em que conectei está nele (SAN)?
    alt certificado confere
        Note over C,M: os dois calculam a mesma chave de sessão, que nunca passou pela rede
        C->>M: JSON cifrado com AES-256-GCM
        M-->>C: resposta cifrada com AES-256-GCM
    else não confere (servidor falso ou IP fora do certificado)
        C-xM: conexão recusada (SSLHandshakeException)
    end
```

**Pontos para explicar:**
- A **chave privada** fica só no middleware; o cliente só tem o **certificado público**. Quem não tem a chave privada não consegue se passar pelo middleware (passo 3).
- A chave de sessão é **nova a cada conexão**. Mesmo que alguém grave o tráfego, não consegue decifrar depois.
- O cliente antigo, sem TLS, manda JSON puro: o middleware responde com um alerta TLS e fecha (`Unsupported or unrecognized SSL message`).

---

## Resumo: onde cada item do enunciado aparece

| Item | Nível 1 | Nível 2 | Nível 3 |
|---|---|---|---|
| 1. Banco remoto | Bancos A e B (JDBC) | `Util.gravarMensagem`, `carregarMensagensDesktop` | 3.1 (passo 7), 3.4 |
| 2. JSON | rótulos das setas | `Mensagem`, Gson, `json` do Python | 3.1, 3.2 |
| 3. Criptografia | setas TLS e HTTPS | `getContextoTLS`, `criarServerSocketTLS`, `criarServidorHttps` | 3.6 (e o passo 3 de 3.1) |
| 4. Cliente Python | caixa Python | `TerceiroThreads`, `TelaChat` | 3.1 e 3.2 (mesmo caminho, porta base+6) |
| 5. Publicidade | setas multicast e WebSocket | `PublicidadeThreads`, `PublicidadeGateway` | 3.5 |
| 7. Reserva e failover | Middleware B, setas tracejadas | `ReplicacaoThreads`, `replicarMensagem` | 3.1 (passos 9 a 11), 3.3, 3.4 |
