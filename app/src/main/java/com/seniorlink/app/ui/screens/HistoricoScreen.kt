package com.seniorlink.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.data.DiaDeCuidados
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HistoricoScreen(idosoId: String, onVoltar: () -> Unit) {
    val dias by remember(idosoId) { SeniorLinkRepository().observarHistorico(idosoId) }.collectAsState(initial = null as List<DiaDeCuidados>?)
    HistoricoConteudo(dias, relogio(), onVoltar)
}

@Composable
internal fun HistoricoConteudo(dias: List<DiaDeCuidados>?, agora: Long, onVoltar: () -> Unit) {
    val formato = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    Tela("Histórico", "O que foi confirmado nos últimos dias.", onVoltar = onVoltar) {
        if (dias != null && dias.isEmpty()) Texto("Os cuidados confirmados a partir de agora aparecem aqui.", tamanho = 19.sp)
        dias.orEmpty().forEach { dia ->
            Secao(runCatching { formato.parse(dia.dia)?.time }.getOrNull()?.let { rotuloDoDia(it, agora) } ?: dia.dia)
            Cartao(Modifier.padding(bottom = 16.dp)) {
                dia.feitos.forEachIndexed { i, feito ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Cores.atual.linha)
                    Texto(feito.titulo, tamanho = 19.sp, cor = Cores.atual.titulo, negrito = true)
                    Texto(
                        "Marcado para ${feito.horario}, feito às ${feito.hora}" + if (feito.por.isBlank()) "" else ", por ${feito.por}",
                        tamanho = 17.sp, cor = Cores.atual.textoSuave
                    )
                }
            }
        }
    }
}
