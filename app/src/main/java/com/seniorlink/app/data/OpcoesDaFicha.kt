package com.seniorlink.app.data

/**
 * Opções prontas da ficha de saúde. No banco continua um texto só, separado por vírgulas,
 * então fichas antigas e a tela bloqueada seguem funcionando.
 */
data class ListaDaFicha(val opcoes: List<String>, val nenhuma: String) {
    val todas: List<String> get() = listOf(nenhuma) + opcoes

    /** Separa o texto salvo no que é opção conhecida e no que a pessoa escreveu. */
    fun ler(texto: String): EscolhaDaFicha {
        // "0,5 mg" não pode ser quebrado: vírgula entre números faz parte da dose.
        val itens = texto.split(Regex(",(?!\\d)|;|\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val marcadas = itens.mapNotNull { item -> todas.firstOrNull { it.equals(item, ignoreCase = true) } }.distinct()
        val outros = itens.filter { item -> todas.none { it.equals(item, ignoreCase = true) } }.joinToString(", ")
        return EscolhaDaFicha(marcadas, outros)
    }

    /** Marcar "nenhuma" limpa o resto; marcar qualquer outra tira o "nenhuma". */
    fun alternar(escolha: EscolhaDaFicha, opcao: String): EscolhaDaFicha = when {
        opcao in escolha.marcadas -> escolha.copy(marcadas = escolha.marcadas - opcao)
        opcao == nenhuma -> EscolhaDaFicha(listOf(nenhuma), "")
        else -> escolha.copy(marcadas = escolha.marcadas - nenhuma + opcao)
    }

    fun escrever(escolha: EscolhaDaFicha, outros: String): EscolhaDaFicha =
        EscolhaDaFicha(if (outros.isBlank()) escolha.marcadas else escolha.marcadas - nenhuma, outros)
}

data class EscolhaDaFicha(val marcadas: List<String> = emptyList(), val outros: String = "") {
    val texto: String get() = (marcadas + outros.trim()).filter { it.isNotBlank() }.joinToString(", ")
}

object OpcoesDaFicha {
    const val SANGUE_NAO_SEI = "Não sei"
    val sangue = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", SANGUE_NAO_SEI)
    val idades = (50..109).groupBy { it / 10 * 10 }

    val condicoes = ListaDaFicha(
        listOf(
            "Pressão alta", "Diabetes", "Colesterol alto", "Problema no coração", "Já teve AVC", "Asma ou bronquite",
            "Artrose", "Osteoporose", "Alzheimer", "Parkinson", "Problema nos rins", "Tireoide", "Depressão", "Baixa visão", "Baixa audição"
        ),
        "Nenhuma condição"
    )
    val alergias = ListaDaFicha(
        listOf(
            "Dipirona", "Penicilina", "Ibuprofeno", "AAS", "Sulfa", "Contraste de exame", "Látex",
            "Leite", "Ovo", "Amendoim", "Camarão", "Glúten", "Picada de inseto"
        ),
        "Nenhuma alergia"
    )
    val remedios = ListaDaFicha(
        listOf(
            "Losartana", "Enalapril", "Anlodipino", "Hidroclorotiazida", "Atenolol", "Metformina", "Insulina", "Sinvastatina",
            "AAS", "Omeprazol", "Levotiroxina", "Varfarina", "Clopidogrel"
        ),
        "Nenhum remédio"
    )

    /** Fichas antigas podem ter "o +" ou "O positivo". */
    fun sangueDe(texto: String): String {
        val limpo = texto.uppercase().replace(" ", "").replace("POSITIVO", "+").replace("NEGATIVO", "-")
        return sangue.firstOrNull { it == limpo } ?: if (texto.isBlank()) "" else SANGUE_NAO_SEI.takeIf { texto.startsWith("n", true) } ?: texto
    }
}
