package com.seniorlink.app.util

import com.seniorlink.app.data.Contato
import java.text.Normalizer

/** O que a pessoa pediu falando. */
sealed interface ComandoVoz {
    data object Ajuda : ComandoVoz
    data class Ligar(val contato: Contato) : ComandoVoz
    data object LigarParaQuem : ComandoVoz
    data object MeuDia : ComandoVoz
    data object Horas : ComandoVoz
    data class Abrir(val tela: String, val fala: String) : ComandoVoz
    data object NaoEntendi : ComandoVoz
}

/** Interpreta frases curtas em português, sem enviar nada para um serviço de IA. */
object InterpreteDeVoz {
    val SAMU = Contato(nome = "SAMU", parentesco = "Emergência médica", telefone = "192")

    fun palavras(frase: String): List<String> =
        Normalizer.normalize(frase.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }

    fun interpretar(frase: String, contatos: List<Contato>): ComandoVoz {
        val p = palavras(frase)
        fun tem(vararg opcoes: String) = p.any { it in opcoes }

        // Socorro vem antes de tudo: "me ajuda a ligar" ainda é tratado como ligação.
        val querLigar = p.any { it.startsWith("lig") || it.startsWith("telefon") || it == "chamar" || it == "chama" }
        if (tem("samu", "ambulancia", "192")) return ComandoVoz.Ligar(SAMU)
        if (tem("socorro", "emergencia") || (tem("cai") && !querLigar)) return ComandoVoz.Ajuda
        if (querLigar) {
            val achado = contatos.firstOrNull { c -> palavras(c.nome).any { it.length >= 3 && it in p } }
                ?: contatos.firstOrNull { c -> palavras(c.parentesco).any { it.length >= 3 && it in p } }
            return achado?.let { ComandoVoz.Ligar(it) } ?: ComandoVoz.LigarParaQuem
        }
        return when {
            tem("ajuda", "ajudar", "ajude") -> ComandoVoz.Ajuda
            tem("golpe", "golpes", "pix") -> ComandoVoz.Abrir("golpes", "Vamos conferir se é golpe.")
            tem("remedio", "remedios", "lembrete", "lembretes", "agenda", "consulta", "hoje") -> ComandoVoz.MeuDia
            tem("meu") && tem("dia") -> ComandoVoz.MeuDia
            tem("horas", "hora", "dia", "data") -> ComandoVoz.Horas
            tem("onde", "mapa", "localizacao", "perdido", "perdida") -> ComandoVoz.Abrir("localizacao", "Abrindo o mapa.")
            tem("jogo", "jogos", "jogar", "brincar") -> ComandoVoz.Abrir("jogos", "Abrindo os jogos.")
            tem("aprender", "licao", "internet", "wifi", "som", "letra", "bateria") -> ComandoVoz.Abrir("aprender", "Abrindo as lições.")
            tem("contato", "contatos") -> ComandoVoz.Abrir("contatos", "Abrindo os contatos.")
            else -> ComandoVoz.NaoEntendi
        }
    }
}
