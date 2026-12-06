# Item 4: cliente gráfico do bate-papo em Python (linguagem diferente de Java).
#
# Interface gráfica: Tkinter, a biblioteca gráfica que já vem com o Python.
# Comunicação: socket TCP puro com o "Serviço Terceiro" do middleware (porta base + 6: 6667 no A, 6677 no B).
# Protocolo: o mesmo JSON do item 2, uma linha de texto UTF-8 por mensagem:
#   envia {"tipo":"BUSCAR"}        e recebe {"tipo":"CONVERSA","mensagens":[...]}
#   envia {"tipo":"MENSAGEM",...}  e recebe {"tipo":"RESPOSTA","status":"OK","id":"..."}
# Item 7: conhece os dois middlewares (A e B) e troca sozinho se o que está em uso cair.
# Item 3: o socket é protegido com TLS (módulo ssl, que já vem com o Python).
#
# Uso: python cliente_chat.py [ipA:portaBase] [ipB:portaBase]
#      (sem argumentos: localhost:6661 e localhost:6671)

import base64
import json
import os
import queue
import socket
import ssl
import struct
import sys
import threading
import time
import tkinter as tk
import urllib.request
import uuid
from tkinter import messagebox, ttk

# ---------------------------------------------------------------------------
# Configuração
# ---------------------------------------------------------------------------

# Item 7: os dois middlewares, no formato ip:portaBase. [0] = A (principal), [1] = B (reserva)
SERVIDORES = ["localhost:6661", "localhost:6671"]
NOMES_SERVIDORES = ["A", "B"]
DESLOCAMENTO_TERCEIRO = 6  # Serviço Terceiro = porta base + 6

if len(sys.argv) > 1:
    SERVIDORES[0] = sys.argv[1]
if len(sys.argv) > 2:
    SERVIDORES[1] = sys.argv[2]

# As imagens (avatares e figurinhas) ficam na pasta /figurinhas do GlassFish, no computador do A
URL_FIGURINHAS = "http://" + SERVIDORES[0].split(":")[0] + ":8080/figurinhas/"
URL_PUBLICIDADE = "http://" + SERVIDORES[0].split(":")[0] + ":8080/publicidade/"

# Item 5: grupo multicast onde o middleware avisa qual propaganda mostrar
GRUPO_MULTICAST = "230.0.0.10"
PORTA_MULTICAST = 6690

# Item 3: criptografia com TLS. O cliente só aceita o middleware que apresentar o certificado
# middleware.pem (gerado pelo certificados/gerar_certificados.bat). O contexto também confere
# se o IP em que conectou está no certificado e combina a chave da sessão (AES-GCM) no handshake.
CERTIFICADO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "certificados", "middleware.pem")
# Utiliza o certificado compartilhado como referência de
# confiança para validar a identidade do middleware.
contexto_tls = ssl.create_default_context(cafile=CERTIFICADO)
tls_mostrado = False  # mostra a versão do TLS no console só na primeira conexão

# Mesmas opções do cliente desktop Java
CORES = [("Azul", "blue"), ("Rosa", "pink"), ("Verde", "green")]
AVATARES = [("Homem", "AvatarHomem.png"), ("Mulher", "AvatarMulher.png"), ("Indeterminado", "AvatarIndeterminado.png")]
MODOS = ["Fala", "Grita", "Sussurra", "Xinga"]
FIGURINHAS = ["Nenhum", "coracao.png", "dinheiro.png", "beijo.png", "funny.gif", "sonic-thumbs-up.gif", "danca.gif"]
EMOJIS = {":-)": "\U0001F600", ";-)": "\U0001F609", "x-x": "\U0001F635", ":-(": "\U0001F627",
          ";-;": "\U0001F62D", "<3": "❤", "$$": "\U0001F4B0", ":*": "\U0001F618",
          ":D": "\U0001F601", ":P": "\U0001F61B", "B-)": "\U0001F60E", ":o": "\U0001F62E"}

# Dados do usuário, preenchidos no login
nickname = ""
cor = "blue"
avatar = "AvatarHomem.png"

# Qual middleware está sendo usado agora (começa pelo principal)
servidor_atual = 0


# ---------------------------------------------------------------------------
# Comunicação com o middleware (socket TCP + JSON)
# ---------------------------------------------------------------------------

def conectar():
    """Item 7: abre o socket no middleware em uso; se ele não responder, tenta o outro e passa a usá-lo."""
    global servidor_atual, tls_mostrado
    ultimo_erro = None
    for tentativa in range(len(SERVIDORES)):
        indice = (servidor_atual + tentativa) % len(SERVIDORES)
        ip, porta_base = SERVIDORES[indice].split(":")
        try:
            bruto = socket.create_connection((ip, int(porta_base) + DESLOCAMENTO_TERCEIRO), timeout=2)
            try:
                # Item 3: "embrulha" o socket TCP no TLS; aqui acontece o handshake
                conexao = contexto_tls.wrap_socket(bruto, server_hostname=ip)
            except OSError:
                    # Libera o socket caso a negociação TLS falhe,
                    # evitando manter conexões abertas indevidamente.
                bruto.close()
                raise
            if not tls_mostrado:
                print("TLS com o middleware " + NOMES_SERVIDORES[indice] + ": " + conexao.version() + " "
                      + conexao.cipher()[0])
                tls_mostrado = True
            if indice != servidor_atual:
                print("middleware " + NOMES_SERVIDORES[servidor_atual] + " indisponível, usando o middleware "
                      + NOMES_SERVIDORES[indice])
                servidor_atual = indice
            return conexao
        except OSError as erro:
            ultimo_erro = erro
    raise ultimo_erro


def enviar_requisicao(pedido):
    """Serializa o pedido em JSON, envia UMA linha e devolve a resposta já desserializada."""
    conexao = conectar()
    try:
        conexao.settimeout(5)
        # Serialização: dicionário Python -> texto JSON (o "\n" marca o fim da mensagem)
        conexao.sendall((json.dumps(pedido) + "\n").encode("utf-8"))
        # Lê até o "\n" da resposta
        recebido = b""
        while not recebido.endswith(b"\n"):
                # Uma resposta TCP pode chegar dividida em vários
                # segmentos, por isso a leitura continua até o delimitador.
            pedaco = conexao.recv(65536)
            if not pedaco:
                break
            recebido += pedaco
        # Desserialização: texto JSON -> dicionário Python
        return json.loads(recebido.decode("utf-8"))
    finally:
        conexao.close()


# ---------------------------------------------------------------------------
# Imagens (avatares e figurinhas) buscadas por HTTP no GlassFish
# ---------------------------------------------------------------------------

imagens = {}  # cache: cada arquivo é baixado uma vez só


def carregar_imagem(arquivo, tamanho, url=None):
    """Baixa a imagem e ajusta para mais ou menos 'tamanho' pixels. O Tkinter lê PNG e GIF (só o 1º quadro)."""
    url = url or URL_FIGURINHAS
    chave = (url + arquivo, tamanho)
    if chave in imagens:
        return imagens[chave]
    try:
        dados = urllib.request.urlopen(url + arquivo, timeout=3).read()
        imagem = tk.PhotoImage(data=base64.b64encode(dados))
        maior = max(imagem.width(), imagem.height())
        if maior > tamanho:
            imagem = imagem.subsample(max(1, round(maior / tamanho)))
        elif maior * 2 <= tamanho:
            imagem = imagem.zoom(tamanho // maior)
    except Exception as erro:
        print("carregar_imagem: " + arquivo + ": " + str(erro))
        imagem = None
    imagens[chave] = imagem
    return imagem


def carregar_quadros(arquivo, url):
    """Item 5: o Tkinter só mostra o 1º quadro de um GIF. Para animar, lê cada quadro
    com format="gif -index N" e devolve a lista; a tela troca um por um (TelaChat.animar)."""
    chave = (url + arquivo, "quadros")
    if chave in imagens:
        return imagens[chave]
    quadros = []
    try:
        dados = base64.b64encode(urllib.request.urlopen(url + arquivo, timeout=3).read())
        if arquivo.lower().endswith(".gif"):
            while True:
                try:
                    quadros.append(tk.PhotoImage(data=dados, format="gif -index " + str(len(quadros))))
                except tk.TclError:
                    break  # acabaram os quadros
        else:
            quadros.append(tk.PhotoImage(data=dados))
    except Exception as erro:
        print("carregar_quadros: " + arquivo + ": " + str(erro))
    imagens[chave] = quadros
    return quadros


# ---------------------------------------------------------------------------
# Tela de login
# ---------------------------------------------------------------------------

class TelaLogin:
    def __init__(self, janela):
        self.janela = janela
        janela.title("Login - Chat Python")
        janela.resizable(False, False)

        tk.Label(janela, text="Nickname:", font=("Segoe UI", 12)).grid(row=0, column=0, sticky="e", padx=10, pady=8)
        self.campo_nick = tk.Entry(janela, font=("Segoe UI", 12), width=20)
        self.campo_nick.grid(row=0, column=1, columnspan=3, sticky="w", padx=10)
        self.campo_nick.focus()

        tk.Label(janela, text="Cor:", font=("Segoe UI", 12)).grid(row=1, column=0, sticky="e", padx=10, pady=8)
        self.cor = tk.StringVar(value="blue")
        for i, (nome, valor) in enumerate(CORES):
            tk.Radiobutton(janela, text=nome, fg=valor, variable=self.cor, value=valor,
                           font=("Segoe UI", 11)).grid(row=1, column=i + 1, sticky="w")

        tk.Label(janela, text="Avatar:", font=("Segoe UI", 12)).grid(row=2, column=0, sticky="e", padx=10, pady=8)
        self.avatar = tk.StringVar(value="AvatarHomem.png")
        for i, (nome, arquivo) in enumerate(AVATARES):
            botao = tk.Radiobutton(janela, text=nome, compound="left", variable=self.avatar, value=arquivo)
            if carregar_imagem(arquivo, 32):
                botao.config(image=carregar_imagem(arquivo, 32))
            botao.grid(row=2, column=i + 1, sticky="w")

        tk.Button(janela, text="Entrar", font=("Segoe UI", 12), width=12,
                  command=self.entrar).grid(row=3, column=0, columnspan=4, pady=12)
        janela.bind("<Return>", lambda evento: self.entrar())

    def entrar(self):
        global nickname, cor, avatar
        if self.campo_nick.get().strip() == "":
            messagebox.showwarning("Login", "Digite um nickname.")
            return
        nickname = self.campo_nick.get().strip()
        cor = self.cor.get()
        avatar = self.avatar.get()
        # troca o conteúdo da janela pela tela do chat
        for componente in self.janela.winfo_children():
            componente.destroy()
        self.janela.unbind("<Return>")
        TelaChat(self.janela)


# ---------------------------------------------------------------------------
# Tela do chat
# ---------------------------------------------------------------------------

class TelaChat:
    def __init__(self, janela):
        self.janela = janela
        self.ultima_conversa = None
        self.fila = queue.Queue()  # a thread de rede coloca aqui; a tela retira (o Tkinter só pode ser mexido na thread principal)
        janela.title("Chat Python - " + nickname)
        janela.resizable(True, True)
        janela.geometry("820x560")

        # Item 5: espaço da publicidade, no topo
        self.publicidade = tk.Label(janela, text="(aguardando publicidade)", fg="gray", height=5)
        self.publicidade.pack(side="top", fill="x")
        self.quadros = []       # quadros da propaganda da vez (vários se for GIF animado)
        self.animacao = None    # próximo passo da animação agendado com after

        # Área da conversa
        quadro = tk.Frame(janela)
        quadro.pack(side="top", fill="both", expand=True, padx=8, pady=4)
        barra = tk.Scrollbar(quadro)
        barra.pack(side="right", fill="y")
        self.conversa = tk.Text(quadro, wrap="word", state="disabled", font=("Segoe UI", 11),
                                yscrollcommand=barra.set, spacing1=4)
        self.conversa.pack(side="left", fill="both", expand=True)
        barra.config(command=self.conversa.yview)

        # Estilos dos modos (equivalentes ao HTML do desktop e do web)
        self.conversa.tag_configure("grita", font=("Segoe UI", 15))
        self.conversa.tag_configure("sussurra", font=("Segoe UI", 9, "italic"))
        self.conversa.tag_configure("xinga", font=("Segoe UI", 12, "bold underline"), foreground="red")
        self.conversa.tag_configure("rotulo", font=("Segoe UI", 11, "bold"))
        self.conversa.tag_configure("erro", font=("Segoe UI", 13, "bold"), foreground="red")

        # Linha de envio
        rodape = tk.Frame(janela)
        rodape.pack(side="bottom", fill="x", padx=8, pady=8)
        tk.Label(rodape, text="Mensagem:", font=("Segoe UI", 11)).pack(side="left")
        self.campo_msg = tk.Entry(rodape, font=("Segoe UI", 11))
        self.campo_msg.pack(side="left", fill="x", expand=True, padx=6)
        self.campo_msg.bind("<Return>", lambda evento: self.enviar())
        self.campo_msg.focus()
        tk.Label(rodape, text="Modo:", font=("Segoe UI", 11)).pack(side="left")
        self.modo = ttk.Combobox(rodape, values=MODOS, state="readonly", width=9)
        self.modo.current(0)
        self.modo.pack(side="left", padx=4)
        tk.Label(rodape, text="Figurinha:", font=("Segoe UI", 11)).pack(side="left")
        self.figurinha = ttk.Combobox(rodape, values=FIGURINHAS, state="readonly", width=18)
        self.figurinha.current(0)
        self.figurinha.pack(side="left", padx=4)
        tk.Button(rodape, text="Enviar", font=("Segoe UI", 11), width=8, command=self.enviar).pack(side="left", padx=4)

        # Busca a conversa numa thread separada, para a tela não travar enquanto espera a rede
        threading.Thread(target=self.buscar_conversa, daemon=True).start()
        # Item 5: outra thread fica escutando os avisos de publicidade
        threading.Thread(target=self.receber_publicidade, daemon=True).start()
        self.processar_fila()

    # --- thread de rede: pergunta a conversa ao middleware a cada 1 segundo ---
    def buscar_conversa(self):
        while True:
            try:
                resposta = enviar_requisicao({"tipo": "BUSCAR"})
                self.fila.put(("conversa", resposta))
                time.sleep(1)
            except Exception as erro:
                print("buscar_conversa: " + str(erro))
                self.fila.put(("erro", None))
                time.sleep(2)

    # --- Item 5: thread que entra no grupo multicast e espera os avisos do middleware ---
    def receber_publicidade(self):
        try:
            receptor = socket.socket(socket.AF_INET, socket.SOCK_DGRAM, socket.IPPROTO_UDP)
            # vários clientes no mesmo computador podem escutar a mesma porta
            receptor.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            receptor.bind(("", PORTA_MULTICAST))
            # entra no grupo: a partir daqui o sistema operacional entrega os pacotes do grupo a este socket
            # O endereço 0.0.0.0 deixa a escolha da interface de redes
            # a cargo do sistema operacional. Adaptadores virtuais
            # podem interferir no recebimento da publicidade.
            pedido = struct.pack("4s4s", socket.inet_aton(GRUPO_MULTICAST), socket.inet_aton("0.0.0.0"))
            receptor.setsockopt(socket.IPPROTO_IP, socket.IP_ADD_MEMBERSHIP, pedido)
            while True:
                dados, remetente = receptor.recvfrom(1024)  # fica parado aqui até chegar um aviso
                aviso = json.loads(dados.decode("utf-8"))
                if aviso.get("tipo") == "PUBLICIDADE":
                    self.fila.put(("publicidade", aviso["arquivo"]))
        except Exception as erro:
            print("receber_publicidade: " + str(erro))

    # --- thread principal: atualiza a tela com o que a thread de rede trouxe ---
    def processar_fila(self):
        try:
            while True:
                    # Processa os eventos recebidos pelas threads de rede
                    # sem bloquear a execução da interface gráfica.
                tipo, dados = self.fila.get_nowait()
                if tipo == "conversa":
                    self.janela.title("Chat Python - " + nickname + " - conectado ao middleware "
                                      + NOMES_SERVIDORES[servidor_atual])
                    # só redesenha quando algo mudou, para a tela não piscar
                    if dados != self.ultima_conversa:
                        self.ultima_conversa = dados
                        self.mostrar_conversa(dados["mensagens"])
                elif tipo == "publicidade":
                    # baixa a imagem por HTTP no GlassFish e troca no espaço da propaganda
                    quadros = carregar_quadros(dados, URL_PUBLICIDADE)
                    if quadros:
                        self.publicidade.config(text="", height=0)
                        # para a animação da propaganda anterior e começa a nova
                        if self.animacao:
                            self.janela.after_cancel(self.animacao)
                            self.animacao = None
                        self.quadros = quadros
                        self.animar(0)
                else:
                    self.ultima_conversa = None
                    self.mostrar_erro()
        except queue.Empty:
            pass
        self.janela.after(200, self.processar_fila)

    def animar(self, indice):
        """Item 5: mostra o quadro 'indice' da propaganda e agenda o próximo (GIF animado).
        Cada quadro fica 40 ms; o último fica 3 s parado antes de recomeçar."""
        self.publicidade.config(image=self.quadros[indice])
        if len(self.quadros) > 1:
            ultimo = indice == len(self.quadros) - 1
            self.animacao = self.janela.after(3000 if ultimo else 40, self.animar,
                                              (indice + 1) % len(self.quadros))

    def mostrar_erro(self):
        self.conversa.config(state="normal")
        self.conversa.delete("1.0", "end")
        self.conversa.insert("end", "Servidor em manutenção... aguarde.", "erro")
        self.conversa.config(state="disabled")

    def mostrar_conversa(self, mensagens):
        """Monta a conversa a partir do JSON. O texto é inserido como texto puro, então não há risco de HTML."""
        self.conversa.config(state="normal")
        self.conversa.delete("1.0", "end")
        for m in mensagens:
            imagem = carregar_imagem(m.get("avatar") or "", 24)
            if imagem:
                self.conversa.image_create("end", image=imagem)
            # nickname na cor escolhida no login (uma tag por cor)
            cor_nick = m.get("cor") or "black"
            tag_cor = "cor_" + cor_nick
            try:
                self.conversa.tag_configure(tag_cor, foreground=cor_nick, font=("Segoe UI", 11, "bold"))
            except tk.TclError:
                self.conversa.tag_configure(tag_cor, foreground="black", font=("Segoe UI", 11, "bold"))
            self.conversa.insert("end", " " + (m.get("remetente") or "") + " ", tag_cor)

            texto = m.get("conteudo") or ""
            modo = m.get("modo") or "fala"
            if modo == "grita":
                self.conversa.insert("end", "grita: ", "rotulo")
                self.conversa.insert("end", texto.upper(), "grita")
            elif modo == "sussurra":
                self.conversa.insert("end", "sussurra: " + texto.lower(), "sussurra")
            elif modo == "xinga":
                self.conversa.insert("end", "xinga: " + texto.upper(), "xinga")
            elif modo == "fala":
                self.conversa.insert("end", "fala: " + texto)
            else:
                self.conversa.insert("end", "diz: " + texto)

            if m.get("figurinha"):
                imagem = carregar_imagem(m["figurinha"], 64)
                if imagem:
                    self.conversa.insert("end", "\n")
                    self.conversa.image_create("end", image=imagem)
            self.conversa.insert("end", "\n")
        self.conversa.config(state="disabled")
        self.conversa.see("end")

    def enviar(self):
        texto = self.campo_msg.get()
        figurinha = self.figurinha.get()
        if texto.strip() == "" and figurinha == "Nenhum":
            return
        # códigos de emoji viram o próprio emoji, como no desktop
        for codigo, emoji in EMOJIS.items():
            texto = texto.replace(codigo, emoji)

        # Mesmo formato de mensagem dos clientes Java (item 2)
        mensagem = {
            "tipo": "MENSAGEM",
            "id": str(uuid.uuid4()),
            "remetente": nickname,
            "destinatario": "TODOS",
            "conteudo": texto,
            "modo": self.modo.get().lower(),
            "cor": cor,
            "avatar": avatar,
            "figurinha": None if figurinha == "Nenhum" else figurinha,
            "origem": "python",
        }
        try:
            resposta = enviar_requisicao(mensagem)
            if resposta.get("status") == "OK":
                self.campo_msg.delete(0, "end")
                self.modo.current(0)
                self.figurinha.current(0)
            else:
                messagebox.showerror("Chat", "A mensagem não foi gravada no servidor. Tente enviar novamente.")
        except Exception as erro:
            messagebox.showerror("Chat", "Servidor em manutenção... aguarde.\n" + str(erro))


if __name__ == "__main__":
    janela = tk.Tk()
    TelaLogin(janela)
    janela.mainloop()
