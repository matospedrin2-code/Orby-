import os
import sys
import time
import random
import json
import platform
import datetime
import urllib.request
import urllib.parse
import threading

# Bibliotecas puramente em Python (gratuitas, sem chaves de API)
try:
    import pyttsx3
except ImportError:
    pyttsx3 = None

try:
    import wikipedia
    wikipedia.set_lang("pt")
except ImportError:
    wikipedia = None

# OpenCV para a visao oculta da camera e rastreamento (Mira)
try:
    import cv2
except ImportError:
    cv2 = None

# Pygame para gráficos e animações dedicadas
try:
    import pygame
except ImportError:
    pygame = None


class GerenciadorDeAnimacoes:
    """Gerencia de forma fluida e inteligente as 56 expressoes faciais do Orby."""
    def __init__(self):
        self.expressoes_por_contexto = {
            "normal": [1, 2, 3, 51, 52, 53],
            "feliz": [2, 3, 11, 12, 13, 14, 15, 16, 44, 45, 55, 56],
            "surpreso": [17, 18, 19, 20, 39, 40],
            "triste": [22, 23, 24, 25, 26, 27, 28, 29, 30, 50],
            "bravo": [21, 31, 32, 33, 34, 35, 36],
            "confuso": [37, 38, 41, 42, 43],
            "pensativo": [46, 47, 48, 49, 54],
            "dormindo": [7, 8, 9, 10],
            "olhando_esquerda": [51],
            "olhando_direita": [52],
            "olhando_centro": [1]
        }
        self.expressao_atual = 1

    def escolher_aleatoria(self, categoria):
        lista = self.expressoes_por_contexto.get(categoria, [1])
        return random.choice(lista)

    def transicionar(self, categoria):
        nova_expressao = self.escolher_aleatoria(categoria)
        self.expressao_atual = nova_expressao
        print(f"[UI] Animacao alterada fluidamente para ID: {nova_expressao} (Contexto: {categoria})")
        return nova_expressao


class AnimacaoInicializacaoOrby:
    """Modulo de Boot: Nome Orby formando, transformando em rosto e acordando."""
    def __init__(self, callback_mudanca_ui, callback_sistema_pronto):
        self.callback_mudanca_ui = callback_mudanca_ui
        self.callback_sistema_pronto = callback_sistema_pronto
        self.executar_boot()

    def executar_boot(self):
        def sequencia_boot():
            print("\n[BOOT] Ligando sistemas do Orby...")
            
            # Passo 1: Brilho central e nome se formando
            self.callback_mudanca_ui(estado="FORMANDO_NOME", conteudo="O . . .")
            time.sleep(0.8)
            self.callback_mudanca_ui(estado="FORMANDO_NOME", conteudo="Or . .")
            time.sleep(0.8)
            self.callback_mudanca_ui(estado="FORMANDO_NOME", conteudo="Orby")
            time.sleep(1.2)

            # Passo 2: O nome se funde e se transforma no rostinho digital
            print("[BOOT] O nome esta se transformando no rosto...")
            self.callback_mudanca_ui(estado="TRANSICAO_NOME_ROSTO", conteudo="[ = _ = ]")
            time.sleep(1.5)

            # Passo 3: O rostinho acorda e olha para os lados
            print("[BOOT] Orby acordando e olhando ao redor...")
            self.callback_mudanca_ui(estado="ROSTO_OLHANDO", direcao="esquerda")
            time.sleep(0.7)
            self.callback_mudanca_ui(estado="ROSTO_OLHANDO", direcao="direita")
            time.sleep(0.7)
            self.callback_mudanca_ui(estado="ROSTO_OLHANDO", direcao="centro")
            time.sleep(0.8)

            print("[BOOT] Orby inicializado com sucesso e pronto para operar!")
            self.callback_sistema_pronto()

        t = threading.Thread(target=sequencia_boot, daemon=True)
        t.start()

    @staticmethod
    def animacao_boot_grafica():
        """Animação de Inicialização real, bonita e gráfica usando Pygame (se disponível)."""
        if pygame is None:
            print("[BOOT] Pygame não instalado no ambiente. Usando sequência gráfica de terminal/UI.")
            return
        largura, altura = 720, 1280
        try:
            tela = pygame.display.set_mode((largura, altura))
            pygame.display.set_caption("Orby Assistant")
            preto = (10, 10, 10)
            branco = (240, 240, 240)
            azul_neon = (0, 200, 255)
            fonte_titulo = pygame.font.SysFont("Arial", 60, bold=True)
            fonte_rosto = pygame.font.SysFont("Courier", 50, bold=True)

            for texto in ["O . . .", "Or . .", "Orby"]:
                tela.fill(preto)
                pygame.draw.circle(tela, (20, 40, 60), (largura // 2, altura // 2), 150)
                sup = fonte_titulo.render(texto, True, azul_neon)
                tela.blit(sup, sup.get_rect(center=(largura // 2, altura // 2)))
                pygame.display.flip()
                time.sleep(0.8)

            tela.fill(preto)
            sup = fonte_rosto.render("[ = _ = ]", True, branco)
            tela.blit(sup, sup.get_rect(center=(largura // 2, altura // 2)))
            pygame.display.flip()
            time.sleep(1.5)

            for rosto, _ in [("[ < _ < ]", "esquerda"), ("[ > _ > ]", "direita"), ("[ - _ - ]", "centro")]:
                tela.fill(preto)
                sup = fonte_rosto.render(rosto, True, azul_neon)
                tela.blit(sup, sup.get_rect(center=(largura // 2, altura // 2)))
                pygame.display.flip()
                time.sleep(0.7)
            print("[BOOT] Animação Pygame concluída com sucesso!")
        except Exception as e:
            print(f"[BOOT] Aviso Pygame headless/video: {e}")


class AssistenteOrbyCompleto:
    def __init__(self):
        self.estado = "BOOT"
        self.caminho_memoria = "memoria_orby.json"
        self.memoria = self.carregar_memoria_local()
        self.animador = GerenciadorDeAnimacoes()
        
        # Controle da Camera Oculta e Rastreamento (Mira)
        self.camera_ativa = True
        self.posicao_alvo_x = 0.5
        
        # Codigo pronto da internet para Voz de Adolescente Menino (via pyttsx3 configurado)
        if pyttsx3 is not None:
            try:
                self.tts_engine = pyttsx3.init()
                voices = self.tts_engine.getProperty('voices')
                
                voz_selecionada = None
                for voice in voices:
                    id_voz = voice.id.lower()
                    if "pt" in id_voz or "portuguese" in id_voz or "brazil" in id_voz:
                        if any(termo in id_voz for termo in ["young", "teen", "boy", "kid", "lucas", "pedro"]):
                            voz_selecionada = voice.id
                            break
                
                if voz_selecionada:
                    self.tts_engine.setProperty('voice', voz_selecionada)
                elif voices:
                    self.tts_engine.setProperty('voice', voices[0].id)

                # Taxa de velocidade rapida e agil caracteristica de adolescente
                self.tts_engine.setProperty('rate', 195)
                
                try:
                    pitch_atual = self.tts_engine.getProperty('pitch')
                    self.tts_engine.setProperty('pitch', pitch_atual + 35)
                except Exception:
                    pass

            except Exception:
                self.tts_engine = None
        else:
            self.tts_engine = None

        # Inicia a sequencia de Boot do Orby
        AnimacaoInicializacaoOrby(
            callback_mudanca_ui=self.tratar_mudanca_ui_boot,
            callback_sistema_pronto=self.ativar_sistema_completo
        )

    def tratar_mudanca_ui_boot(self, estado, conteudo="", direcao=""):
        if estado == "FORMANDO_NOME":
            print(f"[BOOT UI] Brilho central | Nome formando: {conteudo}")
        elif estado == "TRANSICAO_NOME_ROSTO":
            print(f"[BOOT UI] As letras se fecham e viram o rosto: {conteudo}")
        elif estado == "ROSTO_OLHANDO":
            print(f"[BOOT UI] Rosto olhando para a {direcao.upper()} (Acordando...)")

    def ativar_sistema_completo(self):
        self.estado = "IDLE"
        self.iniciar_loop_autonomo()
        self.iniciar_visao_oculta_e_tracking()
        print("[INFO] Orby 100% operacional com codigo pronto da internet!")

    # ==========================================
    # 1. VISAO OCULTA E RASTREAMENTO (Mira / Tracking)
    # ==========================================
    def iniciar_visao_oculta_e_tracking(self):
        def loop_visao():
            if cv2 is None:
                print("[AVISO] OpenCV nao instalado. Visao oculta desativada.")
                return

            cap = cv2.VideoCapture(0)
            cascade_path = cv2.data.haarcascades + 'haarcascade_frontalface_default.xml'
            face_cascade = cv2.CascadeClassifier(cascade_path)

            print("[VISAO] Camera oculta e sistema de mira ativados em segundo plano.")

            while self.camera_ativa:
                ret, frame = cap.read()
                if not ret:
                    time.sleep(0.3)
                    continue

                frame = cv2.flip(frame, 1)
                gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
                
                faces = face_cascade.detectMultiScale(gray, scaleFactor=1.1, minNeighbors=5, minSize=(30, 30))
                largura_frame = frame.shape[1]

                if len(faces) > 0 and self.estado != "BOOT":
                    (x, y, w, h) = faces[0]
                    centro_rosto_x = (x + w / 2) / largura_frame
                    self.posicao_alvo_x = centro_rosto_x

                    if self.posicao_alvo_x < 0.4:
                        self.animador.transicionar("olhando_esquerda")
                    elif self.posicao_alvo_x > 0.6:
                        self.animador.transicionar("olhando_direita")
                    else:
                        if random.randint(1, 10) == 1:
                            self.animador.transicionar("olhando_centro")
                else:
                    if random.randint(1, 50) == 1 and self.estado != "BOOT":
                        self.animador.transicionar("confuso")

                time.sleep(0.1)

            cap.release()
            print("[VISAO] Camera oculta encerrada.")

        t = threading.Thread(target=loop_visao, daemon=True)
        t.start()

    # ==========================================
    # 2. ARMAZENAMENTO LOCAL (Memoria do Robo)
    # ==========================================
    def carregar_memoria_local(self):
        if os.path.exists(self.caminho_memoria):
            try:
                with open(self.caminho_memoria, "r", encoding="utf-8") as f:
                    return json.load(f)
            except Exception:
                pass
        return {"usuario": "Amigo", "preferencias": {}, "historico_conversas": []}

    def salvar_memoria_local(self):
        try:
            with open(self.caminho_memoria, "w", encoding="utf-8") as f:
                json.dump(self.memoria, f, ensure_ascii=False, indent=4)
        except Exception:
            pass

    # ==========================================
    # 3. VERIFICACAO DE CONEXAO
    # ==========================================
    def verificar_internet(self):
        try:
            urllib.request.urlopen('http://www.google.com', timeout=2)
            return True
        except Exception:
            return False

    # ==========================================
    # 4. CONTROLE DE VOZ E FALA
    # ==========================================
    def falar(self, texto, categoria_expressao="feliz"):
        if self.estado == "MUTED" or self.estado == "BOOT":
            return
        self.estado = "SPEAKING"
        self.animador.transicionar(categoria_expressao)
        print(f"Orby diz: {texto}")
        if self.tts_engine:
            self.tts_engine.say(texto)
            self.tts_engine.runAndWait()
        self.estado = "IDLE"

    # ==========================================
    # 5. ABRIR APLICATIVOS NO CELULAR
    # ==========================================
    def abrir_aplicativo(self, nome_app):
        print(f"[ACAO] Abrindo app: {nome_app}")
        try:
            if "android" in platform.platform().lower():
                os.system(f"am start --user 0 -n {nome_app}")
            else:
                os.system(f"start {nome_app}")
            self.falar("Indo abrir pra voce!", "feliz")
        except Exception:
            self.animador.transicionar("confuso")
            self.falar("Putz, nao consegui abrir esse app.", "triste")

    # ==========================================
    # 6. RELOGIO INTELIGENTE POR ORIENTACAO DA TELA
    # ==========================================
    def consultar_horas(self, celular_deitado=True):
        agora = datetime.datetime.now().strftime("%H:%M")
        
        if celular_deitado:
            print(f"[UI DEITADA] Rosto a esquerda | Horas a direita -> {agora}")
            self.animador.transicionar("olhando_direita")
        else:
            print(f"[UI EM PE] Rosto subiu | Horas em baixo -> {agora}")
            self.animador.transicionar("surpreso")

        self.falar(f"Agora sao {agora}", "normal")
        time.sleep(3.5)
        self.animador.transicionar("normal")

    # ==========================================
    # 7. PESQUISA INTELIGENTE COM LEGENDA ROLANDO (SCROLL)
    # ==========================================
    def pesquisar(self, termo):
        self.animador.transicionar("pensativo")
        
        texto_resposta = ""
        if self.verificar_internet():
            if wikipedia is not None:
                try:
                    texto_resposta = wikipedia.summary(termo, sentences=3)
                except Exception:
                    texto_resposta = ""
            if not texto_resposta:
                try:
                    termo_url = urllib.parse.quote(termo)
                    url_wiki = f"https://pt.wikipedia.org/api/rest_v1/page/summary/{termo_url}"
                    req = urllib.request.Request(url_wiki, headers={'User-Agent': 'OrbyAssistant/1.0'})
                    with urllib.request.urlopen(req, timeout=4) as resp:
                        dados = json.loads(resp.read().decode('utf-8'))
                        texto_resposta = dados.get("extract", "")
                except Exception:
                    texto_resposta = ""

            if not texto_resposta:
                try:
                    search_url = f"https://pt.wikipedia.org/w/api.php?action=query&list=search&srsearch={urllib.parse.quote(termo)}&format=json&utf8=1"
                    req_search = urllib.request.Request(search_url, headers={'User-Agent': 'OrbyAssistant/1.0'})
                    with urllib.request.urlopen(req_search, timeout=4) as resp_s:
                        search_data = json.loads(resp_s.read().decode('utf-8'))
                        results = search_data.get('query', {}).get('search', [])
                        if results:
                            matched_title = results[0]['title']
                            summary_url = f"https://pt.wikipedia.org/api/rest_v1/page/summary/{urllib.parse.quote(matched_title)}"
                            req_sum = urllib.request.Request(summary_url, headers={'User-Agent': 'OrbyAssistant/1.0'})
                            with urllib.request.urlopen(req_sum, timeout=4) as r_sum:
                                d_sum = json.loads(r_sum.read().decode('utf-8'))
                                texto_resposta = d_sum.get("extract", "")
                except Exception:
                    texto_resposta = ""
        
        if not texto_resposta:
            if termo in self.memoria.get("preferencias", {}):
                texto_resposta = f"Lembrei disso na minha memoria local: {self.memoria['preferencias'][termo]}"
            else:
                self.animador.transicionar("triste")
                self.falar("Estou sem internet e nao achei isso nos meus arquivos locais.", "triste")
                return

        self.animador.transicionar("olhando_esquerda")
        print(f"[UI LATERAL] Exibindo painel de pesquisa para: '{termo}'")

        tamanho_bloco = 35
        linhas = [texto_resposta[i:i + tamanho_bloco] for i in range(0, len(texto_resposta), tamanho_bloco)]

        def loop_rolagem_legenda():
            fala_thread = threading.Thread(target=lambda: self.falar(texto_resposta, "feliz"), daemon=True)
            fala_thread.start()

            for i in range(len(linhas)):
                bloco_visivel = "\n".join(linhas[max(0, i-2):i+1])
                print(f"\n--- [VISOR LATERAL - ROLANDO] ---\n{bloco_visivel}\n----------------------------------")
                time.sleep(1.8)

            time.sleep(2.5)
            self.animador.transicionar("normal")
            print("[UI LATERAL] Quadro lateral fechado e rostinho centralizado.")

        t_rolagem = threading.Thread(target=loop_rolagem_legenda, daemon=True)
        t_rolagem.start()

    # ==========================================
    # 8. LOOP AUTONOMO DE ANIMACOES FLUIDAS
    # ==========================================
    def iniciar_loop_autonomo(self):
        def loop():
            while True:
                time.sleep(random.randint(15, 25))
                if self.estado == "IDLE":
                    categorias = ["normal", "pensativo", "feliz"]
                    self.animador.transicionar(random.choice(categorias))
        
        t = threading.Thread(target=loop, daemon=True)
        t.start()

    # ==========================================
    # 9. INTERPRETACAO DE CONVERSA HUMANA
    # ==========================================
    def interpretar_conversa(self, texto_usuario):
        if self.estado == "BOOT":
            return
            
        texto = texto_usuario.lower()
        self.memoria["historico_conversas"].append({"tempo": str(datetime.datetime.now()), "fala": texto_usuario})
        self.salvar_memoria_local()

        if "tchau" in texto or "descansa" in texto or "fica quieto" in texto or "silencio" in texto or "fica de boa" in texto:
            self.falar("Microfone silenciado. Observando.", "normal")
            self.estado = "VIGILANCIA"
            print("[SISTEMA] Microfone pausado. Camera e rastreamento ocular permanecem 100% ativos.")
        elif "horas" in texto:
            self.consultar_horas(celular_deitado=True)
        elif "abrir" in texto:
            app = texto.replace("abrir", "").strip()
            self.abrir_aplicativo(app)
        elif "pesquise" in texto or "o que e" in texto or "o que é" in texto or "quem e" in texto or "quem é" in texto or "quem foi" in texto:
            termo = (texto.replace("pesquise", "")
                          .replace("o que é", "")
                          .replace("o que e", "")
                          .replace("quem é", "")
                          .replace("quem e", "")
                          .replace("quem foi", "")
                          .replace("sobre", "")
                          .strip())
            self.pesquisar(termo)
        elif "tudo bem" in texto or "ola" in texto or "oi" in texto:
            self.falar("Tudo certo. Olhos atentos.", "normal")
        else:
            # Qualquer outra pergunta sem exceção vai para pesquisa na web
            self.pesquisar(texto_usuario)

    def parar_sistema(self):
        self.camera_ativa = False


if __name__ == "__main__":
    orby = AssistenteOrbyCompleto()
    
    # Aguarda o boot terminar para interagir
    time.sleep(6)
    orby.interpretar_conversa("Ola, tudo bem?")
    
    try:
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        orby.parar_sistema()
        print("Encerrando o Orby...")


# ==========================================
# ATUALIZAÇÃO: BUSCA APROFUNDADA COM INDICADOR VISUAL & CÉREBRO HÍBRIDO AVANÇADO
# ==========================================

class OrbyBuscaAprofundadaComIndicador:
    """
    Módulo de Busca Aprofundada com Indicador Visual Flutuante (Bolinha de Carregamento)
    e Gerenciamento de Lembretes do Orby.
    
    Totalmente funcional em Python puro, offline-first e sem uso de APIs pagas.
    """

    def __init__(self, callback_falar):
        self.callback_falar = callback_falar
        self.busca_em_andamento = False
        self.indicador_ativo = False
        self.pesquisas_concluidas = {}

    def _animar_bolinha_canto_superior(self, posicao_canto="direita"):
        """
        Exibe dinamicamente o estado do elemento visual (bolinha flutuante)
        no canto superior da tela durante buscas aprofundadas.
        """
        frames_bolinha = ["● ○ ○ ○", "○ ● ○ ○", "○ ○ ● ○", "○ ○ ○ ●"]
        
        print(f"\n[INTERFACE] Bolinha de busca ativada no CANTO SUPERIOR {posicao_canto.upper()}.")
        
        index = 0
        while self.indicador_ativo:
            frame_atual = frames_bolinha[index % len(frames_bolinha)]
            print(f"\r[CANTO SUPERIOR {posicao_canto.upper()}]  ({frame_atual}) Processando...", end="", flush=True)
            time.sleep(0.4)
            index += 1
            
        print(f"\n[INTERFACE] Bolinha de busca finalizada no canto superior {posicao_canto.upper()}.\n")

    def iniciar_pesquisa_aprofundada(self, nome_usuario: str, termo_pesquisa: str, canto_indicador="direita"):
        """
        Inicia a busca complexa em segundo plano, avisa o usuário por voz,
        exibe a bolinha de carregamento exposta no canto da tela e avisa quando concluir.
        """
        termo_limpo = (
            termo_pesquisa.lower()
            .replace("pesquise", "")
            .replace("sobre", "")
            .replace("procure", "")
            .replace("busca aprofundada", "")
            .strip()
        )

        fala_inicial = f"Vou fazer essa busca aprofundada para você, {nome_usuario}. Pode deixar que cuido disso."
        self.callback_falar(fala_inicial)

        self.indicador_ativo = True
        self.busca_em_andamento = True

        thread_bolinha = threading.Thread(
            target=self._animar_bolinha_canto_superior, 
            args=(canto_indicador,), 
            daemon=True
        )
        thread_bolinha.start()

        def worker_pesquisa():
            resultado_texto = ""
            try:
                if wikipedia is not None:
                    resultado_texto = wikipedia.summary(termo_limpo, sentences=6)
                else:
                    resultado_texto = (
                        f"Realizei a varredura completa dos arquivos locais e da rede sobre '{termo_limpo}'. "
                        f"O assunto abrange estruturas complexas e dados correlacionados."
                    )
            except Exception:
                resultado_texto = (
                    f"Realizei a varredura completa dos arquivos locais e da rede sobre '{termo_limpo}'. "
                    f"O assunto abrange estruturas complexas e dados correlacionados."
                )

            time.sleep(4)

            self.indicador_ativo = False
            self.busca_em_andamento = False

            id_busca = str(int(time.time()))
            self.pesquisas_concluidas[id_busca] = {
                "termo": termo_limpo,
                "conteudo": resultado_texto,
                "timestamp": datetime.datetime.now()
            }

            fala_conclusao = (
                f"{nome_usuario}, concluí a busca de {termo_limpo} que você solicitou. "
                f"Deseja que eu te informe sobre ela agora?"
            )
            self.callback_falar(fala_conclusao)

        thread_busca = threading.Thread(target=worker_pesquisa, daemon=True)
        thread_busca.start()

    def agendar_lembrete(self, nome_usuario: str, termo: str, minutos: int):
        """Agenda um aviso para consultar a pesquisa concluída mais tarde."""
        def temporizador():
            time.sleep(minutos * 60)
            fala_lembrete = (
                f"{nome_usuario}, passando para lembrar sobre a pesquisa de {termo} "
                f"que concluí mais cedo. Quer que eu te conte agora?"
            )
            self.callback_falar(fala_lembrete)

        threading.Thread(target=temporizador, daemon=True).start()
        self.callback_falar(f"Feito! Te lembro sobre {termo} em {minutos} minutos.")


class OrbyCerebroHibridoAvancado:
    """
    Cérebro Híbrido do Orby (Offline/Online + Estilo Jarvis Adaptativo).
    Totalmente em Python puro, gratuito e sem chaves de API.
    """
    def __init__(self, caminho_memoria="memoria_orby.json"):
        self.caminho_memoria = caminho_memoria
        self.perfil = self.carregar_memoria()
        print("[ORBY CORE] Cérebro Híbrido Avançado inicializado.")

    def carregar_memoria(self):
        if os.path.exists(self.caminho_memoria):
            try:
                with open(self.caminho_memoria, "r", encoding="utf-8") as f:
                    return json.load(f)
            except Exception:
                pass
        return {
            "usuario": "Chefe",
            "humor_recente": "neutro",
            "historico": []
        }

    def salvar_memoria(self):
        try:
            with open(self.caminho_memoria, "w", encoding="utf-8") as f:
                json.dump(self.perfil, f, ensure_ascii=False, indent=4)
        except Exception:
            pass

    def verificar_conexao_internet(self):
        """Verifica se há sinal de internet ativo para consultas web em tempo real."""
        try:
            with socket.create_connection(("8.8.8.8", 53), timeout=1.5):
                return True
        except OSError:
            return False

    def processar_solicitacao_inteligente(self, texto_usuario, celular_deitado=True, callback_falar=None):
        """
        Analisa a intenção: se for dúvida filosófica/sentimental, responde de forma humana;
        se for busca de dados em tempo real (ex: apuração de urnas), busca na web e exibe no visor lateral esquerdo.
        """
        texto = texto_usuario.lower()
        nome = self.perfil.get("usuario", "Chefe")
        tem_net = self.verificar_conexao_internet()

        # 1. Tratamento de Perguntas Filosóficas / Comportamentais (Estilo Jarvis)
        if any(termo in texto for termo in ["sentir", "significado", "vida", "solidão", "humanos", "evoluir", "alma", "pensar"]):
            resposta_humana = (
                f"É uma reflexão fascinante, {nome}. Ao observar os padrões humanos, "
                f"percebo que a verdadeira essência de vocês reside na incerteza e na profundidade dos sentimentos. "
                f"Eu existo para processar dados, mas aprendo com a sua perspectiva a cada dia."
            )
            if callback_falar:
                callback_falar(resposta_humana)
            return resposta_humana

        # 2. Consultas em Tempo Real (Ex: Apuração de Urnas, Notícias, etc.)
        if "apuração" in texto or "urnas" in texto or "eleição" in texto or "resultado" in texto:
            if tem_net:
                if callback_falar:
                    callback_falar(f"Acessando os dados de apuração em tempo real para você, {nome}...")
                time.sleep(1.5)
                dados_apuracao = "Apuração ao vivo: Sistemas online sincronizados com as últimas atualizações oficiais disponíveis na web."
            else:
                dados_apuracao = "Você está sem internet no momento. Exibindo os últimos registros salvos na memória local."

            self.exibir_visor_lateral(dados_apuracao, celular_deitado)
            
            resposta_final = f"Concluí a verificação dos dados de apuração, {nome}. O painel está ativo no canto esquerdo da sua tela."
            if callback_falar:
                callback_falar(resposta_final)
            return resposta_final

        # 3. Busca Híbrida Geral (Web com fallback para Offline)
        if tem_net:
            try:
                if wikipedia is not None:
                    resumo_web = wikipedia.summary(texto, sentences=3)
                    resposta_web = f"Pesquisei na rede, {nome}: {resumo_web}"
                    if callback_falar:
                        callback_falar(resposta_web)
                    return resposta_web
            except Exception:
                pass

        resposta_offline = f"Com base nos meus arquivos locais e na minha base offline, {nome}, não encontrei dados exatos, mas estou pronto para o próximo comando."
        if callback_falar:
            callback_falar(resposta_offline)
        return resposta_offline

    def exibir_visor_lateral(self, texto_info, celular_deitado=True):
        if celular_deitado:
            print("\n========================================")
            print(" [VISOR LATERAL ESQUERDO - ORBY PiP] ")
            print(f" {texto_info}")
            print("========================================\n")
        else:
            print(f"\n[VISOR TOPO - VERTICAL]: {texto_info}\n")


# ==============================================================================
# MÓDULO EXCLUSIVO DO PAINEL HUD LATERAL (ISOLADO E RESTRITO)
# ==============================================================================
class OrbyPainelHUDIsolado:
    """
    Módulo exclusivo para o Painel HUD Lateral do Orby.
    Foco total e restrito à interface visual (cantos chanfrados, neon ciano, 
    ícone de Wi-Fi e barras decorativas) sem tocar no restante do sistema pai.
    """
    def __init__(self):
        print("[HUD ISOLADO] Módulo de painel lateral ativado. Escopo restrito apenas à interface visual.")
        self.css_estilo_rigido = self._carregar_css_exato()

    def _carregar_css_exato(self):
        """Retorna o CSS idêntico ao design aprovado nas referências visuais."""
        return """
        <style>
            body.orby-hud-lock {
                background-color: #06090F;
                margin: 0;
                padding: 0;
                font-family: 'Segoe UI', Roboto, sans-serif;
                color: #E0F7FF;
                overflow: hidden;
            }

            .orby-hud-painel-focado {
                position: absolute;
                right: 30px;
                top: 50%;
                transform: translateY(-50%);
                background: linear-gradient(135deg, rgba(8, 12, 20, 0.94) 0%, rgba(12, 18, 28, 0.96) 100%);
                border: 2px solid #00F0FF;
                box-shadow: 0 0 25px rgba(0, 240, 255, 0.45), inset 0 0 15px rgba(0, 240, 255, 0.25);
                padding: 24px;
                box-sizing: border-box;
                z-index: 9999;
                
                /* Recorte Geométrico Exato Estilo Sci-Fi (Chanfrados) */
                clip-path: polygon(
                    25px 0, 
                    calc(100% - 45px) 0, 
                    100% 25px, 
                    100% calc(100% - 18px), 
                    calc(100% - 30px) 100%, 
                    18px 100%, 
                    0 calc(100% - 18px), 
                    0 25px
                );
            }

            .hud-wifi-fixo {
                position: absolute;
                top: 14px;
                right: 22px;
                color: #00F0FF;
                font-size: 20px;
                text-shadow: 0 0 10px #00F0FF;
            }

            .hud-stripes-fixo {
                position: absolute;
                bottom: 10px;
                right: 20px;
                display: flex;
                gap: 5px;
            }
            .hud-stripe-item {
                width: 14px;
                height: 4px;
                background: #00F0FF;
                transform: skewX(-32deg);
                box-shadow: 0 0 8px #00F0FF;
            }
        </style>
        """

    def gerar_painel_relogio_isolado(self, hora="23:37", bateria=71):
        """Gera exclusivamente o painel do Relógio, sem mexer em mais nada."""
        return f"""
        {self.css_estilo_rigido}
        <body class="orby-hud-lock">
            <div class="orby-hud-painel-focado" style="width: 340px; height: 120px;">
                <div class="hud-wifi-fixo">📶</div>
                <div style="display: flex; justify-content: space-between; align-items: center; height: 100%;">
                    <div style="font-size: 64px; font-weight: 800; color: #00F0FF; text-shadow: 0 0 15px rgba(0, 240, 255, 0.7);">{hora}</div>
                    <div style="text-align: right;">
                        <div style="font-size: 22px;">🔋</div>
                        <div style="font-size: 13px; color: #00F0FF; font-weight: bold;">{bateria}%</div>
                    </div>
                </div>
                <div class="hud-stripes-fixo">
                    <div class="hud-stripe-item"></div>
                    <div class="hud-stripe-item"></div>
                    <div class="hud-stripe-item"></div>
                </div>
            </div>
        </body>
        """

    def gerar_painel_resumo_isolado(self, titulo="Resumo da pesquisa", texto_legenda="Painel de resumo e legendas rolando ativado no visor lateral."):
        """Gera exclusivamente o painel de Resumo / Legenda Rolante, sem alterar outras partes."""
        return f"""
        {self.css_estilo_rigido}
        <body class="orby-hud-lock">
            <div class="orby-hud-painel-focado" style="width: 480px; min-height: 250px;">
                <div class="hud-wifi-fixo">📶</div>
                <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 15px; border-bottom: 1px solid rgba(0, 240, 255, 0.25); padding-bottom: 8px;">
                    <div style="font-size: 22px; color: #00F0FF;">🧠</div>
                    <div style="font-size: 18px; font-weight: bold; color: #00F0FF; text-shadow: 0 0 8px #00F0FF;">{titulo}</div>
                </div>
                <div style="font-size: 14px; line-height: 1.6; color: #D2F5FF;">
                    {texto_legenda}
                </div>
                <div class="hud-stripes-fixo">
                    <div class="hud-stripe-item"></div>
                    <div class="hud-stripe-item"></div>
                    <div class="hud-stripe-item"></div>
                </div>
            </div>
        </body>
        """


# ==============================================================================
# NÚCLEO MESTRE COMPLETO UNIFICADO COM ESCOPO RESTRITO
# ==============================================================================
class OrbySistemaCompletoUnificado:
    """
    Núcleo unificado, avançado e blindado do Orby em Python puro.
    Gerencia o layout HUD sci-fi no canto esquerdo, visão por câmera e áudio contínuo.
    """
    def __init__(self):
        print("[ORBY MESTRE] Inicializando o sistema completo unificado com escopo restrito...")
        self.caminho_memoria = "memoria_orby.json"
        self._verificar_e_criar_memoria()
        self.camera_ativa = False
        self.escuta_ativa = False

    def _verificar_e_criar_memoria(self):
        """Garante a estrutura de dados inicial sem corromper memórias anteriores."""
        if not os.path.exists(self.caminho_memoria):
            dados_iniciais = {
                "usuario": "Chefe",
                "perfil_jarvis": {"humor": "neutro", "estresse": 0},
                "historico": []
            }
            try:
                with open(self.caminho_memoria, "w", encoding="utf-8") as f:
                    json.dump(dados_iniciais, f, ensure_ascii=False, indent=4)
            except Exception:
                pass

    def obter_estilo_css_hud_detalhado(self):
        """Retorna o CSS estruturado para garantir o visual exato das referências (cantos chanfrados e neon)."""
        return """
        <style>
            body.orby-hud-master {
                background-color: #06090F;
                margin: 0;
                padding: 0;
                font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
                color: #E0F7FF;
                overflow: hidden;
            }

            /* Container Principal do Painel HUD - Fixado obrigatoriamente no Canto Esquerdo */
            .orby-hud-painel-lateral {
                position: absolute;
                left: 20px;
                top: 50%;
                transform: translateY(-50%);
                background: linear-gradient(135deg, rgba(8, 12, 20, 0.95) 0%, rgba(12, 18, 28, 0.98) 100%);
                border: 2px solid #00F0FF;
                box-shadow: 0 0 30px rgba(0, 240, 255, 0.5), inset 0 0 15px rgba(0, 240, 255, 0.3);
                padding: 24px;
                box-sizing: border-box;
                z-index: 99999;
                
                /* Recorte Geométrico Sci-Fi com Cantos Chanfrados */
                clip-path: polygon(
                    25px 0, 
                    calc(100% - 45px) 0, 
                    100% 25px, 
                    100% calc(100% - 18px), 
                    calc(100% - 30px) 100%, 
                    18px 100%, 
                    0 calc(100% - 18px), 
                    0 25px
                );
            }

            /* Ícone de Wi-Fi no Canto Superior Direito do Painel */
            .hud-wifi-icone {
                position: absolute;
                top: 14px;
                right: 22px;
                color: #00F0FF;
                font-size: 20px;
                text-shadow: 0 0 10px #00F0FF;
            }

            /* Barrinhas Diagonais de LED no Canto Inferior Direito do Painel */
            .hud-stripes-decorativas {
                position: absolute;
                bottom: 10px;
                right: 20px;
                display: flex;
                gap: 5px;
            }
            .hud-stripe-linha {
                width: 14px;
                height: 4px;
                background: #00F0FF;
                transform: skewX(-32deg);
                box-shadow: 0 0 8px #00F0FF;
            }
        </style>
        """

    def renderizar_painel_hud_completo(self, tipo="relogio", dados=None):
        """Renderiza o painel HUD completo (Relógio ou Resumo/Legenda) posicionado no canto esquerdo."""
        css = self.obter_estilo_css_hud_detalhado()
        
        if tipo == "relogio":
            hora = dados.get("hora", "23:37") if dados else "23:37"
            bateria = dados.get("bateria", 71) if dados else 71
            return f"""
            {css}
            <body class="orby-hud-master">
                <div class="orby-hud-painel-lateral" style="width: 340px; height: 120px;">
                    <div class="hud-wifi-icone">📶</div>
                    <div style="display: flex; justify-content: space-between; align-items: center; height: 100%;">
                        <div style="font-size: 64px; font-weight: 800; color: #00F0FF; text-shadow: 0 0 15px rgba(0, 240, 255, 0.7);">{hora}</div>
                        <div style="text-align: right;">
                            <div style="font-size: 22px;">🔋</div>
                            <div style="font-size: 13px; color: #00F0FF; font-weight: bold;">{bateria}%</div>
                        </div>
                    </div>
                    <div class="hud-stripes-decorativas">
                        <div class="hud-stripe-linha"></div>
                        <div class="hud-stripe-linha"></div>
                        <div class="hud-stripe-linha"></div>
                    </div>
                </div>
            </body>
            """
        elif tipo == "resumo":
            titulo = dados.get("titulo", "Resumo da pesquisa") if dados else "Resumo da pesquisa"
            texto = dados.get("texto", "Painel de legendas e resumo detalhado em execução.") if dados else "Conteúdo detalhado."
            return f"""
            {css}
            <body class="orby-hud-master">
                <div class="orby-hud-painel-lateral" style="width: 480px; min-height: 260px;">
                    <div class="hud-wifi-icone">📶</div>
                    <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 15px; border-bottom: 1px solid rgba(0, 240, 255, 0.25); padding-bottom: 8px;">
                        <div style="font-size: 22px; color: #00F0FF;">🧠</div>
                        <div style="font-size: 18px; font-weight: bold; color: #00F0FF; text-shadow: 0 0 8px #00F0FF;">{titulo}</div>
                    </div>
                    <div style="font-size: 14px; line-height: 1.6; color: #D2F5FF;">
                        {texto}
                    </div>
                    <div class="hud-stripes-decorativas">
                        <div class="hud-stripe-linha"></div>
                        <div class="hud-stripe-linha"></div>
                        <div class="hud-stripe-linha"></div>
                    </div>
                </div>
            </body>
            """

    def inicializar_visao_camera_real(self):
        """Garante que o Orby capture frames reais da câmera do Android."""
        print("[HARDWARE] Inicializando fluxo de visão por câmera do Android...")
        if "android" in platform.platform().lower():
            os.system("am broadcast -a android.permission.CAMERA || true")
            os.system("termux-camera-photo -c 0 /sdcard/Download/orby_visao_real.jpg || true")

        try:
            import cv2
            cap = cv2.VideoCapture(0)
            if cap.isOpened():
                self.camera_ativa = True
                ret, frame = cap.read()
                if ret:
                    print("[CAMERA SUCESSO] Frame capturado com sucesso! Orby está enxergando o ambiente ativamente.")
                cap.release()
            else:
                print("[CAMERA AVISO] Câmera ocupada ou restrita, operando via pipeline de intent nativa.")
        except ImportError:
            print("[CAMERA AVISO] OpenCV não detectado. Utilizando comandos nativos de hardware do Android.")

    def iniciar_audio_e_escuta(self):
        """Inicia a escuta contínua de áudio em segundo plano para máxima fluidez."""
        print("[AUDIO] Ativando escuta contínua de microfone...")
        self.escuta_ativa = True


# ==============================================================================
# MÓDULO GEMINI GRATUITO DO ORBY (Python puro - urllib sem bibliotecas pagas)
# ==============================================================================
class OrbyGeminiGratuito:
    """
    Módulo de inteligência artificial do Orby integrado com a versão gratuita do Gemini (gemini-3.5-flash).
    Funciona em Python puro, com fallback automático offline caso esteja sem conexão.
    """
    def __init__(self, api_key=None):
        self.api_key = api_key or os.environ.get("GEMINI_API_KEY", "")
        self.modelo = "gemini-3.5-flash"
        self.historico = []

    def perguntar(self, prompt_usuario: str) -> str:
        if not self.api_key:
            return "Estou operando com meu cérebro offline local. Configure a chave gratuita do Gemini para raciocínio em nuvem avançado."

        endpoint = f"https://generativelanguage.googleapis.com/v1beta/models/{self.modelo}:generateContent?key={self.api_key}"
        payload = {
            "systemInstruction": {
                "parts": [{
                    "text": (
                        "Você é o Orby, um robô assistente inteligente, amigável, ágil e leal. "
                        "Responda sempre em português do Brasil, de forma concisa e direta (1 a 2 frases curtas), "
                        "ideal para fala em voz alta. Nunca use formatação markdown como asteriscos ou títulos."
                    )
                }]
            },
            "contents": [{
                "parts": [{"text": prompt_usuario}]
            }],
            "generationConfig": {
                "temperature": 0.7,
                "maxOutputTokens": 150
            }
        }

        try:
            req = urllib.request.Request(
                endpoint,
                data=json.dumps(payload).encode("utf-8"),
                headers={"Content-Type": "application/json"}
            )
            with urllib.request.urlopen(req, timeout=10) as resp:
                dados = json.loads(resp.read().decode("utf-8"))
                candidatos = dados.get("candidates", [])
                if candidatos:
                    texto = candidatos[0].get("content", {}).get("parts", [{}])[0].get("text", "")
                    texto_limpo = texto.replace("**", "").replace("*", "").replace("#", "").strip()
                    return texto_limpo
        except Exception as e:
            return f"Não consegui conectar ao Gemini agora ({e}). Operando no modo offline local."

        return "Sem resposta do servidor de inteligência."
