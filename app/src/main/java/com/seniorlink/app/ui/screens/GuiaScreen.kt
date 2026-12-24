package com.seniorlink.app.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.seniorlink.app.R
import com.seniorlink.app.data.Papel
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores

internal data class Modulo(val id: String, val titulo: String, @DrawableRes val icone: Int, val passos: List<String>)

private val emergencia = Modulo("emergencia", "Quando chegar um pedido de ajuda", R.drawable.il_siren, listOf(
    "O celular toca até alguém atender. Toque em \"Estou atendendo\" para quem pediu ajuda saber.",
    "Ligue primeiro para o idoso. Se ele não responder, veja a posição no mapa.",
    "Em risco de vida, ligue para o SAMU, no 192, e tenha a ficha de saúde à mão.",
    "Só encerre o alerta quando a pessoa estiver em segurança."
))
private val rotina = Modulo("rotina", "Lembretes e rotina", R.drawable.il_calendar_clock, listOf(
    "Na Agenda, crie os remédios e consultas. Eles chegam sozinhos ao celular do idoso.",
    "Se um lembrete passar 30 minutos sem confirmação, você recebe um aviso.",
    "Veja em Histórico o que foi feito e em Esquecimentos o que passou. Leve os dois para a consulta."
))
private val falhas = Modulo("falhas", "Se algo não funcionar", R.drawable.il_triangle_alert, listOf(
    "Abra o SeniorLink no celular do idoso e veja se ele está com internet.",
    "Nas configurações do Android, deixe o SeniorLink sem restrição de bateria.",
    "Confira se notificações e localização estão permitidas.",
    "Depois de reiniciar o celular do idoso, abra o SeniorLink uma vez para a localização voltar."
))

internal fun modulosDoGuia(papel: String): List<Modulo> = if (papel == Papel.CUIDADOR) {
    listOf(
        Modulo("inicio_cuidador", "Seu dia como cuidador", R.drawable.il_house, listOf(
            "O Início mostra o que falta fazer hoje e os cuidados de atenção, como alergias.",
            "Marque cada cuidado ao terminar. A família vê quem fez e a que horas.",
            "Se cuidar de mais de uma pessoa, toque em \"Trocar\"."
        )), rotina, emergencia, falhas
    )
} else {
    listOf(
        Modulo("inicio_responsavel", "Primeiros passos", R.drawable.il_house, listOf(
            "Preencha a ficha de saúde. Ela ajuda quem for socorrer.",
            "Em Acessos, gere o código para o celular do idoso e, se precisar, outro para o cuidador.",
            "Em Contatos, deixe na frente quem pode chegar mais rápido."
        )), rotina, emergencia,
        Modulo("autonomia", "Segurança com respeito", R.drawable.il_shield_check, listOf(
            "Converse antes de ligar o aviso de área e a localização. A pessoa precisa saber que está sendo acompanhada.",
            "Em \"O que pode usar\", limite só o necessário.",
            "Combine uma palavra secreta da família para evitar o golpe do falso parente."
        )), falhas
    )
}

/** Orientações por etapas, com progresso guardado no aparelho. */
@Composable
fun GuiaScreen(titulo: String, papel: String, onVoltar: (() -> Unit)? = null, rodape: (@Composable () -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("guia", Context.MODE_PRIVATE) }
    var lidos by remember { mutableStateOf(prefs.getStringSet("lidos", emptySet()).orEmpty().toSet()) }
    var aberto by remember { mutableStateOf<Modulo?>(null) }
    val modulo = aberto
    if (modulo == null) {
        GuiaConteudo(titulo, modulosDoGuia(papel), lidos, onVoltar, { aberto = it }, rodape)
    } else {
        BackHandler { aberto = null }
        ModuloConteudo(modulo, { aberto = null }) {
            lidos = lidos + modulo.id
            prefs.edit { putStringSet("lidos", lidos) }
            aberto = null
        }
    }
}

@Composable
internal fun GuiaConteudo(titulo: String, modulos: List<Modulo>, lidos: Set<String>, onVoltar: (() -> Unit)?, onAbrir: (Modulo) -> Unit, rodape: (@Composable () -> Unit)?) {
    val c = Cores.atual
    val feitos = modulos.count { it.id in lidos }
    Tela(titulo, onVoltar = onVoltar, rodape = rodape) {
        Texto(if (feitos == modulos.size) "Você concluiu o guia." else "$feitos de ${modulos.size} etapas concluídas", tamanho = 20.sp, cor = c.titulo, negrito = true)
        Spacer(Modifier.height(8.dp))
        BarraProgresso(feitos.toFloat() / modulos.size)
        Spacer(Modifier.height(20.dp))
        modulos.forEach { m ->
            val lido = m.id in lidos
            Linha(m.titulo, if (lido) "Concluída" else "${m.passos.size} pontos", if (lido) R.drawable.il_check else m.icone, onClick = { onAbrir(m) }, fundoIcone = if (lido) c.menta else c.ceu)
        }
    }
}

@Composable
internal fun ModuloConteudo(modulo: Modulo, onVoltar: () -> Unit, onConcluir: () -> Unit) {
    Tela(modulo.titulo, onVoltar = onVoltar) {
        modulo.passos.forEachIndexed { i, texto ->
            Row(Modifier.padding(bottom = 18.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Cores.atual.acao), contentAlignment = Alignment.Center) {
                    Texto("${i + 1}", tamanho = tamanhoLimitado(20f), cor = Cores.atual.sobreAcao, negrito = true)
                }
                Spacer(Modifier.width(14.dp))
                Texto(texto, Modifier.weight(1f), 19.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Botao("Li e entendi", onConcluir, icone = R.drawable.il_check, altura = 64.dp)
    }
}
