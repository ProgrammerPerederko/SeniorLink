package com.seniorlink.app.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.Botao
import com.seniorlink.app.ui.components.Icone
import com.seniorlink.app.ui.components.Texto
import com.seniorlink.app.ui.components.Titulo
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.launch

private data class PaginaBoasVindas(val titulo: String, val descricao: String, @DrawableRes val imagem: Int?)

private val paginas = listOf(
    PaginaBoasVindas(
        "Cuidado hoje, mais liberdade amanhã",
        "O SeniorLink ajuda você a estar sempre por perto, com segurança e praticidade.",
        R.drawable.onboarding_cuidado
    ),
    PaginaBoasVindas(
        "Cuidado e rotina sem complicação",
        "Acompanhe horários de remédios, lembretes e atividades do dia com facilidade.",
        null
    ),
    PaginaBoasVindas(
        "Localização e apoio em tempo real",
        "Familiares e cuidadores acompanham tudo com tranquilidade e respeito à autonomia.",
        R.drawable.onboarding_localizacao
    ),
    PaginaBoasVindas(
        "Aprendizado simples, no seu ritmo",
        "Tutoriais práticos e claros para usar o celular com total confiança.",
        R.drawable.onboarding_aprendizado
    )
)

@Composable
fun SplashScreen(onContinuar: () -> Unit, paginaInicial: Int = 0) {
    val pager = rememberPagerState(initialPage = paginaInicial, pageCount = { paginas.size })
    val escopo = rememberCoroutineScope()
    val c = Cores.atual
    val ultima = pager.currentPage == paginas.lastIndex

    Column(Modifier.fillMaxSize().background(c.fundo)) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.End) {
            if (!ultima) {
                Box(
                    Modifier.fillMaxHeight().clip(CircleShape).clickable(role = Role.Button, onClick = onContinuar).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Texto("Pular", tamanho = 19.sp, cor = c.titulo, negrito = true) }
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { indice ->
            val pagina = paginas[indice]
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f).background(c.menta), contentAlignment = Alignment.Center) {
                    if (pagina.imagem != null) {
                        Image(
                            painterResource(pagina.imagem), null,
                            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp), contentScale = ContentScale.Fit
                        )
                    } else {
                        ExemploDeRotina()
                    }
                }
                Column(Modifier.fillMaxWidth().weight(0.72f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp)) {
                    Titulo(pagina.titulo, tamanho = 30.sp)
                    Spacer(Modifier.height(12.dp))
                    Texto(pagina.descricao, tamanho = 20.sp)
                }
            }
        }
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(paginas.size) { i ->
                val ativa = i == pager.currentPage
                Box(Modifier.size(width = if (ativa) 34.dp else 12.dp, height = 12.dp).clip(CircleShape).background(if (ativa) c.acao else c.bordaCampo))
            }
        }
        Botao(
            if (ultima) "Começar" else "Próximo",
            onClick = {
                if (ultima) onContinuar() else escopo.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Composable
private fun ExemploDeRotina() {
    val c = Cores.atual
    Column(Modifier.padding(horizontal = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Triple(R.drawable.il_pill, "Losartana 50mg", "08:00"),
            Triple(R.drawable.il_glass_water, "Beber água", "10:00"),
            Triple(R.drawable.il_stethoscope, "Consulta médica", "14:30")
        ).forEach { (icone, nome, hora) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.superficie).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(c.ceu), contentAlignment = Alignment.Center) {
                    Icone(icone, tamanho = 28.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Texto(nome, tamanho = 20.sp, cor = c.titulo, negrito = true)
                    Texto(hora, cor = c.textoSuave)
                }
            }
        }
    }
}
