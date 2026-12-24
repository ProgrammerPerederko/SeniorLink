package com.seniorlink.app.navigation

import com.seniorlink.app.data.Papel

/**
 * Regras de navegação sem dependência do Android, para serem testadas em JVM.
 */
object Navegacao {

    /** Tela que o app abre ao iniciar, conforme a sessão salva no aparelho. */
    fun rotaInicial(
        onboardingConcluido: Boolean,
        usuarioAutenticado: Boolean,
        papel: String?,
        idosoId: String
    ): String = when {
        !onboardingConcluido -> "onboarding"
        !usuarioAutenticado -> "login"
        papel == Papel.RESPONSAVEL -> "responsavel"
        papel == Papel.CUIDADOR -> "cuidador"
        papel == Papel.IDOSO && idosoId.isNotBlank() -> "inicio"
        else -> "login"
    }

    /** Converte os rótulos dos cartões da Home em rotas internas. */
    fun normalizarDestino(destino: String): String {
        val destinoNormalizado = destino
            .trim().lowercase().replace(" ", "")
            .replace("ã", "a").replace("á", "a").replace("â", "a").replace("à", "a")
            .replace("ç", "c").replace("é", "e").replace("ê", "e").replace("í", "i")
            .replace("ó", "o").replace("ô", "o").replace("õ", "o").replace("ú", "u")

        return when (destinoNormalizado) {
            "perfil", "meuperfil" -> "perfil"
            "localizacao" -> "localizacao"
            "lembretes", "novolembrete", "adicionarlembrete" -> "lembretes"
            "aprender" -> "aprender"
            "emergencia" -> "emergencia"
            "falar" -> "falar"
            "golpes" -> "golpes"
            "documentos" -> "documentos"
            "contatos", "contatosdeconfianca" -> "contatos"
            "configuracoes", "configuracao" -> "configuracoes"
            "treinamentoresponsavel" -> "treinamento_responsavel"
            "jogos", "jogo", "cacapalavras" -> "jogos"
            else -> "inicio"
        }
    }
}
