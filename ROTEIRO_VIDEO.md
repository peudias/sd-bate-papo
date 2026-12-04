# Roteiro da videoaula — Trabalho 1 (Evolução da plataforma de bate-papo)

Roteiro do vídeo do Trabalho 1. Cada item é preenchido quando fica pronto no código.

| Item | Situação no roteiro |
|---|---|
| 1. Banco de dados remoto | ✅ pronto |
| 2. JSON | ✅ pronto |
| 7. Middleware reserva e failover | ✅ pronto |
| 4. Cliente em outra linguagem | ✅ pronto |
| 5. Publicidade multicast | ✅ pronto |
| 3. Criptografia (TLS) | ✅ pronto |

---

## 1. O que o professor vai avaliar (13,5 pts)

| Critério | Pts | Na prática |
|---|---|---|
| Explicação das tecnologias, arquitetura e código | 4,5 | **Ensinar a tecnologia antes** de abrir o código (ex.: "o que é JDBC"). Abrir arquivo sem explicar não conta. |
| Demonstração em rede distribuída | 5,0 | Vários computadores, mostrando IPs e onde roda cada coisa. Programas rodando **com a IDE fechada**. |
| Clareza, identificação e participação | 4,0 | **Todos aparecem com o rosto** (câmera sobreposta ou filmagem pelo celular) e cada um explica a parte que fez. |

O enunciado também exige mostrar, rodando ao mesmo tempo, **2 clientes web, 2 clientes desktop Java e 2 clientes da segunda linguagem**, além de **desligar o middleware principal** durante a gravação e mostrar o chat continuando pelo reserva.

---

## 2. Preparação (antes de apertar o REC)

### Rede e computadores

Preencher na hora, com o `ipconfig` de cada máquina:

| Computador | Responsável | IP | O que roda nele |
|---|---|---|---|
| PC 1 | | | Banco A (MySQL) + Middleware A + GlassFish (cliente web + imagens) + clientes |
| PC 2 | | | Banco B (MySQL) + Middleware B + clientes |
| PC 3 | | | Clientes |
| PC 4 / celular | | | Clientes |

O GlassFish fica **no PC do middleware A**: os clientes desktop e Python buscam as imagens em `http://IP-DO-A:8080/`, e o cliente web fala com o A por `127.0.0.1`. Para mostrar o failover, **fechar a janela do middleware A**, e não desligar o PC 1.

- Todos na mesma rede (Wi-Fi da faculdade ou **hotspot do celular**, que o enunciado permite).
- Testar o `ping` entre os computadores antes de gravar.

### Checklist

- [ ] MySQL configurado em cada PC de banco (`banco/configurar_mysql_windows.ps1`, como Administrador).
- [ ] Tabela `mensagens` **vazia nos dois bancos** antes de gravar, para a demonstração começar limpa. Apagar exige o `root` (o usuário `chat` só lê e grava). **Com os middlewares fechados**, porque eles guardam a conversa na memória ao ligar:
  - PC do banco A: `& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p -e "TRUNCATE TABLE chat_sd.mensagens;"`
  - PC do banco B: `& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p -e "TRUNCATE TABLE chat_sd_b.mensagens;"`
- [ ] Certificados gerados **com os IPs dos PCs do middleware A e do B**: `certificados\gerar_certificados.bat IP-DO-A IP-DO-B`. Depois, copiar a pasta `certificados` para **todos** os PCs (o `middleware.p12`, que tem a chave privada, só precisa ir para os PCs dos middlewares).
- [ ] JARs e WAR gerados (*Clean and Build* em cada projeto) e testados pelos `.bat`, **com o NetBeans fechado**. O GlassFish sobe e publica o web pelo `Chat_Client_Web\iniciar-glassfish.bat` (passo a passo completo no `README.md`).
- [ ] Firewall liberado com `liberar_firewall_rede.ps1` (como Administrador) em **todos** os PCs: middleware 6661–6677, GlassFish 8080 e multicast UDP 6690. O MySQL 3306 é liberado pelo `configurar_mysql_windows.ps1`.
- [ ] IPs trocados nos `.bat` (`iniciar-middleware-A.bat`, `iniciar-middleware-B.bat`, `iniciar-desktop.bat`, `iniciar-python.bat`) e no `WEB-INF/servidores.jspf` do cliente web (depois, *Clean and Build* e redeploy no GlassFish).
- [ ] Serviços ativados no painel **dos dois** middlewares (Desktop, Web, Terceiro, Logs e Publicidade).
- [ ] Câmera ligada e com o rosto aparecendo para cada integrante que for falar.
- [ ] Um **ensaio completo** da Parte 9 antes da gravação valendo.
- [ ] Um terminal aberto com o comando de consulta ao banco já digitado.

---

## 3. Estrutura do vídeo

| # | Parte | Quem fala | Tempo aprox. |
|---|---|---|---|
| 0 | Abertura: apresentação do grupo e do objetivo | | 1 min |
| 1 | Infraestrutura: computadores, IPs e o que roda em cada um | | 2 min |
| 2 | Arquitetura do chat (o que já existia da aula) | | 2 min |
| 3 | **Item 1: banco de dados remoto** | | 4 min |
| 4 | Item 2: JSON | | 3 min |
| 5 | Item 7: middleware reserva e failover | | 5 min |
| 6 | Item 4: cliente em outra linguagem | | 4 min |
| 7 | Item 5: publicidade multicast | | 4 min |
| 8 | Item 3: criptografia | | 4 min |
| 9 | Demonstração final: 6 clientes + queda do middleware A | | 5 min |
| 10 | Encerramento | | 30 s |

Total: cerca de **35 minutos**. Se precisar encurtar, reduza as demonstrações das Partes 3 a 8 (a Parte 9 mostra tudo de novo), nunca a explicação da tecnologia.

---

## Parte 0 — Abertura

**Mostrar:** rostos de todos.

**Falar:** nome de cada integrante e qual parte cada um fez. Dizer que o vídeo é do **Trabalho 1: evolução da plataforma de bate-papo** feita em aula: banco de dados, JSON, criptografia, um cliente novo, propaganda por multicast e um middleware reserva.

---

## Parte 1 — Infraestrutura

**Mostrar:** a tabela de computadores e IPs (da seção 2) e o `ipconfig` de cada máquina.

**Falar:** em qual computador está cada banco, cada middleware, o GlassFish e os clientes. Reforçar que são **processos em máquinas diferentes**, conversando pela rede.

---

## Parte 2 — Arquitetura (o que veio da aula)

**Diagramas:** abrir o `docs/ARQUITETURA.md` no GitHub e mostrar o **nível 1** (o sistema inteiro) e o **nível 2** (os serviços do middleware e as classes dos clientes). Nas partes seguintes, cada item tem o seu diagrama de sequência (nível 3).

**Mostrar:** o painel de controle do middleware (ícone na bandeja → "Abrir painel de controle") e, no NetBeans, a pasta `Chat_Middleware_Service/src/main/java/pacote/Threads`.

**Falar:**
- O **middleware** é o centro: todo cliente fala com ele, nunca direto com outro cliente.
- Cada serviço tem uma **porta** e uma **thread**:
  - Desktop: **6661** entrega a conversa e **6662** recebe mensagens (socket TCP).
  - Web: **6663** entrega e **6664** recebe (HTTP).
  - Logs: **6665**.
  - Replicação entre A e B: **6666** (item 7). Terceiro, o cliente Python: **6667** (item 4).
- Os clientes perguntam ao middleware de tempos em tempos (desktop a cada 2 s, web a cada 5 s) se há mensagens novas.
- O middleware guarda a conversa **na memória RAM** (`Util.mensagensDesktop`) para responder rápido sem ler o disco a cada pedido.

---

## Parte 3 — Item 1: banco de dados remoto ✅

### 3.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **Problema:** antes, as mensagens ficavam num arquivo-texto (`RepositorioDesktop.txt`) **dentro da pasta do middleware**. Se o middleware mudasse de máquina, ou se tivéssemos dois middlewares, cada um teria o seu arquivo, e não existiria um lugar central e confiável para os dados.
- **Banco de dados (SGBD):** um servidor especializado em guardar e consultar dados, que **aceita conexões pela rede**. Usamos o **MySQL**, o mesmo da aula.
- **Tabela:** os dados ficam organizados em linhas e colunas. Cada mensagem é uma linha.
- **SQL:** a linguagem para falar com o banco. `INSERT` grava e `SELECT` consulta.
- **JDBC:** a biblioteca do Java para conectar a um banco. O **driver do MySQL** (`mysql-connector-java`) traduz as chamadas do Java para o protocolo do MySQL. A conexão é um endereço do tipo `jdbc:mysql://IP:3306/chat_sd`.
- **Conexão remota:** o MySQL escuta na porta **3306** da rede (configuração `bind-address=0.0.0.0` + regra no firewall). O middleware pode estar em outro computador e só precisa saber o IP do banco.

### 3.2 Mostrar o modelo e os comandos de criação

**Mostrar:** `banco/criar_banco.sql`.

**Falar**, coluna por coluna:

| Coluna | Explicação |
|---|---|
| `id` | identificador único (UUID) de cada mensagem, criado pelo cliente. É a **chave primária**: a mesma mensagem nunca é gravada duas vezes. Vai ser essencial na replicação para o Banco B (item 7). |
| `remetente` | nickname de quem enviou. |
| `destinatario` | `TODOS` (a sala é única). |
| `conteudo` | só o texto digitado, sem formatação. |
| `modo` | `fala`, `grita`, `sussurra`, `xinga` (desktop) ou `diz` (web). |
| `cor` / `avatar` | escolhidos no login. |
| `figurinha` | imagem/GIF enviada junto, ou vazio. |
| `origem` | qual cliente enviou: `desktop` ou `web`. |
| `data_hora` | quando o middleware recebeu, com milissegundos. Define a ordem da conversa. |

Cada coluna é um campo do JSON da mensagem (Parte 4). Antes do item 2 havia uma coluna só, com o HTML pronto.

Mostrar também o `CREATE USER 'chat'@'%'`: um usuário só para o middleware, com permissão apenas de `SELECT` e `INSERT`, e o `'%'` libera o acesso de **qualquer computador da rede**.

Se der tempo, mostrar `banco/configurar_mysql_windows.ps1`, o script que prepara o MySQL em qualquer PC do grupo (porta 3306 aberta para a rede e firewall liberado).

### 3.3 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, fluxo 3.1 (passo 7: gravar no banco) e fluxo 3.4 (carregar do banco ao ligar).

Abrir no NetBeans, nesta ordem. As linhas podem mudar com os próximos itens; procure pelos comentários `// Item 1`.

1. **`Chat_Middleware_Service/pom.xml`**
   - a dependência `mysql-connector-java` (o driver JDBC);
   - o `maven-dependency-plugin`, que copia o driver para `target/lib` para o `java -jar` funcionar **sem a IDE**.
2. **`Util.java`**
   - `servidorBanco`, `usuarioBanco` e `senhaBanco`: para onde o middleware se conecta.
   - `conectarBanco()`: monta o endereço `jdbc:mysql://...` e abre a conexão (igual ao `exemplo-db` da aula).
   - `carregarMensagensDesktop()`: ao iniciar, faz `SELECT ... order by data_hora` e coloca a conversa na RAM. **Antes lia o txt.**
   - `gravarMensagem()`: faz o `INSERT` e **só depois** adiciona na RAM. Se o banco falhar, o cliente recebe erro e a mensagem não aparece para ninguém, ou seja, nada é exibido sem estar salvo. O `synchronized` garante que o banco e a RAM fiquem na mesma ordem quando várias mensagens chegam ao mesmo tempo. O `insert ignore` não grava de novo uma mensagem cujo `id` já existe.
3. **`DesktopRecepcaoThreads.java` e `WebRecepcaoThreads.java`**: onde antes havia o `FileWriter` gravando no txt, agora há a chamada `Util.receberMensagem(json, "desktop")` (ou `"web"`), que grava no banco.
4. **`Run.java`**: o IP do banco é passado ao iniciar, pelo `java -jar`. Sem argumento, usa `localhost`.
5. **`iniciar-middleware-A.bat`**: a linha `set BANCO_IP=...` define esse IP (o item 7 acrescentou os outros parâmetros).

**Frase para fechar o código:** os clientes continuam pedindo a conversa ao middleware, que responde da RAM. O banco é lido uma vez, ao iniciar, e gravado a cada mensagem nova.

### 3.4 Demonstração

1. **Tabela vazia.** No terminal:
   ```
   mysql -u chat -p -e "select remetente, modo, conteudo, origem, data_hora from chat_sd.mensagens order by data_hora"
   ```
2. **Middleware apontando para o banco em outro computador** (mostra a conexão remota). No PC do middleware, com o NetBeans fechado:
   ```
   iniciar-middleware-A.bat   (com set BANCO_IP=<IP do PC do banco>)
   ```
   Ativar os serviços Desktop e Web no painel.
3. Trocar algumas mensagens entre um **cliente desktop** e um **cliente web**.
4. Rodar de novo o `select`: as mensagens aparecem, com `desktop` / `web` na coluna `origem`.
5. **Prova da persistência:** fechar o middleware e **todos** os clientes, abrir tudo de novo e mostrar que a conversa continua lá, vinda do banco.
6. Mostrar a pasta do middleware: **não existe mais** o `RepositorioDesktop.txt`.

---

## Parte 4 — Item 2: comunicação em JSON ✅

### 4.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **Problema:** antes, cada cliente montava um **HTML pronto** (`<img ...><font color='blue'><b>pedro</b></font> fala: oi<br>`) e o middleware só guardava e repassava esse texto. O middleware não sabia quem tinha mandado nem o que foi dito, e um cliente em outra linguagem (item 4) teria que entender o HTML montado pelo Java.
- **Protocolo:** a regra combinada de como as mensagens são escritas, para que programas diferentes se entendam.
- **JSON** (JavaScript Object Notation): um formato de **texto** para representar dados com pares `"campo": valor`, listas `[ ]` e objetos `{ }`. É legível por pessoas e toda linguagem tem biblioteca para ler e escrever, o que garante a **interoperabilidade**.
- **Serialização:** transformar um objeto da memória (ex.: um `Mensagem` do Java) em texto JSON para mandar pela rede.
- **Desserialização:** o caminho contrário: texto JSON recebido → objeto.
- **Separação entre dados e apresentação:** o JSON leva **só os dados**. Cada cliente decide como exibir (o desktop com o seu HTML do Swing, o web com o seu HTML, o cliente novo com a sua tela).
- Usamos a biblioteca **Gson** (do Google): `gson.toJson(objeto)` serializa e `gson.fromJson(texto, Classe.class)` desserializa.

### 4.2 Mostrar o formato do protocolo

Três tipos de mensagem, identificados pelo campo `tipo`:

**Cliente → middleware**, uma mensagem nova:
```json
{"tipo":"MENSAGEM","id":"3f2a9c1e-...","remetente":"pedro","destinatario":"TODOS",
 "conteudo":"oi pessoal","modo":"fala","cor":"blue","avatar":"AvatarHomem.png",
 "figurinha":null,"origem":"desktop"}
```
- `id`: UUID criado **pelo cliente**. É a mesma identificação no cliente, no middleware e no banco, e impede duplicação.
- `modo`: `fala`, `grita`, `sussurra`, `xinga` (desktop) ou `diz` (web).
- `destinatario`: `TODOS` (sala única; o campo já deixa o protocolo pronto para mensagens privadas).
- O **middleware** completa `origem` (pelo serviço que recebeu) e `dataHora` (pelo relógio dele).

**Middleware → cliente**, a confirmação:
```json
{"tipo":"RESPOSTA","status":"OK","id":"3f2a9c1e-..."}
```
`status` é `OK` ou `ERRO` (antes era só o texto "OK").

**Middleware → cliente**, a conversa:
```json
{"tipo":"CONVERSA","mensagens":[ {...}, {...} ]}
```

**Dica para o vídeo:** com o middleware rodando, abrir `http://localhost:6663/mensagens` no navegador mostra a conversa em JSON, ao vivo.

### 4.3 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, fluxos 3.1 (serializar e desserializar a mensagem) e 3.2 (a conversa em JSON).

Procure pelos comentários `// Item 2`.

1. **`Mensagem.java`**: a classe com os campos do JSON. Existe uma cópia igual em cada projeto (middleware, desktop e web), porque são programas separados que só combinam o formato do texto.
2. **`pom.xml` dos 3 projetos**: a dependência do `gson`.
3. **Middleware, `Util.java`**
   - `receberMensagem()`: **desserializa** (`gson.fromJson`), confere os campos obrigatórios, completa `origem` e `dataHora`, grava e devolve o JSON de resposta.
   - `lerMensagensDesktop()`: **serializa** a lista da RAM no JSON `CONVERSA` (`gson.toJsonTree`).
   - `gerarResposta()`: monta o JSON `RESPOSTA`.
   - A RAM agora guarda objetos `Mensagem` (antes eram strings de HTML).
4. **Middleware, `DesktopRecepcaoThreads` / `WebRecepcaoThreads`**: recebem o texto JSON e respondem com o JSON de resposta. No web, com o cabeçalho `Content-Type: application/json`.
5. **Desktop, `frmChat.java`**
   - `gerarAndEnviarMsg()`: monta o objeto `Mensagem` e **serializa** (`gson.toJson`). Os códigos de emoji (`:-)`, `<3`...) viram o próprio caractere do emoji no texto.
   - `montarHtml()`: **desserializa** a conversa e monta o HTML da tela. Os modos (grita em maiúsculas, xinga em vermelho...) agora são aplicados **na hora de exibir**.
   - `escaparHtml()`: como o conteúdo agora é texto puro, `<` e `>` são trocados por `&lt;` e `&gt;`. Assim ninguém consegue digitar HTML no chat e alterar a tela dos outros (antes isso era possível).
6. **Web, `mensagem.jsp`** (serializa e envia) e **`conversa.jsp`** (desserializa e monta o HTML).
7. **Detalhe técnico, se der tempo:** no socket do desktop, a conversa passou de `writeUTF`/`readUTF` para `writeObject`/`readObject`, porque o `writeUTF` só aceita até 64 KB, e a conversa em JSON passa disso depois de algumas centenas de mensagens.

### 4.4 Demonstração

1. Mandar mensagens do desktop nos 4 modos (fala, grita, sussurra, xinga), com emoji e figurinha, e do web com figurinha.
2. Abrir `http://<IP do middleware>:6663/mensagens` no navegador: mostrar o JSON da conversa e apontar os campos.
3. Mostrar a tabela no banco, com cada campo numa coluna:
   ```
   mysql -u chat -p -e "select remetente, modo, conteudo, figurinha, origem, data_hora from chat_sd.mensagens order by data_hora"
   ```
4. Mostrar que o desktop e o web exibem a mesma conversa, cada um com o seu visual, a partir do mesmo JSON.
5. Opcional: digitar `<h1>oi</h1>` no chat e mostrar que aparece como texto, sem virar título.

## Parte 5 — Item 7: middleware reserva e failover ✅

### 5.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **Problema:** com um middleware só, se ele cair, o chat inteiro para. Ele é um **ponto único de falha**.
- **Redundância:** ter um segundo servidor pronto para assumir. Aqui, o **middleware A (principal)** e o **middleware B (reserva)**, cada um com o **seu próprio banco** (Banco A = `chat_sd`, Banco B = `chat_sd_b`).
- **Replicação contínua:** toda mensagem que o A recebe é repassada **na hora** ao B, que grava no Banco B. Não é um backup de tempos em tempos: os dois bancos ficam com a mesma conversa o tempo todo.
- **Replicação síncrona:** o A só responde `OK` ao cliente **depois** de mandar ao B. Assim, uma mensagem confirmada ao usuário já está nos dois bancos, e continua disponível se o A cair logo em seguida.
- **Consistência / idempotência:** cada mensagem tem um `id` (UUID). Como o `id` é a chave primária e usamos `insert ignore`, a mesma mensagem pode chegar duas vezes que só é gravada uma vez.
- **Failover:** a troca automática para o reserva. Cada cliente conhece **os dois endereços**, tenta o A e, se ele não responder (ao abrir ou no meio do uso), passa sozinho para o B, sem o usuário fazer nada.
- **Sincronização ao ligar:** quando um middleware liga, ele pede ao outro a conversa inteira e grava o que faltar. Serve para o B que liga depois do A e para o A que volta depois de ter caído.

**Mostrar** o desenho do enunciado: clientes → A → Banco A; A → B (replicação a cada mensagem); B → Banco B; linha tracejada dos clientes até o B.

### 5.2 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, fluxos 3.1 (passos 9 a 11: replicação), 3.3 (failover) e 3.4 (sincronização ao ligar).

Procure pelos comentários `// Item 7`.

1. **Middleware, `Run.java`**: os parâmetros do `java -jar`: nome (A/B), porta base, IP do banco, nome do banco e o endereço do outro middleware.
2. **`iniciar-middleware-A.bat` e `iniciar-middleware-B.bat`**: o mesmo `.jar` vira A ou B só pelos parâmetros (`set NOME=`, `set PORTA=`, `set BANCO=`, `set PARCEIRO=`).
3. **Middleware, `Util.java`**
   - `definirPortas()`: todas as portas são contadas a partir da porta base (A: 6661–6667, B: 6671–6677 no teste em um PC só).
   - `receberMensagem()`: depois de gravar, chama `replicarMensagem()` **antes** de responder OK.
   - `replicarMensagem()`: manda o JSON da mensagem por HTTP POST para `http://parceiro:6666/replicacao`. Se o parceiro estiver fora, registra no log e o chat continua.
   - `receberReplica()`: grava a mensagem que veio do outro middleware **sem repassar de novo** (senão A e B ficariam mandando a mesma mensagem um para o outro).
   - `sincronizarComParceiro()`: ao ligar, faz GET em `/replicacao` no parceiro e grava o que faltar.
4. **Middleware, `Threads/ReplicacaoThreads.java`**: o serviço da porta **6666**, no mesmo molde do `WebRecepcaoThreads`. POST recebe uma mensagem; GET entrega a conversa. Liga sozinho, sem botão, para o parceiro sempre conseguir replicar.
5. **Desktop, `Util.conectar()`**: a lista `servidores` com os dois endereços. Tenta o servidor em uso com timeout de 2 s; se falhar, tenta o outro e passa a usá-lo. O `frmChat` usa esse método para buscar a conversa e para enviar, e mostra no **título** qual middleware está atendendo.
6. **Web, `WEB-INF/servidores.jspf`**: a mesma ideia em JSP, com a função `abrirConexao()`, usada pelo `conversa.jsp` e pelo `mensagem.jsp`. A conversa mostra "conectado ao middleware A/B".

### 5.3 Demonstração

1. Mostrar os **dois middlewares** rodando (A num PC, B no outro), cada um com o seu painel: "Painel de Controle - Middleware A" e "... B". Ativar Desktop e Web nos dois.
2. Abrir os clientes. O título do desktop e a página web mostram **"conectado ao middleware A"**.
3. Trocar mensagens e mostrar **os dois bancos** com a mesma conversa:
   ```
   mysql -u chat -p -e "select remetente, conteudo, data_hora from chat_sd.mensagens order by data_hora"
   mysql -h <IP do PC do B> -u chat -p -e "select remetente, conteudo, data_hora from chat_sd_b.mensagens order by data_hora"
   ```
4. **Derrubar o A:** fechar a janela preta do `iniciar-middleware-A.bat`.
5. Em poucos segundos os clientes mostram **"conectado ao middleware B"**, sem ninguém clicar em nada. A conversa antiga continua na tela, vinda do Banco B.
6. Continuar conversando entre desktop, web (e o cliente novo): o B recebe, distribui e grava no Banco B.
7. Opcional: religar o A e mostrar que ele busca no B as mensagens que perdeu (o `select` no Banco A volta a ter tudo).

## Parte 6 — Item 4: cliente em outra linguagem ✅

### 6.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **Objetivo:** provar a **interoperabilidade**: um programa em outra linguagem conversa com o mesmo middleware Java e com os clientes Java, porque todos seguem o mesmo protocolo (o JSON do item 2).
- **Python:** linguagem interpretada, muito usada e simples de ler. O cliente roda com `python cliente_chat.py`, sem compilar.
- **Tkinter:** a biblioteca gráfica que já vem com o Python (janelas, botões, campos de texto). Equivale ao Swing do Java.
- **Socket TCP puro ("socket bruto"):** uma conexão TCP onde trafegam só **bytes**. Quem combina o significado desses bytes é o protocolo da aplicação.
- **Por que um serviço novo no middleware:** o cliente desktop usa `ObjectOutputStream`, que é a **serialização própria do Java**. O Python não entende esse formato. Então o "Serviço Terceiro" fala **texto UTF-8 com JSON**, que qualquer linguagem entende.
- **Protocolo em linhas:** cada conexão leva **uma linha de JSON** e recebe **uma linha de JSON** de volta. O `
` marca onde a mensagem termina, porque o TCP é um fluxo contínuo de bytes e não separa mensagens sozinho.
  - `{"tipo":"BUSCAR"}` → `{"tipo":"CONVERSA","mensagens":[...]}`
  - `{"tipo":"MENSAGEM",...}` → `{"tipo":"RESPOSTA","status":"OK","id":"..."}`
- **Threads na interface gráfica:** a busca da conversa roda numa **thread separada**, para a janela não travar esperando a rede. Como o Tkinter só pode ser alterado pela thread principal, a thread de rede coloca a resposta numa **fila** (`queue`) e a tela retira de lá a cada 200 ms.

### 6.2 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, nível 2.2 (as threads e a fila do cliente Python).

Procure pelos comentários `Item 4`.

1. **Middleware, `Threads/TerceiroThreads.java`**: o `ServerSocket` da porta **6667**, no molde do `DesktopRecepcaoThreads`. Lê uma linha com `BufferedReader` em UTF-8, olha o campo `tipo` e:
   - `BUSCAR`: responde `Util.lerMensagensDesktop()` (o mesmo JSON que o web recebe);
   - `MENSAGEM`: chama `Util.receberMensagem(json, "python")`, o **mesmo caminho** dos outros clientes. Grava no banco e replica para o B.
2. **Middleware, `PainelDeControle.java`**: o botão **"Serviço Terceiro"**, que já existia, agora liga e desliga esse serviço.
3. **`Chat_Client_Python/cliente_chat.py`**
   - `conectar()`: abre o socket no middleware em uso e, se ele não responder, tenta o outro. É o mesmo failover do item 7 nos clientes Java.
   - `enviar_requisicao()`: `json.dumps` (**serialização**) + `
`, envia, lê até o `
` e faz `json.loads` (**desserialização**).
   - `TelaLogin`: nickname, cor e avatar, como no desktop.
   - `TelaChat.buscar_conversa()`: a thread que pergunta a conversa a cada 1 s.
   - `TelaChat.mostrar_conversa()`: monta a conversa com avatar, nickname colorido e os modos (grita maior, sussurra pequeno e itálico, xinga vermelho e sublinhado) e as figurinhas. O texto entra como **texto puro**, então não há risco de alguém injetar HTML.
   - `TelaChat.enviar()`: monta a mensagem com **os mesmos campos** da classe `Mensagem` do Java e `origem = "python"`.
   - `carregar_imagem()`: baixa os avatares e figurinhas por HTTP do GlassFish, como o desktop.
4. **`iniciar-python.bat`**: abre o cliente sem IDE, com os endereços do A e do B.

### 6.3 Demonstração

1. No painel do middleware, ativar **Serviço Terceiro** (no A e no B).
2. Abrir **2 clientes Python** (`iniciar-python.bat` duas vezes), mais um desktop e um web.
3. Mandar mensagens do Python nos 4 modos, com figurinha, e mostrar que aparecem no desktop e no web. Depois responder do desktop e do web e mostrar que aparece no Python.
4. Mostrar no banco a coluna `origem` com `python`:
   ```
   mysql -u chat -p -e "select remetente, conteudo, origem from chat_sd.mensagens order by data_hora"
   ```
5. (Item 7) Derrubar o A e mostrar que o título do Python também passa para "conectado ao middleware B".

## Parte 7 — Item 5: publicidade sincronizada por multicast ✅

### 7.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **UDP:** protocolo de transporte **sem conexão**. Manda pacotes (datagramas) soltos, sem confirmação de entrega. É mais leve que o TCP e serve bem para avisos curtos, onde perder um de vez em quando não faz mal (o próximo chega em 10 s).
- **Unicast x broadcast x multicast:**
  - unicast: de um para um (o que o chat usa);
  - broadcast: de um para **todos** da rede;
  - **multicast:** de um para **um grupo** de interessados.
- **Grupo multicast:** um endereço especial, na faixa 224.0.0.0 a 239.255.255.255. Usamos **230.0.0.10, porta UDP 6690**. Quem quer receber "entra no grupo" (`joinGroup`), e a rede entrega **uma cópia do mesmo pacote** a todos os membros ao mesmo tempo. É isso que deixa a propaganda **sincronizada**.
- **TTL (time to live):** quantos roteadores o pacote pode atravessar. Na rede local basta 1.
- **O aviso não leva a imagem, só o nome dela**, em JSON: `{"tipo":"PUBLICIDADE","arquivo":"propaganda2.png","middleware":"A"}`. Cada cliente baixa o arquivo por **HTTP** na pasta pública `/publicidade` do GlassFish. O pacote fica pequeno, e trocar uma propaganda é só trocar o arquivo na pasta.
- **O problema do navegador:** o JavaScript do navegador **não consegue** receber UDP nem entrar em grupo multicast. A solução, permitida pelo enunciado, é um **gateway**: um programa no servidor web que entra no grupo no lugar do navegador e repassa o aviso por **WebSocket**.
- **WebSocket:** uma conexão que fica **aberta** entre o navegador e o servidor. Assim o servidor **empurra** a mensagem na hora em que ela chega, sem a página ficar perguntando de tempos em tempos (como a `conversa.jsp` faz).

**Desenho para mostrar:**
```
Middleware A ──(multicast UDP 230.0.0.10:6690, a cada 10 s)──► cliente desktop (Java)
                                                           ──► cliente Python
                                                           ──► gateway no GlassFish ──(WebSocket)──► navegadores
Cada cliente baixa a imagem por HTTP:  http://<GlassFish>:8080/publicidade/propaganda2.png
```

### 7.2 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, fluxo 3.5 (multicast, gateway e WebSocket).

Procure pelos comentários `Item 5`.

1. **Pasta `publicidade/`**: as imagens. Uma delas, `propaganda5.gif`, é um **GIF animado** (o carrinho do Qual Atacarejo entrando). Elas ficam copiadas em `docroot/publicidade` no GlassFish, que é a pasta pública do servidor web.
2. **Middleware, `Util.java`**: `grupoMulticast`, `portaMulticast`, `intervaloPublicidade` (10 s) e a lista `PROPAGANDAS`.
3. **Middleware, `Threads/PublicidadeThreads.java`**: o laço que, a cada intervalo, monta o JSON e faz `MulticastSocket.send()` para o grupo.
   - **Integração com o item 7:** o A sempre envia. O B só envia quando `Util.parceiroNoAr()` diz que o A caiu, para os clientes não receberem dois avisos diferentes.
4. **Middleware, `PainelDeControle.java`**: o botão **Serviço Publicidade** liga e desliga a thread.
5. **Desktop, `frmChat.java`**
   - `receberPublicidade()`: `MulticastSocket` + `joinGroup`, fica parado no `receive()` esperando o aviso, baixa a imagem pela URL e mostra no `lblPublicidade`.
   - `montarEspacoPublicidade()`: coloca o espaço da propaganda no topo, sem mexer na tela gerada pelo NetBeans.
6. **Python, `cliente_chat.py`, `receber_publicidade()`**: a mesma coisa com o módulo `socket`: `bind` na porta 6690, `IP_ADD_MEMBERSHIP` para entrar no grupo e `recvfrom`. A imagem entra no topo da janela.
   - O Tkinter só mostra o 1º quadro de um GIF. Por isso `carregar_quadros()` lê cada quadro (`format="gif -index N"`) e `animar()` troca um por um com `after`. No desktop e no web o GIF anima sozinho (`ImageIcon` e `<img>`).
7. **Web, o gateway**
   - `PublicidadeGateway.java`: um `@WebListener` que o GlassFish inicia junto com a aplicação. Ele entra no grupo multicast e, a cada aviso, chama `PublicidadeWebSocket.enviarATodos()`.
   - `PublicidadeWebSocket.java`: o `@ServerEndpoint("/publicidade")`. Guarda os navegadores conectados e repassa o JSON a todos.
   - `publicidade.jsp`: o JavaScript abre o `new WebSocket(...)` e, no `onmessage`, faz `JSON.parse` e troca o `src` da imagem. Entra no `chat.jsp` como mais um iframe.
8. **`liberar_firewall_rede.ps1`**: libera a porta UDP 6690 (e as do chat) no Firewall do Windows.

### 7.3 Demonstração

1. Deixar lado a lado: **desktop, web e Python** (de preferência em PCs diferentes).
2. No painel do middleware A, ativar **Serviço Publicidade**.
3. Mostrar a propaganda **trocando ao mesmo tempo** nos três tipos de cliente, a cada 10 s, inclusive o GIF animado. Na janela preta do middleware aparece `PublicidadeThreads: enviado propagandaX.png` no mesmo momento.
4. Mostrar a pasta `publicidade` e abrir `http://<IP do GlassFish>:8080/publicidade/propaganda1.png` no navegador: é um arquivo comum servido por HTTP.
5. (Item 7) Ativar a publicidade também no B e derrubar o A: depois de alguns segundos, o B assume os avisos e as propagandas continuam trocando.

## Parte 8 — Item 3: criptografia com TLS ✅

### 8.1 Ensinar a tecnologia (antes do código)

**Falar:**
- **O problema:** sem criptografia, o JSON das mensagens passa pela rede como texto. Qualquer um na mesma rede (Wi-Fi, hotspot) consegue ler a conversa com um programa como o Wireshark, ou até se passar pelo middleware.
- **Criptografia simétrica (AES):** a mesma chave cifra e decifra. É rápida, mas os dois lados precisam ter a chave sem que ninguém a veja no caminho.
- **Criptografia assimétrica (RSA):** um par de chaves. A **pública** pode ser distribuída; o que só a **privada** consegue fazer prova a identidade do dono. Resolve o problema de combinar a chave sem expô-la.
- **AES-GCM:** o modo do AES que, além de cifrar, coloca um "lacre" (tag de autenticação). Se alguém alterar um byte no caminho, o lacre não confere e a mensagem é descartada. Por isso é chamada de **criptografia autenticada**.
- **Certificado:** um arquivo com a chave pública do servidor, o nome dele e **para quais IPs ele vale**. Nós geramos o nosso com o `keytool` do JDK (certificado autoassinado, como uma autoridade certificadora própria do grupo).
- **TLS** (o "S" do HTTPS) junta tudo isso. No começo de cada conexão acontece o **handshake**:
  1. o cliente pede a conexão segura;
  2. o middleware mostra o **certificado**;
  3. o cliente confere se confia nele e se o IP está no certificado; se não, **recusa**;
  4. os dois combinam uma **chave de sessão nova** (troca de chaves), sem que ela passe pela rede;
  5. a partir daí, todo o tráfego é cifrado com **AES-256-GCM**.
- **Por que TLS e não um AES "feito à mão":** o enunciado pede para não inventar algoritmo, e o TLS é o padrão da internet. Escolhemos o TLS 1.3, que já usa o AES-GCM por dentro: `TLS_AES_256_GCM_SHA384`.
- **Gerenciamento de chaves:** a **chave privada** fica só nos middlewares (`middleware.p12`). Os clientes recebem só o **certificado público** (`confianca.p12` para Java, `middleware.pem` para Python). Os arquivos **não vão para o GitHub** (`.gitignore`): cada instalação gera os seus.

**Desenho para mostrar:**
```
                    certificado público (confia)            chave privada + certificado
Desktop (Java) ──TLS: ObjectStream + JSON──┐
GlassFish (web) ──HTTPS: JSON─────────────┼──► Middleware A ──HTTPS (replicação)──► Middleware B
Python ──TLS: JSON (módulo ssl)───────────┘
Navegador ──HTTP 8080 ou HTTPS 8181──► GlassFish        Multicast UDP: só o nome da propaganda (público)
```

**O que fica fora do TLS, e por quê (falar):**
- **Multicast da publicidade:** é UDP, e o TLS só funciona sobre TCP. Ele carrega apenas o nome de uma imagem pública, nenhuma conversa.
- **Navegador ↔ GlassFish:** o trecho que o enunciado pede é cliente ↔ middleware, e no cliente web quem conversa com o middleware é o GlassFish, já por HTTPS. Se quiser, o navegador também pode abrir pelo HTTPS do GlassFish (`https://IP:8181/Chat_Client_Web/`); a publicidade passa a usar **WSS** (WebSocket com TLS) sozinha. O navegador avisa que o certificado do GlassFish é próprio.

### 8.2 Mostrar o código

**Diagrama:** `docs/ARQUITETURA.md`, fluxo 3.6 (handshake TLS).

Procure pelos comentários `Item 3`.

1. **`certificados/gerar_certificados.bat`**: os três comandos do `keytool`:
   - `-genkeypair`: cria o par de chaves RSA 2048 e o certificado, com os IPs no campo **SAN**;
   - `-exportcert`: exporta só o certificado público;
   - `-importcert`: monta o arquivo de confiança dos clientes Java.
2. **Middleware, `Util.java`**
   - `getContextoTLS()`: carrega a chave privada (`KeyManagerFactory`) e o certificado de confiança (`TrustManagerFactory`) e cria o `SSLContext`.
   - `criarServerSocketTLS()`: substitui o `new ServerSocket()`. Usado em `DesktopEnvioThreads`, `DesktopRecepcaoThreads` e `TerceiroThreads`.
   - `criarServidorHttps()`: substitui o `HttpServer.create()`. Usado em `WebEnvioThreads`, `WebRecepcaoThreads`, `LogRecepcaoThreads` e `ReplicacaoThreads`.
   - `replicarMensagem()` e `sincronizarComParceiro()`: `HttpsURLConnection`, então a cópia A → B também é cifrada.
   - `mostrarTLS()`: escreve no console a versão e os algoritmos combinados.
   - **Ponto importante:** o resto do código **não mudou**. O `ObjectOutputStream`, o JSON e o banco continuam iguais; o TLS fica "por baixo", no socket.
3. **Middleware, `Run.java`**: carrega os certificados ao ligar e avisa se eles não existirem.
4. **Desktop, `Util.java`**: `getContextoTLS()` com o `confianca.p12` e o `conectar()` criando um `SSLSocket`, com a conferência do IP (`setEndpointIdentificationAlgorithm("HTTPS")`) e o `startHandshake()`.
5. **Web, `WEB-INF/servidores.jspf`**: `getFabricaTLS()` lê o `WEB-INF/confianca.p12`, e o `abrirConexao()` passa a usar `https://`.
6. **Python, `cliente_chat.py`**: `ssl.create_default_context(cafile="middleware.pem")` e, no `conectar()`, o `wrap_socket()` que "embrulha" o socket TCP no TLS.

### 8.3 Demonstração

1. Mostrar o certificado: `keytool -list -v -keystore certificados\middleware.p12 -storepass sdchat2026`. Apontar o dono (CN), a validade e os IPs (SubjectAlternativeName).
2. Mandar uma mensagem de cada tipo de cliente e mostrar a janela preta do middleware:
   `TLS desktop 192.168.x.x: TLSv1.3 TLS_AES_256_GCM_SHA384`, e o mesmo para `web` e `python`.
3. Mostrar no console do Python a linha `TLS com o middleware A: TLSv1.3 TLS_AES_256_GCM_SHA384`.
4. **Cliente sem criptografia é recusado:** abrir o cliente desktop **antigo da aula** (sem TLS) apontando para o middleware. Ele não consegue conversar ("Servidor em manutenção"), e o middleware mostra `Unsupported or unrecognized SSL message`.
5. (Opcional, impressiona) **Wireshark** na placa de rede: filtrar `tcp.port == 6667` e mandar uma mensagem pelo Python. Aparece `TLSv1.3 Application Data` com bytes ilegíveis, em vez do JSON.
6. (Item 7) Derrubar o A: os clientes passam para o B, também por TLS (`TLS ... ` aparece na janela do B).

---

## Parte 9 — Demonstração final: tudo junto ✅

As partes anteriores mostram cada item separado. Aqui é **uma sequência só, sem cortes**, com tudo funcionando ao mesmo tempo. É a parte que prova o "Demonstração em rede distribuída" (5 pts).

### 9.1 Montagem (antes de apertar o REC)

**Onde fica cada janela** (exemplo com 2 PCs; com mais PCs, espalhar os clientes):

| PC | Janelas abertas |
|---|---|
| PC 1 (A + GlassFish) | janela do **middleware A**, `desktop 1`, `python 1`, `web 1` (navegador) |
| PC 2 (B) | janela do **middleware B**, `desktop 2`, `python 2`, `web 2` (navegador) |
| Qualquer PC | um terminal com as consultas aos dois bancos já digitadas (abaixo) |

**Nicknames que dizem o tipo de cliente**, para quem assiste saber quem mandou o quê: `ana-desktop`, `bia-desktop`, `caio-web`, `duda-web`, `edu-python`, `fabi-python` (troque pelos nomes do grupo).

**Consultas prontas no terminal.** O usuário `chat` acessa os dois bancos pela rede (troque os IPs):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u chat -pchat123 -h IP-DO-A -e "SELECT COUNT(*) AS banco_A FROM chat_sd.mensagens; SELECT remetente, conteudo, origem FROM chat_sd.mensagens ORDER BY data_hora DESC LIMIT 6;"
```
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u chat -pchat123 -h IP-DO-B -e "SELECT COUNT(*) AS banco_B FROM chat_sd_b.mensagens; SELECT remetente, conteudo, origem FROM chat_sd_b.mensagens ORDER BY data_hora DESC LIMIT 6;"
```

**Tela:** se cada PC for filmado separado, combinar quem grava qual tela. Se for uma gravação só, deixar as janelas lado a lado, sem sobrepor a área da propaganda.

### 9.2 Sequência (cerca de 5 minutos)

| # | Fazer | Falar | Comprova |
|---|---|---|---|
| 1 | Mostrar as 6 janelas de clientes e as janelas dos dois middlewares. | "São 2 clientes de cada tipo, em computadores diferentes, ligados aos dois middlewares." | 6 instâncias, rede distribuída |
| 2 | Cada cliente manda uma mensagem, um de cada vez: `ana-desktop` grita, `caio-web` manda figurinha, `edu-python` sussurra, e assim por diante. | "A mensagem do Python aparece no web e no desktop, e vice-versa." | comunicação entre todos os tipos, JSON |
| 3 | Esperar a troca da propaganda (até 10 s) e apontar os três tipos de cliente. | "A propaganda trocou no mesmo instante em todos, por um aviso multicast do middleware A." | publicidade sincronizada |
| 4 | Mostrar a janela do **A** (`TLS desktop ...`, `TLS web ...`, `TLS python ...`) e a do **B** (`TLS replicacao ...`). | "Cada mensagem chegou cifrada com TLS 1.3 e AES-256-GCM, e foi copiada para o B também cifrada." | criptografia, replicação |
| 5 | Rodar as duas consultas: mesma contagem e as mesmas mensagens nos dois bancos. | "O banco A está no PC 1 e o banco B no PC 2. A mesma mensagem está nos dois, sem duplicar, porque o id (UUID) é a chave." | banco remoto, dois bancos, consistência |
| 6 | **Fechar a janela do middleware A.** | "Agora o servidor principal caiu." | queda do principal |
| 7 | Mostrar os clientes: os títulos e a página web passam para "conectado ao middleware **B**". | "Ninguém trocou nada à mão: cada cliente conhece os dois endereços e passou sozinho para o reserva." | failover automático |
| 8 | Mandar novas mensagens de um desktop, um web e um Python. | "O chat continua entre todos os tipos de cliente, agora pelo B." | continuidade no reserva |
| 9 | Rodar a consulta do **banco B**: as mensagens novas estão lá. Mostrar a janela do B com `TLS desktop/web/python`. | "O B recebe, guarda no banco dele e distribui, também com TLS." | B persiste e distribui |
| 10 | Esperar a próxima propaganda (o B assume em alguns segundos). | "A propaganda continua: o B percebeu que o A caiu e passou a enviar os avisos." | publicidade continua no reserva |
| 11 | *(Opcional)* Abrir o middleware A de novo. Mostrar `N mensagens conferidas com IP-DO-B`. | "Ao voltar, o A busca no B o que perdeu. Os clientes ficam no B, que está funcionando; só voltam ao A se o B cair." | recuperação do principal |

**Antes do passo 6, a Publicidade precisa estar ativada também no B** (painel do B), senão o passo 10 não acontece.

### 9.3 Conferência: exigências do enunciado → momento do vídeo

| Exigência (enunciado, pág. 6) | Onde aparece |
|---|---|
| 2 clientes web, 2 desktop e 2 da segunda linguagem ao mesmo tempo | 9.2, passo 1 |
| Comunicação entre eles | passos 2 e 8 |
| Banco remoto | Parte 3 e passo 5 |
| JSON | Parte 4 e passo 2 |
| Criptografia | Parte 8 e passo 4 |
| Propagandas sincronizadas | Parte 7 e passos 3 e 10 |
| Dois middlewares e dois bancos | passos 4 e 5 |
| Desligar o principal e comprovar a continuidade no reserva | passos 6 a 10 |
| Programas rodando sem IDE | mostrar os `.bat` abertos e o NetBeans fechado (Parte 1) |
| Vários computadores, com IPs | Parte 1 e passo 1 |

## Parte 10 — Encerramento

**Falar (cerca de 30 s):**
- Resumo: o chat da aula ganhou banco MySQL na rede, protocolo JSON, criptografia TLS, um cliente em Python, publicidade por multicast e um middleware reserva com replicação e failover. Os seis itens foram implementados e mostrados funcionando juntos.
- Onde está o material: código-fonte, scripts dos bancos, certificados e o guia de implantação (`README.md`) no repositório entregue.
- Agradecimento e o nome de cada integrante de novo.
