package com.seniorlink.app.ui.screens

internal data class Ditado(val inicio: String, val fim: String, val outras: List<String>)

internal val ditados = listOf(
    Ditado("Água mole em pedra dura, tanto bate até que…", "Fura", listOf("Seca", "Quebra")),
    Ditado("De grão em grão, a galinha…", "Enche o papo", listOf("Aprende a voar", "Canta cedo")),
    Ditado("Quem canta seus males…", "Espanta", listOf("Esquece", "Acalma")),
    Ditado("Mais vale um pássaro na mão do que…", "Dois voando", listOf("Um na gaiola", "Três cantando")),
    Ditado("Em terra de cego, quem tem um olho é…", "Rei", listOf("Guia", "Mestre")),
    Ditado("Deus ajuda quem cedo…", "Madruga", listOf("Trabalha", "Almoça")),
    Ditado("Quem com ferro fere, com ferro…", "Será ferido", listOf("Será pago", "Vai embora")),
    Ditado("A pressa é inimiga da…", "Perfeição", listOf("Preguiça", "Paciência")),
    Ditado("Quem não tem cão caça com…", "Gato", listOf("Rato", "Vara")),
    Ditado("Casa de ferreiro, espeto de…", "Pau", listOf("Ferro", "Prata")),
    Ditado("Filho de peixe…", "Peixinho é", listOf("Sabe pescar", "Mora no mar")),
    Ditado("Devagar se vai…", "Ao longe", listOf("Para casa", "Sem cansar")),
    Ditado("Quem espera sempre…", "Alcança", listOf("Descansa", "Reclama")),
    Ditado("Cada macaco no seu…", "Galho", listOf("Canto", "Quintal")),
    Ditado("Em boca fechada não entra…", "Mosca", listOf("Comida", "Vento")),
    Ditado("Uma andorinha só não faz…", "Verão", listOf("Ninho", "Barulho")),
    Ditado("O barato sai…", "Caro", listOf("Rápido", "Bom")),
    Ditado("A cavalo dado não se olha…", "Os dentes", listOf("O preço", "A sela")),
    Ditado("Quem ri por último…", "Ri melhor", listOf("Ri sozinho", "Chora depois")),
    Ditado("Antes tarde do que…", "Nunca", listOf("Cedo", "Amanhã")),
    Ditado("Nem tudo que reluz é…", "Ouro", listOf("Prata", "Vidro")),
    Ditado("Quem semeia vento colhe…", "Tempestade", listOf("Chuva", "Flores")),
    Ditado("Roupa suja se lava…", "Em casa", listOf("No rio", "Com sabão")),
    Ditado("Depois da tempestade vem a…", "Bonança", listOf("Enchente", "Noite"))
)

internal data class Intruso(val pergunta: String, val itens: List<Pair<String, String>>, val resposta: String, val porque: String)

internal val intrusos = listOf(
    Intruso("Três são frutas.", listOf("🍌" to "Banana", "🍎" to "Maçã", "🚗" to "Carro", "🍇" to "Uva"), "Carro", "Carro não é fruta."),
    Intruso("Três são animais.", listOf("🐶" to "Cachorro", "🌻" to "Girassol", "🐱" to "Gato", "🐦" to "Pássaro"), "Girassol", "Girassol é uma flor."),
    Intruso("Três são da cozinha.", listOf("☕" to "Xícara", "🥄" to "Colher", "👟" to "Tênis", "🍳" to "Frigideira"), "Tênis", "Tênis é para calçar."),
    Intruso("Três são de vestir.", listOf("👗" to "Vestido", "👒" to "Chapéu", "🧦" to "Meia", "🍞" to "Pão"), "Pão", "Pão é de comer."),
    Intruso("Três voam.", listOf("✈️" to "Avião", "🦋" to "Borboleta", "🐢" to "Tartaruga", "🐝" to "Abelha"), "Tartaruga", "Tartaruga não voa."),
    Intruso("Três vivem na água.", listOf("🐟" to "Peixe", "🐬" to "Golfinho", "🦀" to "Caranguejo", "🐴" to "Cavalo"), "Cavalo", "Cavalo vive na terra."),
    Intruso("Três são instrumentos.", listOf("🎸" to "Violão", "🎹" to "Piano", "🥁" to "Tambor", "📺" to "Televisão"), "Televisão", "Televisão não é instrumento."),
    Intruso("Três são meios de transporte.", listOf("🚌" to "Ônibus", "🚲" to "Bicicleta", "🛏️" to "Cama", "🚂" to "Trem"), "Cama", "Cama é para dormir."),
    Intruso("Três são doces.", listOf("🍰" to "Bolo", "🧄" to "Alho", "🍫" to "Chocolate", "🍯" to "Mel"), "Alho", "Alho não é doce."),
    Intruso("Três aparecem no céu.", listOf("☀️" to "Sol", "🌙" to "Lua", "⭐" to "Estrela", "🪑" to "Cadeira"), "Cadeira", "Cadeira fica em casa."),
    Intruso("Três são legumes ou verduras.", listOf("🥕" to "Cenoura", "🥬" to "Alface", "🔑" to "Chave", "🥔" to "Batata"), "Chave", "Chave abre portas."),
    Intruso("Três são de ler ou escrever.", listOf("📖" to "Livro", "✏️" to "Lápis", "📰" to "Jornal", "⚽" to "Bola"), "Bola", "Bola é para jogar."),
    Intruso("Três são bebidas.", listOf("🥛" to "Leite", "🧀" to "Queijo", "☕" to "Café", "🧃" to "Suco"), "Queijo", "Queijo é de comer."),
    Intruso("Três são flores.", listOf("🌹" to "Rosa", "🌷" to "Tulipa", "🌻" to "Girassol", "🎈" to "Balão"), "Balão", "Balão não é flor.")
)

internal data class Palavra(val texto: String, val dica: String)

/** Sem palavras com acento: as letras da tela não têm acento. */
internal val palavras = listOf(
    Palavra("JARDIM", "Lugar com flores, plantas e árvores"), Palavra("PANELA", "Vai ao fogo com a comida"),
    Palavra("JANELA", "Por onde entra a luz em casa"), Palavra("SAPATO", "Usamos nos pés"),
    Palavra("CADEIRA", "Serve para sentar"), Palavra("CHUVA", "Água que cai do céu"),
    Palavra("LIVRO", "Tem páginas e histórias"), Palavra("PEIXE", "Vive na água e nada"),
    Palavra("ESTRELA", "Brilha no céu à noite"), Palavra("GALINHA", "Bota ovos"),
    Palavra("PRAIA", "Tem areia e mar"), Palavra("BANANA", "Fruta amarela que descascamos"),
    Palavra("CAMISA", "Roupa com botões"), Palavra("LEITE", "Bebida branca que vem da vaca"),
    Palavra("TOALHA", "Seca o corpo depois do banho"), Palavra("ESCADA", "Tem degraus para subir"),
    Palavra("ROSA", "Flor que tem espinhos"), Palavra("VIZINHO", "Mora ao lado"),
    Palavra("BOLO", "Tem no aniversário, com velinhas"), Palavra("CARTA", "Mensagem de papel no envelope")
)
