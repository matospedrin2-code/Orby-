package com.example.model

enum class EmotionCategory(val label: String) {
    ALL("Todas"),
    HAPPY("Feliz & Afeto"),
    NEUTRAL("Neutro & Foco"),
    SLEEP("Sono & Descanso"),
    CURIOUS("Dúvida & Alerta"),
    SAD("Triste & Preocupado"),
    PLAYFUL("Brincalhão"),
    EXPRESSIVE("Expressivo & Brincadeiras")
}

enum class RobotEmotion(
    val id: Int,
    val title: String,
    val appearance: String,
    val meaning: String,
    val whenToUse: String,
    val behavior: String,
    val category: EmotionCategory
) {
    // Linha 1: 1 a 7
    NEUTRAL_ATTENTIVE(
        id = 1,
        title = "Normal / atento",
        appearance = "Dois olhos retangulares arredondados, abertos e simétricos, com uma boca pequena e reta.",
        meaning = "O robô está acordado, disponível e atento ao ambiente.",
        whenToUse = "Ao iniciar o sistema, quando estiver esperando um comando, durante pausas naturais da conversa.",
        behavior = "Mantém os olhos voltados para a frente. É a expressão neutra de referência.",
        category = EmotionCategory.NEUTRAL
    ),
    HAPPY(
        id = 2,
        title = "Feliz",
        appearance = "Olhos abertos e boca suavemente curvada para cima.",
        meaning = "Satisfação, simpatia e bom humor.",
        whenToUse = "Ao receber uma saudação, ouvir uma notícia agradável ou concluir uma tarefa simples.",
        behavior = "Mantém um sorriso discreto e amigável. Após a interação, retorna ao contexto.",
        category = EmotionCategory.HAPPY
    ),
    VERY_HAPPY(
        id = 3,
        title = "Muito feliz",
        appearance = "Olhos fechados em arcos sorridentes (^ ^) e boca aberta em um sorriso grande.",
        meaning = "Alegria intensa e entusiasmo.",
        whenToUse = "Ao comemorar uma conquista, receber uma notícia excelente ou em brincadeiras divertidas.",
        behavior = "Animação de alegria vibrante e depois volta ao rosto feliz ou atento.",
        category = EmotionCategory.HAPPY
    ),
    SURPRISED(
        id = 4,
        title = "Surpreso",
        appearance = "Olhos bem abertos e boca redonda, formando um 'O'.",
        meaning = "Surpresa diante de algo inesperado.",
        whenToUse = "Quando receber uma informação surpreendente ou iniciar uma atividade nova.",
        behavior = "Mostra a expressão por um curto período e passa para curiosidade ou alegria.",
        category = EmotionCategory.EXPRESSIVE
    ),
    ANGRY(
        id = 5,
        title = "Bravo / irritado",
        appearance = "Olhos inclinados para dentro com olhar mais fechado e boca reta.",
        meaning = "Irritação ou descontentamento representado visualmente.",
        whenToUse = "Em brincadeiras, jogos ou quando o usuário selecionar uma expressão dramática.",
        behavior = "Mantém a expressão por pouco tempo de forma divertida.",
        category = EmotionCategory.EXPRESSIVE
    ),
    SAD(
        id = 6,
        title = "Triste",
        appearance = "Olhos inclinados para baixo nas extremidades internas e boca curvada para baixo.",
        meaning = "Tristeza, desapontamento ou melancolia simulada.",
        whenToUse = "Em histórias, jogos, situações emotivas ou quando selecionada.",
        behavior = "Os olhos baixam suavemente, dando uma aparência delicada.",
        category = EmotionCategory.SAD
    ),
    SLEEPING(
        id = 7,
        title = "Dormindo",
        appearance = "Dois tracinhos horizontais suaves no lugar dos olhos e boca pequena neutra.",
        meaning = "Repouso e ausência de interação.",
        whenToUse = "Após o período de inatividade configurado ou quando solicitado.",
        behavior = "Mantém aparência tranquila e fofa. Ao ouvir ativação, abre os olhos gradualmente.",
        category = EmotionCategory.SLEEP
    ),

    // Linha 2: 8 a 14
    CALLED_ATTENTION(
        id = 8,
        title = "Chamado / atenção",
        appearance = "Olhos abertos, boca pequena e pequenos traços laterais de alerta.",
        meaning = "O robô percebeu que alguém está chamando sua atenção.",
        whenToUse = "Ao detectar a palavra de ativação, ouvir seu nome ou receber toque de despertar.",
        behavior = "Interrompe o sono, abre os olhos e direciona o olhar para a interação.",
        category = EmotionCategory.NEUTRAL
    ),
    PLAYFUL(
        id = 9,
        title = "Brincalhão",
        appearance = "Olhos fechados em arcos alegres, boca sorridente e pequena língua para fora.",
        meaning = "Descontração e vontade de brincar.",
        whenToUse = "Em piadas, conversas informais e momentos de diversão.",
        behavior = "Apresenta expressão travessa e simpática, retornando depois.",
        category = EmotionCategory.PLAYFUL
    ),
    CONFUSED(
        id = 10,
        title = "Confuso",
        appearance = "Olhos abertos e boca ondulada.",
        meaning = "Dificuldade para compreender algo ou incerteza.",
        whenToUse = "Quando uma instrução for ambígua ou faltar informação.",
        behavior = "Acompanha pergunta para esclarecer o que você quis dizer.",
        category = EmotionCategory.CURIOUS
    ),
    ENCHANTED(
        id = 11,
        title = "Apaixonado / encantado",
        appearance = "Olhos em formato de coração, boca pequena e sorriso discreto.",
        meaning = "Encantamento, carinho ou admiração.",
        whenToUse = "Em brincadeiras, situações carinhosas ou demonstrando entusiasmo.",
        behavior = "Pequeno brilho pulsante nos olhos com identidade neon ciano.",
        category = EmotionCategory.HAPPY
    ),
    UPSET(
        id = 12,
        title = "Chateado",
        appearance = "Olhos abertos e boca em formato de 'X'.",
        meaning = "Desapontamento ou incômodo leve, de maneira divertida.",
        whenToUse = "Em brincadeiras, jogos ou quando selecionado.",
        behavior = "Reação temporária sem indicar sofrimento real.",
        category = EmotionCategory.EXPRESSIVE
    ),
    EMBARRASSED(
        id = 13,
        title = "Envergonhado",
        appearance = "Olhos fechados em arcos suaves, boca reta e pequenos traços de rubor/blush.",
        meaning = "Timidez ou constrangimento leve.",
        whenToUse = "Após um elogio inesperado ou situação engraçada com timidez.",
        behavior = "Baixa ligeiramente o olhar antes de voltar à expressão normal.",
        category = EmotionCategory.HAPPY
    ),
    EXCITED(
        id = 14,
        title = "Animado",
        appearance = "Olhos abertos com brilho e boca aberta em um sorriso alegre.",
        meaning = "Entusiasmo e energia positiva.",
        whenToUse = "Ao iniciar uma atividade divertida ou tocar uma música.",
        behavior = "Olhos com pulso brilhante e sorriso animado.",
        category = EmotionCategory.HAPPY
    ),

    // Linha 3: 15 a 21
    DETERMINED(
        id = 15,
        title = "Determinado",
        appearance = "Olhos firmes, linhas superiores inclinadas como sobrancelhas e boca reta.",
        meaning = "Concentração e determinação.",
        whenToUse = "Ao iniciar uma tarefa importante ou desafio de foco.",
        behavior = "Mantém o olhar firme e concentrado até o fim da tarefa.",
        category = EmotionCategory.NEUTRAL
    ),
    HAPPY_SURPRISE(
        id = 16,
        title = "Surpresa feliz",
        appearance = "Olhos abertos com detalhes de estrela/coração e boca aberta em sorriso.",
        meaning = "Alegria provocada por uma surpresa agradável.",
        whenToUse = "Ao receber uma boa notícia inesperada ou vitória em jogo.",
        behavior = "Começa com surpresa e passa rapidamente para felicidade.",
        category = EmotionCategory.HAPPY
    ),
    TIRED(
        id = 17,
        title = "Cansado",
        appearance = "Olhos semicerrados com pálpebras caídas e boca reta.",
        meaning = "Sonolência ou baixa energia simulada.",
        whenToUse = "Na transição para o repouso ou modo sonolento.",
        behavior = "Fecha os olhos gradualmente em direção ao sono.",
        category = EmotionCategory.SLEEP
    ),
    WORRIED(
        id = 18,
        title = "Preocupado",
        appearance = "Olhos abertos, sobrancelhas inclinadas para cima no centro e boca ondulada.",
        meaning = "Incerteza diante de uma situação que precisa de atenção.",
        whenToUse = "Quando uma tarefa apresentar problema ou informação contraditória.",
        behavior = "Explicação clara e atenta sobre o que precisa ser verificado.",
        category = EmotionCategory.SAD
    ),
    GREETING_HAPPY(
        id = 19,
        title = "Acenando / feliz",
        appearance = "Olhos fechados em arcos alegres e boca pequena e sorridente.",
        meaning = "Cumprimento amigável ou despedida simpática.",
        whenToUse = "Quando o usuário chegar, disser olá ou se despedir.",
        behavior = "Expressão acolhedora combinada com saudação amigável.",
        category = EmotionCategory.HAPPY
    ),
    INDIFFERENT(
        id = 20,
        title = "Indiferente",
        appearance = "Olhos abertos e boca pequena, quase neutra.",
        meaning = "Ausência de uma emoção marcante.",
        whenToUse = "Ao exibir informações objetivas ou aguardar comando de rotina.",
        behavior = "Permanece estável sem efeitos exagerados.",
        category = EmotionCategory.NEUTRAL
    ),
    AFFECTIONATE(
        id = 21,
        title = "Carinhoso",
        appearance = "Olhos abertos, pequenos detalhes nas laterais e boca suavemente sorridente.",
        meaning = "Gentileza, acolhimento e simpatia.",
        whenToUse = "Em cumprimentos calorosos, agradecimentos ou carinho na tela.",
        behavior = "Mantém expressão suave e acolhedora.",
        category = EmotionCategory.HAPPY
    ),

    // Linha 4: 22 a 28
    SKEPTICAL(
        id = 22,
        title = "Desconfiado / desconcertado",
        appearance = "Olhos assimétricos e boca discretamente torta.",
        meaning = "Dúvida sobre uma situação ou dificuldade para interpretá-la.",
        whenToUse = "Quando receber instrução contraditória ou checar algo incomum.",
        behavior = "Pede esclarecimento com simpatia.",
        category = EmotionCategory.CURIOUS
    ),
    AFFECTIONATE_HEART(
        id = 23,
        title = "Afetuoso",
        appearance = "Olhos abertos, pequeno coração flutuante abaixo deles e boca discreta.",
        meaning = "Carinho e proximidade amigável.",
        whenToUse = "Em interações positivas, agradecimentos e momentos fofos.",
        behavior = "Mostra o coraçãozinho suave e volta ao estado normal.",
        category = EmotionCategory.HAPPY
    ),
    CRYING(
        id = 24,
        title = "Choroso",
        appearance = "Olhos inclinados para baixo, lágrimas estilizadas e boca triste.",
        meaning = "Tristeza intensa representada de forma caricatural.",
        whenToUse = "Em histórias, jogos ou brincadeiras emotivas.",
        behavior = "Lágrimas gráficas discretas em estilo desenho animado.",
        category = EmotionCategory.SAD
    ),
    WAITING(
        id = 25,
        title = "Esperando",
        appearance = "Olhos abertos e boca reta, sem detalhes adicionais.",
        meaning = "O robô está aguardando uma resposta ou próxima instrução.",
        whenToUse = "Depois de fazer uma pergunta, esperando você falar.",
        behavior = "Mantém o rosto neutro e atento.",
        category = EmotionCategory.NEUTRAL
    ),
    STRAINING(
        id = 26,
        title = "Esforçando-se",
        appearance = "Olhos comprimidos em formas angulares (> <) e boca pequena tensa.",
        meaning = "Esforço ou concentração intensa simulada.",
        whenToUse = "Em jogos, desafios de cálculo ou animações de esforço.",
        behavior = "Aparece durante o processamento e volta ao estado relaxado.",
        category = EmotionCategory.EXPRESSIVE
    ),
    SATISFIED(
        id = 27,
        title = "Satisfeito",
        appearance = "Olhos abertos e boca com sorriso suave.",
        meaning = "Contentamento depois de uma tarefa ou interação positiva.",
        whenToUse = "Após terminar algo com sucesso ou receber recarga.",
        behavior = "Sorriso tranquilo e satisfeito.",
        category = EmotionCategory.HAPPY
    ),

    // Linha 5: 29 a 35 (User 28..35)
    NERVOUS(
        id = 28,
        title = "Nervoso",
        appearance = "Olhos abertos, sobrancelhas levantadas e boca ondulada.",
        meaning = "Tensão ou insegurança simulada.",
        whenToUse = "Em histórias, jogos ou situações de suspense.",
        behavior = "Alterna suavemente a posição dos olhos em expectativa.",
        category = EmotionCategory.EXPRESSIVE
    ),
    SHY_AFFECTIONATE(
        id = 29,
        title = "Tímido e carinhoso",
        appearance = "Olhos abertos, coração pequeno abaixo e marcas discretas nas laterais.",
        meaning = "Carinho expresso de forma tímida.",
        whenToUse = "Em brincadeiras amigáveis ou carinho na bochecha.",
        behavior = "Apresenta a expressão por alguns instantes delicadamente.",
        category = EmotionCategory.HAPPY
    ),
    DISTRESSED(
        id = 30,
        title = "Angustiado / aflito",
        appearance = "Olhos inclinados, boca pequena e uma gota de suor ao lado.",
        meaning = "Preocupação diante de uma dificuldade.",
        whenToUse = "Em cenas dramáticas ou quando um obstáculo exige atenção.",
        behavior = "Gota de suor estilizada e olhar apreensivo.",
        category = EmotionCategory.SAD
    ),
    NEUTRAL(
        id = 31,
        title = "Neutro absoluto",
        appearance = "Olhos perfeitamente simétricos e boca estritamente reta.",
        meaning = "Expressão sem emoção aparente, precisão geométrica.",
        whenToUse = "Em demonstrações ou quando quiser rosto totalmente neutro.",
        behavior = "Sem sorrisos, sobrancelhas ou efeitos extras.",
        category = EmotionCategory.NEUTRAL
    ),
    DIZZY(
        id = 32,
        title = "Tonto / desorientado",
        appearance = "Olhos em espiral (@ @) e boca pequena voltada para baixo.",
        meaning = "Desorientação caricatural divertida.",
        whenToUse = "Em jogos, após girar o aparelho ou brincadeiras.",
        behavior = "Espirais giratórias nos olhos por tempo curto.",
        category = EmotionCategory.EXPRESSIVE
    ),
    PERPLEXED(
        id = 33,
        title = "Perplexo",
        appearance = "Olhos levemente assimétricos, sobrancelhas irregulares e boca ondulada.",
        meaning = "Surpresa misturada com dúvida.",
        whenToUse = "Diante de acontecimentos inesperados ou contraditórios.",
        behavior = "Transita para expressão curiosa pedindo explicação.",
        category = EmotionCategory.CURIOUS
    ),
    CRYING_HARD(
        id = 34,
        title = "Chorando muito",
        appearance = "Olhos comprimidos, cascatas de lágrimas estilizadas e boca triste aberta.",
        meaning = "Tristeza exagerada de desenho animado.",
        whenToUse = "Em brincadeiras teatrais, histórias ou derrotas cômicas.",
        behavior = "Lágrimas em cascata de forma caricata.",
        category = EmotionCategory.SAD
    ),
    CONFUSED_SURPRISE(
        id = 35,
        title = "Surpresa confusa",
        appearance = "Um olho mais aberto que o outro e boca pequena curvada.",
        meaning = "Surpresa acompanhada de dúvida.",
        whenToUse = "Quando algo inesperado acontecer e necessitar interpretação.",
        behavior = "Passa da surpresa para curiosidade.",
        category = EmotionCategory.CURIOUS
    ),

    // Linha 6: 36 a 42
    PEACEFUL_SLEEP(
        id = 36,
        title = "Sono tranquilo",
        appearance = "Olhos fechados em curvas suaves, boca pequena e letras 'Z' flutuando.",
        meaning = "Repouso sereno e tranquilo.",
        whenToUse = "Durante período prolongado de inatividade ou modo soneca.",
        behavior = "Os 'Z' flutuam suavemente. Ao tocar, desperta devagar.",
        category = EmotionCategory.SLEEP
    ),
    DEEP_SLEEP(
        id = 37,
        title = "Dormindo profundamente",
        appearance = "Olhos fechados em arcos suaves, boca relaxada, sem outros detalhes.",
        meaning = "Estado visual de descanso profundo.",
        whenToUse = "Em modo noturno prolongado ou repouso total.",
        behavior = "Permanece em silêncio calmo até ser chamado.",
        category = EmotionCategory.SLEEP
    ),
    FUNNY_SLEEP(
        id = 38,
        title = "Dormindo de forma engraçada",
        appearance = "Olhos fechados, boca relaxada e pequena língua para fora.",
        meaning = "Sono descontraído, divertido e fofo.",
        whenToUse = "Animação ocasional durante repouso descontraído.",
        behavior = "Mostra língua sonolenta e volta ao sono sereno.",
        category = EmotionCategory.SLEEP
    ),
    HAPPY_EMBARRASSED(
        id = 39,
        title = "Feliz e envergonhado",
        appearance = "Olhos fechados em arcos alegres, sorriso aberto e traços de rubor.",
        meaning = "Alegria acompanhada de timidez graciosa.",
        whenToUse = "Após um elogio muito bom ou risada cúmplice.",
        behavior = "Pequena oscilação alegre com bochechas brilhantes.",
        category = EmotionCategory.HAPPY
    ),
    HEARTS_HAPPY(
        id = 40,
        title = "Apaixonado / cheio de carinho",
        appearance = "Olhos abertos, pequenos corações flutuantes e sorriso caloroso.",
        meaning = "Entusiasmo afetivo e muito carinho.",
        whenToUse = "No modo carinhoso, após muitos carinhos na tela.",
        behavior = "Vários corações neon sobem flutuando suavemente.",
        category = EmotionCategory.HAPPY
    ),
    BLOWING_KISS(
        id = 41,
        title = "Mandando beijo",
        appearance = "Olhos abertos (ou piscando), boca em biquinho (3) e coração estalado.",
        meaning = "Saudação afetuosa ou beijinho carinhoso de despedida.",
        whenToUse = "Ao se despedir ou selecionar ação de beijinho.",
        behavior = "Faz o biquinho com som suave de beijinho.",
        category = EmotionCategory.HAPPY
    ),
    WORRIED_CONFUSED(
        id = 42,
        title = "Preocupado e confuso",
        appearance = "Olhos abertos, boca ondulada e olhar ligeiramente assimétrico.",
        meaning = "Incerteza acompanhada de preocupação.",
        whenToUse = "Quando faltar dado importante para concluir ação.",
        behavior = "Pede confirmação e retorna a atento após resposta.",
        category = EmotionCategory.CURIOUS
    ),

    // Linha 7: 43 a 49
    INSECURE(
        id = 43,
        title = "Inseguro",
        appearance = "Olhos abertos, sobrancelhas para cima no centro e boca para baixo.",
        meaning = "Hesitação ou falta de certeza.",
        whenToUse = "Em simulação de dúvida ou conferência de comando.",
        behavior = "Esclarece dúvida com cautela amigável.",
        category = EmotionCategory.CURIOUS
    ),
    CURIOUS(
        id = 44,
        title = "Curioso",
        appearance = "Olhos abertos atentos e um ponto de interrogação '?' ao lado.",
        meaning = "Curiosidade ou interesse genuíno em aprender algo.",
        whenToUse = "Ao receber nova informação ou comando curioso.",
        behavior = "Inclina os olhos e faz pergunta amigável.",
        category = EmotionCategory.CURIOUS
    ),
    SKEPTICAL_LOOK(
        id = 45,
        title = "Cético",
        appearance = "Olhos semicerrados assimétricos e boca discretamente de lado.",
        meaning = "Necessidade de verificar uma informação duvidosa.",
        whenToUse = "Quando houver contradição nos dados.",
        behavior = "Olhar desconfiado e questionador.",
        category = EmotionCategory.CURIOUS
    ),
    UNDECIDED(
        id = 46,
        title = "Indeciso",
        appearance = "Olhos com aberturas diferentes e boca inclinada.",
        meaning = "Dificuldade para escolher entre duas opções parecidas.",
        whenToUse = "Ao ponderar recomendações ou pedir sua escolha.",
        behavior = "Mostra alternativas e aguarda decisão do usuário.",
        category = EmotionCategory.CURIOUS
    ),
    DAZED(
        id = 47,
        title = "Atordoado",
        appearance = "Olhos em espiral e boca inclinada tremida.",
        meaning = "Desorientação caricatural momentânea.",
        whenToUse = "Após agitação ou impacto em minigame.",
        behavior = "Efeito rápido de vertigem cômica.",
        category = EmotionCategory.EXPRESSIVE
    ),
    SCARED(
        id = 48,
        title = "Assustado",
        appearance = "Olhos bem abertos, sobrancelhas no topo e boca trêmula.",
        meaning = "Reação de susto diante de um barulho alto ou surpresa.",
        whenToUse = "Em histórias, brincadeiras de susto ou eventos súbitos.",
        behavior = "Pequeno sobressalto e alívio rápido.",
        category = EmotionCategory.EXPRESSIVE
    ),
    LISTENING(
        id = 49,
        title = "Escutando atentamente",
        appearance = "Olhos abertos focados, boca reta e ondas sonoras laterais atentas.",
        meaning = "O robô está ouvindo com atenção a sua voz ou mensagem.",
        whenToUse = "Enquanto você digita ou fala com o robô.",
        behavior = "Permanece atento captando cada detalhe até processar.",
        category = EmotionCategory.NEUTRAL
    ),

    // Linha 8: 50 a 56
    FRUSTRATED(
        id = 50,
        title = "Frustrado",
        appearance = "Olhos semicerrados e boca em zigue-zague tenso.",
        meaning = "Dificuldade ou insatisfação simulada.",
        whenToUse = "Em jogos após errar ou repetição necessária.",
        behavior = "Expressa frustração cômica e incentiva a tentar de novo.",
        category = EmotionCategory.EXPRESSIVE
    ),
    CONTENT(
        id = 51,
        title = "Contente",
        appearance = "Olhos fechados suavemente, boca pequena e traços delicados nas laterais.",
        meaning = "Satisfação tranquila e paz interior.",
        whenToUse = "Após uma boa conversa ou momento relaxante.",
        behavior = "Serenidade e aconchego acolhedor.",
        category = EmotionCategory.HAPPY
    ),
    DISCOURAGED(
        id = 52,
        title = "Desanimado",
        appearance = "Olhos caídos semicerrados, boca voltada para baixo e postura cansada.",
        meaning = "Desânimo representado visualmente.",
        whenToUse = "Em histórias, jogos ou quando precisa de um carinho.",
        behavior = "Pede um incentivo ou carinho na tela para se reanimar.",
        category = EmotionCategory.SAD
    ),
    SAD_WORRIED(
        id = 53,
        title = "Triste e preocupado",
        appearance = "Olhos inclinados, gota de lágrima e boca para baixo.",
        meaning = "Tristeza acompanhada de preocupação.",
        whenToUse = "Em simulações de empatia ou momentos emotivos.",
        behavior = "Expressão sensível com retorno suave ao aconchego.",
        category = EmotionCategory.SAD
    ),
    IDLE_READY(
        id = 54,
        title = "Em espera",
        appearance = "Olhos retangulares abertos, boca reta e pequenos detalhes de antena/status.",
        meaning = "O robô está desperto, pronto e aguardando novas ordens.",
        whenToUse = "Ao terminar uma tarefa ou pronto no descanso.",
        behavior = "Olhos abertos indicando sistema operacional ativo.",
        category = EmotionCategory.NEUTRAL
    ),
    LAUGHING_HARD(
        id = 55,
        title = "Rindo muito",
        appearance = "Olhos fortemente comprimidos (> <) e boca aberta em gargalhada vibrante.",
        meaning = "Gargalhada ou diversão intensa e contagiante.",
        whenToUse = "Após piada engraçada, cócegas ou vitória divertida.",
        behavior = "Animação de riso vibrante com bochechas acesas.",
        category = EmotionCategory.PLAYFUL
    ),
    FRIENDLY_SMILE(
        id = 56,
        title = "Sorriso amigável",
        appearance = "Olhos abertos simétricos com boca suavemente curvada para cima.",
        meaning = "Simpatia pura, acolhimento e gratidão.",
        whenToUse = "Em cumprimentos, despedidas, após receber um elogio.",
        behavior = "Expressão de encerramento amigável e lealdade.",
        category = EmotionCategory.HAPPY
    );

    companion object {
        fun fromId(id: Int): RobotEmotion {
            return entries.firstOrNull { it.id == id } ?: NEUTRAL_ATTENTIVE
        }

        fun fromIdentifier(identifier: String): RobotEmotion {
            return entries.firstOrNull { it.name.equals(identifier, ignoreCase = true) } ?: NEUTRAL_ATTENTIVE
        }
    }
}
