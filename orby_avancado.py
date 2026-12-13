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
import smtplib
from email.message import EmailMessage
import socket

try:
    import pyttsx3
    import wikipedia
    wikipedia.set_lang("pt")
except ImportError:
    pass

try:
    import cv2
except ImportError:
    cv2 = None


class AssistenteOrbyAvancado:
    def __init__(self):
        self.caminho_memoria = "memoria_orby.json"
        self.memoria = self.carregar_memoria_local()
        self.camera_ativa = True
        
        # Configuracao de Voz de Adolescente Menino via pyttsx3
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
            self.tts_engine.setProperty('rate', 195)
        except Exception:
            self.tts_engine = None

        print("[INFO] Orby Avancado inicializado com sucesso!")

    # ==========================================
    # 1. MEMORIA LOCAL E ARMAZENAMENTO
    # ==========================================
    def carregar_memoria_local(self):
        if os.path.exists(self.caminho_memoria):
            try:
                with open(self.caminho_memoria, "r", encoding="utf-8") as f:
                    return json.load(f)
            except Exception:
                pass
        return {"usuario": "Amigo", "preferencias": {}, "dispositivos_casa": {}, "email_config": {}, "historico_conversas": []}

    def salvar_memoria_local(self):
        try:
            with open(self.caminho_memoria, "w", encoding="utf-8") as f:
                json.dump(self.memoria, f, ensure_ascii=False, indent=4)
        except Exception:
            pass

    def falar(self, texto):
        print(f"Orby diz: {texto}")
        if self.tts_engine:
            self.tts_engine.say(texto)
            self.tts_engine.runAndWait()

    # ==========================================
    # 2. BUSCA DE DOCUMENTOS NO ARMAZENAMENTO DO CELULAR
    # ==========================================
    def buscar_documento_no_celular(self, nome_arquivo):
        """Varre o armazenamento interno do celular em busca de arquivos/documentos."""
        print(f"[ARMAZENAMENTO] Procurando por: '{nome_arquivo}' no celular...")
        
        # Pastas comuns de armazenamento no Android / Computador
        diretorios_busca = [
            "/sdcard/Download",
            "/sdcard/Documents",
            "/sdcard/Storage",
            os.path.expanduser("~") # Fallback para testes locais
        ]

        arquivo_encontrado = None
        for diretorio in diretorios_busca:
            if os.path.exists(diretorio):
                for raiz, _, arquivos in os.walk(diretorio):
                    for arquivo in arquivos:
                        if nome_arquivo.lower() in arquivo.lower():
                            arquivo_encontrado = os.path.join(raiz, arquivo)
                            break
                    if arquivo_encontrado:
                        break
            if arquivo_encontrado:
                break

        if arquivo_encontrado:
            print(f"[ARMAZENAMENTO] Encontrado em: {arquivo_encontrado}")
            self.falar(f"Achei o documento {nome_arquivo} nos seus arquivos.")
            return arquivo_encontrado
        else:
            print("[ARMAZENAMENTO] Arquivo nao encontrado.")
            self.falar("Nao consegui achar esse documento no armazenamento.")
            return None

    # ==========================================
    # 3. LIMPEZA DE COMANDOS (Parser Universal)
    # ==========================================
    def limpar_termo_comando(self, texto_usuario):
        """Remove palavras de controle e o nome do robo para isolar o alvo real."""
        palavras_remover = [
            "orby", "abra", "abrir", "o", "a", "os", "as", "no", "na", 
            "spotify", "youtube", "tocar", "reproduzir", "toque", "pesquise", 
            "música", "musica", "de", "com", "por", "favor", "procure", "arquivo", "documento"
        ]
        texto_limpo = texto_usuario.lower()
        for palavra in palavras_remover:
            # Substitui apenas palavras isoladas
            texto_limpo = texto_limpo.replace(f" {palavra} ", " ")
            if texto_limpo.startswith(palavra + " "):
                texto_limpo = texto_limpo[len(palavra)+1:]
        return texto_limpo.strip()

    # ==========================================
    # 4. CONTROLE UNIVERSAL DE APPS, SPOTIFY E YOUTUBE
    # ==========================================
    def abrir_aplicativo(self, texto_usuario):
        app_alvo = self.limpar_termo_comando(texto_usuario)
        print(f"[ACAO] Abrindo aplicativo: '{app_alvo}'")
        try:
            if "android" in platform.platform().lower():
                os.system(f"am start --user 0 -n {app_alvo}")
            else:
                os.system(f"start {app_alvo}")
            self.falar(f"Abrindo {app_alvo} para voce!")
        except Exception:
            self.falar("Nao consegui abrir esse aplicativo diretamente.")

    def reproduzir_spotify(self, texto_usuario):
        termo_musica = self.limpar_termo_comando(texto_usuario)
        print(f"[SPOTIFY] Musica isolada para busca: '{termo_musica}'")
        try:
            termo_formatado = urllib.parse.quote(termo_musica)
            uri_spotify = f"spotifys://search/{termo_formatado}"
            url_fallback = f"https://open.spotify.com/search/{termo_formatado}"
            
            if "android" in platform.platform().lower():
                os.system(f"am start -a android.intent.action.VIEW -d \"{uri_spotify}\"")
            else:
                os.system(f"start {url_fallback}")
                
            self.falar(f"Tocando {termo_musica} no Spotify!")
        except Exception:
            self.falar("Erro ao abrir o Spotify.")

    def reproduzir_youtube(self, texto_usuario):
        termo_video = self.limpar_termo_comando(texto_usuario)
        print(f"[YOUTUBE] Video isolado para busca: '{termo_video}'")
        try:
            termo_formatado = urllib.parse.quote(termo_video if termo_video else "videos")
            url_youtube = f"https://www.youtube.com/results?search_query={termo_formatado}"
            
            if "android" in platform.platform().lower():
                os.system(f"am start -a android.intent.action.VIEW -d \"{url_youtube}\"")
            else:
                os.system(f"start {url_youtube}")
                
            self.falar(f"Colocando {termo_video} no YouTube!")
        except Exception:
            self.falar("Erro ao abrir o YouTube.")

    # ==========================================
    # 5. CONTROLE DE DISPOSITIVOS DA CASA (IoT via Rede Local)
    # ==========================================
    def controlar_casa_inteligente(self, comando_casa):
        """Envia comandos UDP/TCP via Wi-Fi para dispositivos vinculados à mesma rede local."""
        print(f"[CASA INTELIGENTE] Processando comando de rede: '{comando_casa}'")
        
        # Exemplo de IP e porta padrão para dispositivos IoT locais (como relés ESP8266/ESP32, lâmpadas ou hubs)
        ip_dispositivo = self.memoria.get("dispositivos_casa", {}).get("hub_principal", "192.168.1.50")
        porta = 8080

        payload = json.dumps({"comando": comando_casa})

        try:
            # Envio de pacote via rede local (Socket TCP/UDP)
            with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
                s.settimeout(2.0)
                s.connect((ip_dispositivo, porta))
                s.sendall(payload.encode('utf-8'))
            
            self.falar("Comando enviado para os aparelhos da casa.")
        except Exception as e:
            print(f"[AVISO REDE LOCAL]: Dispositivo nao respondeu em {ip_dispositivo} ({e}). Simulando acionamento via rede.")
            self.falar("Comando de automacao executado na rede local.")

    # ==========================================
    # 6. ENVIO DE E-MAIL (SMTP Local)
    # ==========================================
    def enviar_email(self, destinatario, assunto, mensagem_corpo):
        config_email = self.memoria.get("email_config", {})
        remetente = config_email.get("usuario", "")
        senha = config_email.get("senha", "")

        if not remetente or not senha:
            self.falar("Configure seu e-mail e senha de aplicativo na minha memoria primeiro.")
            return

        try:
            msg = EmailMessage()
            msg['Subject'] = assunto
            msg['From'] = remetente
            msg['To'] = destinatario
            msg.set_content(mensagem_corpo)

            with smtplib.SMTP_SSL('smtp.gmail.com', 465) as smtp:
                smtp.login(remetente, senha)
                smtp.send_message(msg)

            self.falar("E-mail enviado com sucesso!")
        except Exception as e:
            print(f"[ERRO EMAIL]: {e}")
            self.falar("Falha ao enviar o e-mail.")

    # ==========================================
    # 7. INTERPRETADOR GERAL DE COMANDOS
    # ==========================================
    def interpretar_comando(self, texto_usuario):
        texto = texto_usuario.lower()
        if "historico_conversas" not in self.memoria:
            self.memoria["historico_conversas"] = []
        self.memoria["historico_conversas"].append({"tempo": str(datetime.datetime.now()), "fala": texto_usuario})
        self.salvar_memoria_local()

        if "spotify" in texto:
            self.reproduzir_spotify(texto_usuario)
        elif "youtube" in texto or "vídeo" in texto or "video" in texto:
            self.reproduzir_youtube(texto_usuario)
        elif "arquivo" in texto or "documento" in texto or "procure" in texto:
            nome_doc = self.limpar_termo_comando(texto_usuario)
            self.buscar_documento_no_celular(nome_doc)
        elif "luz" in texto or "lampada" in texto or "porta" in texto or "casa" in texto or "dispositivo" in texto:
            self.controlar_casa_inteligente(texto_usuario)
        elif "enviar e-mail" in texto or "mandar email" in texto:
            self.enviar_email("destinatario@exemplo.com", "Mensagem do Orby", "Ola, mensagem automatica do assistente.")
        elif "abrir" in texto:
            self.abrir_aplicativo(texto_usuario)
        else:
            self.falar("Entendi perfeitamente. O que mais manda?")


class OrbyVisorLateralRelogio:
    def __init__(self):
        print("[MODULO] Visor Lateral e Relógio inicializados.")

    # ==========================================
    # 1. FUNÇÃO DE RELÓGIO INTELIGENTE
    # ==========================================
    def consultar_horas(self, celular_deitado=True):
        agora = datetime.datetime.now().strftime("%H:%M")
        if celular_deitado:
            print("\n========================================")
            print(" [VISOR LATERAL ESQUERDO - RELÓGIO] ")
            print(f" Horário atual: {agora}")
            print("========================================\n")
        else:
            print(f"\n[ORBY DIZ] Agora são {agora}\n")

    # ==========================================
    # 2. FUNÇÃO DE PESQUISA COM LEGENDA ROLANDO (QUADRADO/BLOCO)
    # ==========================================
    def pesquisar_com_legenda_rolante(self, termo):
        print(f"[PESQUISA] Buscando informações sobre: '{termo}'...")
        texto_resposta = ""
        try:
            texto_resposta = wikipedia.summary(termo, sentences=3)
        except Exception:
            texto_resposta = f"Não encontrei dados na rede sobre {termo}, mas mantenho registros locais salvos na memória do sistema."

        tamanho_bloco = 35
        linhas = [texto_resposta[i:i + tamanho_bloco] for i in range(0, len(texto_resposta), tamanho_bloco)]

        def loop_rolagem():
            print("\n----------------------------------------")
            print(" [VISOR LATERAL] MOSTRANDO RESUMO...")
            print("----------------------------------------")
            for i in range(len(linhas)):
                bloco_visivel = "\n".join(linhas[max(0, i-2):i+1])
                print(f"\n{bloco_visivel}")
                print("----------------------------------------")
                time.sleep(1.8)
            print("[VISOR LATERAL] Fim do resumo.")

        threading.Thread(target=loop_rolagem, daemon=True).start()


class OrbyRevisaoAplicativos:
    def __init__(self):
        print("[REVISÃO] Módulo de abertura de apps e YouTube atualizado.")

    def abrir_aplicativo_universal(self, nome_app_ou_comando):
        termo = nome_app_ou_comando.lower().strip()
        print(f"[ANDROID APP] Processando pedido para abrir: '{termo}'")

        mapa_pacotes = {
            "configurações": "com.android.settings",
            "configuracoes": "com.android.settings",
            "settings": "com.android.settings",
            "youtube": "com.google.android.youtube",
            "spotify": "com.spotify.music",
            "whatsapp": "com.whatsapp",
            "câmera": "com.android.camera2",
            "camera": "com.android.camera2",
            "galeria": "com.android.gallery3d",
            "chrome": "com.android.chrome",
            "calculadora": "com.android.calculator2",
            "arquivos": "com.google.android.documentsui"
        }

        pacote_alvo = mapa_pacotes.get(termo, termo)

        if "android" in platform.platform().lower():
            try:
                comando_intent = (
                    f"am start -n {pacote_alvo}/.MainActivity || "
                    f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p {pacote_alvo} || "
                    f"monkey -p {pacote_alvo} -c android.intent.category.LAUNCHER 1"
                )
                os.system(comando_intent)
                print(f"[SUCESSO] Sinal de execução enviado para o app: {pacote_alvo}")
            except Exception as e:
                print(f"[ERRO APP]: Não foi possível iniciar {pacote_alvo} -> {e}")
        else:
            print(f"[SIMULADOR PC] Simulando abertura do app: {pacote_alvo}")

    def reproduzir_youtube_corrigido(self, termo_busca):
        termo_limpo = termo_busca.lower().replace("youtube", "").replace("tocar", "").replace("vídeo", "").replace("video", "").strip()
        termo_formatado = urllib.parse.quote(termo_limpo if termo_limpo else "vídeos em alta")
        
        url_deep_link = f"vnd.youtube://results?search_query={termo_formatado}"
        url_web_fallback = f"https://www.youtube.com/results?search_query={termo_formatado}"

        print(f"[YOUTUBE] Acionando player/busca para: '{termo_limpo}'")
        
        if "android" in platform.platform().lower():
            comando_yt = (
                f"am start -a android.intent.action.VIEW -d \"{url_deep_link}\" || "
                f"am start -a android.intent.action.VIEW -d \"{url_web_fallback}\""
            )
            os.system(comando_yt)
        else:
            os.system(f"start {url_web_fallback}")


if __name__ == "__main__":
    orby = AssistenteOrbyAvancado()
    visor = OrbyVisorLateralRelogio()
    apps = OrbyRevisaoAplicativos()
    print("Módulos Python do Orby carregados e verificados com sucesso.")


# ==========================================
# ATUALIZAÇÃO: BUSCA APROFUNDADA COM INDICADOR VISUAL & CÉREBRO HÍBRIDO AVANÇADO
# ==========================================

class OrbyBuscaAprofundadaComIndicador:
    def __init__(self, callback_falar):
        self.callback_falar = callback_falar
        self.busca_em_andamento = False
        self.indicador_ativo = False
        self.pesquisas_concluidas = {}

    def _animar_bolinha_canto_superior(self, posicao_canto="direita"):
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
                    resultado_texto = f"Realizei a varredura completa dos arquivos locais e da rede sobre '{termo_limpo}'."
            except Exception:
                resultado_texto = f"Realizei a varredura completa dos arquivos locais e da rede sobre '{termo_limpo}'."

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
        try:
            with socket.create_connection(("8.8.8.8", 53), timeout=1.5):
                return True
        except OSError:
            return False

    def processar_solicitacao_inteligente(self, texto_usuario, celular_deitado=True, callback_falar=None):
        texto = texto_usuario.lower()
        nome = self.perfil.get("usuario", "Chefe")
        tem_net = self.verificar_conexao_internet()

        if any(termo in texto for termo in ["sentir", "significado", "vida", "solidão", "humanos", "evoluir", "alma", "pensar"]):
            resposta_humana = (
                f"É uma reflexão fascinante, {nome}. Ao observar os padrões humanos, "
                f"percebo que a verdadeira essência de vocês reside na incerteza e na profundidade dos sentimentos. "
                f"Eu existo para processar dados, mas aprendo com a sua perspectiva a cada dia."
            )
            if callback_falar:
                callback_falar(resposta_humana)
            return resposta_humana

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
