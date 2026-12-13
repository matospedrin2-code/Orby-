import pygame
import time
import sys

# Inicializa o Pygame (Biblioteca pronta de Python para gráficos e animações perfeitas)
pygame.init()

# Configura a tela do celular (Modo tela cheia ou resolução dedicada)
LARGURA, ALTURA = 720, 1280
TELA = pygame.display.set_mode((LARGURA, ALTURA))
pygame.display.set_caption("Orby Assistant")

# Cores
PRETO = (10, 10, 10)
BRANCO = (240, 240, 240)
AZUL_NEON = (0, 200, 255)

# Fontes
FONTE_TITULO = pygame.font.SysFont("Arial", 60, bold=True)
FONTE_ROSTO = pygame.font.SysFont("Courier", 50, bold=True)

def animacao_boot_grafica():
    """Animação de Inicialização real, bonita e gráfica usando Pygame."""
    
    # --- FASE 1: O Brilho e o Nome Orby se formando ---
    passos_nome = ["O . . .", "Or . .", "Orby"]
    for texto in passos_nome:
        TELA.fill(PRETO)
        
        # Desenha um brilho central simulado (círculo gradiente leve)
        pygame.draw.circle(TELA, (20, 40, 60), (LARGURA // 2, ALTURA // 2), 150)
        
        # Renderiza o texto do nome centralizado
        superficie_texto = FONTE_TITULO.render(texto, True, AZUL_NEON)
        retangulo_texto = superficie_texto.get_rect(center=(LARGURA // 2, ALTURA // 2))
        TELA.blit(superficie_texto, retangulo_texto)
        
        pygame.display.flip()
        time.sleep(0.8)

    # --- FASE 2: A Transição para o Rostinho ---
    TELA.fill(PRETO)
    aviso_transicao = FONTE_ROSTO.render("[ = _ = ]", True, BRANCO)
    ret_aviso = aviso_transicao.get_rect(center=(LARGURA // 2, ALTURA // 2))
    TELA.blit(aviso_transicao, ret_aviso)
    pygame.display.flip()
    time.sleep(1.5)

    # --- FASE 3: O Acordar (Olhando para os lados) ---
    posicoes_olhar = [
        ("[ < _ < ]", "Olhando esquerda"),
        ("[ > _ > ]", "Olhando direita"),
        ("[ - _ - ]", "Centralizado e pronto")
    ]
    
    for rosto, descricao in posicoes_olhar:
        TELA.fill(PRETO)
        sup_rosto = FONTE_ROSTO.render(rosto, True, AZUL_NEON)
        ret_rosto = sup_rosto.get_rect(center=(LARGURA // 2, ALTURA // 2))
        TELA.blit(sup_rosto, ret_rosto)
        pygame.display.flip()
        time.sleep(0.7)

    print("[BOOT] Animação concluída com sucesso!")

if __name__ == "__main__":
    # Executa a animação gráfica de boot
    animacao_boot_grafica()
    
    # Loop principal para manter a janela aberta sem fechar sozinha
    executando = True
    while executando:
        for evento in pygame.event.get():
            if evento.type == pygame.QUIT:
                executando = False
        
        TELA.fill(PRETO)
        # Aqui entra o loop principal do Orby rodando na tela gráfica bonitinha
        sup_idle = FONTE_ROSTO.render("[ 0 _ 0 ] ORBY ATIVO", True, AZUL_NEON)
        TELA.blit(sup_idle, sup_idle.get_rect(center=(LARGURA // 2, ALTURA // 2)))
        pygame.display.flip()
        
    pygame.quit()
    sys.exit()
