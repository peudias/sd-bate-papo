# Roteiro da videoaula — Trabalho 1 (Evolução da plataforma de bate-papo)

Roteiro do vídeo do Trabalho 1. Cada item é preenchido quando fica pronto no código.

| Item | Situação no roteiro |
|---|---|
| 1. Banco de dados remoto | ✅ pronto |
| 2. JSON | ⏳ a preencher |
| 7. Middleware reserva e failover | ⏳ a preencher |
| 4. Cliente em outra linguagem | ⏳ a preencher |
| 5. Publicidade multicast | ⏳ a preencher |
| 3. Criptografia | ⏳ a preencher |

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
| PC 1 | | | Banco A (MySQL) + Middleware A |
| PC 2 | | | Banco B (MySQL) + Middleware B |
| PC 3 | | | GlassFish (cliente web + imagens) + clientes |
| PC 4 / celular | | | Clientes |

- Todos na mesma rede (Wi-Fi da faculdade ou **hotspot do celular**, que o enunciado permite).
- Testar o `ping` entre os computadores antes de gravar.

### Checklist

- [ ] MySQL configurado em cada PC de banco (`banco/configurar_mysql_windows.ps1`, como Administrador).
- [ ] Tabela `mensagens` **vazia** antes de gravar, para a demonstração começar limpa.
- [ ] JARs gerados (*Clean and Build* em cada projeto) e testados pelos `.bat`, **com o NetBeans fechado**.
- [ ] Firewall liberado (MySQL 3306, middleware 6661–6665, GlassFish 8080).
- [ ] Câmera ligada e com o rosto aparecendo para cada integrante que for falar.
- [ ] Um terminal aberto com o comando de consulta ao banco já digitado.

---

## 3. Estrutura do vídeo

| # | Parte | Quem fala | Tempo aprox. |
|---|---|---|---|
| 0 | Abertura: apresentação do grupo e do objetivo | | 1 min |
| 1 | Infraestrutura: computadores, IPs e o que roda em cada um | | 2 min |
| 2 | Arquitetura do chat (o que já existia da aula) | | 2 min |
| 3 | **Item 1: banco de dados remoto** | | 4 min |
| 4 | Item 2: JSON | | — |
| 5 | Item 7: middleware reserva e failover | | — |
| 6 | Item 4: cliente em outra linguagem | | — |
| 7 | Item 5: publicidade multicast | | — |
| 8 | Item 3: criptografia | | — |
| 9 | Demonstração final: 6 clientes + queda do middleware A | | 3 min |
| 10 | Encerramento | | 30 s |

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

**Mostrar:** o painel de controle do middleware (ícone na bandeja → "Abrir painel de controle") e, no NetBeans, a pasta `Chat_Middleware_Service/src/main/java/pacote/Threads`.

**Falar:**
- O **middleware** é o centro: todo cliente fala com ele, nunca direto com outro cliente.
- Cada serviço tem uma **porta** e uma **thread**:
  - Desktop: **6661** entrega a conversa e **6662** recebe mensagens (socket TCP).
  - Web: **6663** entrega e **6664** recebe (HTTP).
  - Logs: **6665**.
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
| `id` | identificador único (UUID) de cada mensagem. É a **chave primária**: a mesma mensagem nunca é gravada duas vezes. Vai ser essencial na replicação para o Banco B (item 7). |
| `origem` | qual cliente enviou: `desktop` ou `web`. |
| `conteudo` | o texto da mensagem, como é exibido nos clientes. |
| `data_hora` | quando o middleware recebeu, com milissegundos. Define a ordem da conversa. |

Mostrar também o `CREATE USER 'chat'@'%'`: um usuário só para o middleware, com permissão apenas de `SELECT` e `INSERT`, e o `'%'` libera o acesso de **qualquer computador da rede**.

Se der tempo, mostrar `banco/configurar_mysql_windows.ps1`, o script que prepara o MySQL em qualquer PC do grupo (porta 3306 aberta para a rede e firewall liberado).

### 3.3 Mostrar o código

Abrir no NetBeans, nesta ordem. As linhas podem mudar com os próximos itens; procure pelos comentários `// Item 1`.

1. **`Chat_Middleware_Service/pom.xml`**
   - a dependência `mysql-connector-java` (o driver JDBC);
   - o `maven-dependency-plugin`, que copia o driver para `target/lib` para o `java -jar` funcionar **sem a IDE**.
2. **`Util.java`**
   - `servidorBanco`, `usuarioBanco` e `senhaBanco`: para onde o middleware se conecta.
   - `conectarBanco()`: monta o endereço `jdbc:mysql://...` e abre a conexão (igual ao `exemplo-db` da aula).
   - `carregarMensagensDesktop()`: ao iniciar, faz `SELECT ... order by data_hora` e coloca a conversa na RAM. **Antes lia o txt.**
   - `gravarMensagem()`: faz o `INSERT` com um UUID novo e **só depois** adiciona na RAM. Se o banco falhar, o cliente recebe erro e a mensagem não aparece para ninguém, ou seja, nada é exibido sem estar salvo. O `synchronized` garante que o banco e a RAM fiquem na mesma ordem quando várias mensagens chegam ao mesmo tempo.
3. **`DesktopRecepcaoThreads.java` e `WebRecepcaoThreads.java`**: onde antes havia o `FileWriter` gravando no txt, agora há uma linha: `Util.gravarMensagem("desktop", mensagem)` (ou `"web"`).
4. **`Run.java`**: o IP do banco pode ser passado ao iniciar (`java -jar ... 192.168.0.20`). Sem argumento, usa `localhost`.
5. **`iniciar-middleware.bat`**: repassa esse IP.

**Frase para fechar o código:** os clientes não mudaram nada. Eles continuam pedindo a conversa ao middleware, que responde da RAM. O banco é lido uma vez, ao iniciar, e gravado a cada mensagem nova.

### 3.4 Demonstração

1. **Tabela vazia.** No terminal:
   ```
   mysql -u chat -p -e "select origem, data_hora, left(conteudo, 60) from chat_sd.mensagens order by data_hora"
   ```
2. **Middleware apontando para o banco em outro computador** (mostra a conexão remota). No PC do middleware, com o NetBeans fechado:
   ```
   iniciar-middleware.bat <IP do PC do banco>
   ```
   Ativar os serviços Desktop e Web no painel.
3. Trocar algumas mensagens entre um **cliente desktop** e um **cliente web**.
4. Rodar de novo o `select`: as mensagens aparecem, com `desktop` / `web` na coluna `origem`.
5. **Prova da persistência:** fechar o middleware e **todos** os clientes, abrir tudo de novo e mostrar que a conversa continua lá, vinda do banco.
6. Mostrar a pasta do middleware: **não existe mais** o `RepositorioDesktop.txt`.

---

## Parte 4 — Item 2: JSON ⏳

*A preencher quando o item ficar pronto.* O enunciado pede para mostrar:
- o formato da mensagem em JSON (tipo de operação, remetente, destinatário, conteúdo, id, metadados);
- a **serialização** (objeto → texto JSON) e a **desserialização** (texto → objeto) em cada componente.

## Parte 5 — Item 7: middleware reserva e failover ⏳

*A preencher.* O enunciado pede para mostrar:
- as mensagens sendo gravadas **nos dois bancos** (A e B) a cada mensagem;
- o middleware A sendo **desligado durante a gravação**;
- os clientes **reconectando sozinhos** no B e o chat continuando.

## Parte 6 — Item 4: cliente em outra linguagem ⏳

*A preencher.* Explicar a linguagem e a biblioteca gráfica escolhidas, e mostrar a troca de mensagens com os clientes Java.

## Parte 7 — Item 5: publicidade multicast ⏳

*A preencher.* Explicar o que é multicast (UDP, grupo, um envio para vários receptores). Mostrar a propaganda **mudando ao mesmo tempo** no desktop, no web e no cliente da outra linguagem.

## Parte 8 — Item 3: criptografia ⏳

*A preencher.* Explicar a técnica escolhida e mostrar a mensagem cifrada trafegando, além do código que cifra e decifra.

---

## Parte 9 — Demonstração final

- 2 clientes **web** + 2 **desktop** + 2 da **outra linguagem**, ao mesmo tempo, trocando mensagens entre todos os tipos.
- Propaganda trocando de forma sincronizada em todos eles.
- Desligar o **middleware A** e mostrar a conversa continuando pelo **B**.

## Parte 10 — Encerramento

Resumo do que foi feito, do que ficou de fora (se for o caso; o enunciado dá nota proporcional) e agradecimento.
