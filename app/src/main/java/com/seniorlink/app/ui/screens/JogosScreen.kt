package com.seniorlink.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.R
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import kotlinx.coroutines.launch

private val AzulPrincipal = Color(0xFF06466B)
private val AzulEscuro = Color(0xFF123B63)
private val AzulClaro = Color(0xFFEAF4FC)
private val Verde = Color(0xFF159C8C)
private val VerdeClaro = Color(0xFFE6F7F4)
private val Ouro = Color(0xFFF59E0B)
private val OuroClaro = Color(0xFFFFF8E7)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFD7E3E8)


// ============================================================
// MODELO DO RANKING
// ============================================================

private data class JogadorRanking(
    val nome: String,
    val avatar: String,
    val pontos: Int,
    val isUsuarioAtual: Boolean = false
)

// ============================================================
// TELA PRINCIPAL DE JOGOS + PLACAR (CONECTADA AO FIRESTORE)
// ============================================================

@Composable
fun JogosScreen(
    onVoltar: () -> Unit
) {
    val contextoJogos = androidx.compose.ui.platform.LocalContext.current
    var telaSelecionada by remember { mutableStateOf<String?>(null) }

    val repositorio = remember { SeniorLinkRepository() }
    val coroutineScope = rememberCoroutineScope()
    val rankingNuvem by repositorio.observarRanking().collectAsState(initial = emptyList())
    val uidAtual = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "idoso_demo" }

    val listaRanking = remember(rankingNuvem, uidAtual) {
        val base = listOf(
            JogadorRanking("Dona Helena", "👵", 480),
            JogadorRanking("Sr. Antônio", "👴", 410),
            JogadorRanking("Dona Carmem", "🌸", 290),
            JogadorRanking("Sr. José", "🎩", 240)
        )
        val reais = rankingNuvem.map {
            JogadorRanking(
                nome = if (it.uid == uidAtual) "Você (${it.nome})" else it.nome,
                avatar = it.avatar,
                pontos = it.pontos,
                isUsuarioAtual = it.uid == uidAtual
            )
        }
        val temUsuario = reais.any { it.isUsuarioAtual }
        val listaCompleta = if (temUsuario) {
            reais + base
        } else {
            reais + base + JogadorRanking("Você (Maria)", "🌟", 0, isUsuarioAtual = true)
        }
        listaCompleta.sortedByDescending { it.pontos }
    }

    val pontosUsuario = listaRanking.firstOrNull { it.isUsuarioAtual }?.pontos ?: 0
    val posicaoUsuario = listaRanking.indexOfFirst { it.isUsuarioAtual } + 1

    val registrarPontos: (Int) -> Unit = { pts ->
        coroutineScope.launch {
            repositorio.adicionarPontos(pts, Sessao.nomeIdoso(contextoJogos))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fundo)
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
    ) {
        // CABEÇALHO
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_voltar),
                contentDescription = "Voltar",
                modifier = Modifier
                    .size(52.dp)
                    .clickable {
                        if (telaSelecionada != null) {
                            telaSelecionada = null
                        } else {
                            onVoltar()
                        }
                    },
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = when (telaSelecionada) {
                    "ranking" -> "Placar dos Amigos"
                    "memoria" -> "Exercitar a Memória"
                    "palavras" -> "Cruzadinha de Palavras"
                    "matematica" -> "Continhas do Dia"
                    "ditados" -> "Ditados Populares"
                    "intruso" -> "Achar o Intruso"
                    else -> "Exercícios para a Mente"
                },
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = AzulEscuro
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        when (telaSelecionada) {
            null -> MenuJogosHumano(
                pontosUsuario = pontosUsuario,
                posicaoUsuario = posicaoUsuario,
                onAbrirRanking = { telaSelecionada = "ranking" },
                onSelecionarJogo = { telaSelecionada = it }
            )
            "ranking" -> RankingView(
                jogadores = listaRanking,
                onVoltarJogos = { telaSelecionada = null }
            )
            "memoria" -> JogoDaMemoriaView(
                onGanharPontos = registrarPontos
            )
            "palavras" -> JogoDePalavrasView(
                onGanharPontos = registrarPontos
            )
            "matematica" -> JogoDeMatematicaView(
                onGanharPontos = registrarPontos
            )
            "ditados" -> JogoDitadosView(
                onGanharPontos = registrarPontos
            )
            "intruso" -> JogoIntrusoView(
                onGanharPontos = registrarPontos
            )
        }
    }
}

// ============================================================
// MENU PRINCIPAL DE JOGOS + BANNER DE CONQUISTAS (HUMANIZADO)
// ============================================================

@Composable
private fun MenuJogosHumano(
    pontosUsuario: Int,
    posicaoUsuario: Int,
    onAbrirRanking: () -> Unit,
    onSelecionarJogo: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAbrirRanking() },
        shape = RoundedCornerShape(22.dp),
        color = OuroClaro,
        border = BorderStroke(1.5.dp, Ouro)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(Branco, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "⭐", fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Suas Conquistas",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$pontosUsuario estrelas • ${posicaoUsuario}º lugar no placar",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AzulEscuro
                )
            }

            Text(
                text = "Ver",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB45309)
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = "O que você gostaria de fazer agora?",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = AzulEscuro
    )

    Spacer(modifier = Modifier.height(14.dp))

    CardOpcaoJogoHumano(
        emoji = "🧠",
        titulo = "Exercitar a Memória",
        subtitulo = "Encontre os pares de figuras escondidas",
        onClick = { onSelecionarJogo("memoria") }
    )

    Spacer(modifier = Modifier.height(12.dp))

    CardOpcaoJogoHumano(
        emoji = "💬",
        titulo = "Ditados Populares",
        subtitulo = "Complete as frases que todo mundo conhece",
        onClick = { onSelecionarJogo("ditados") }
    )

    Spacer(modifier = Modifier.height(12.dp))

    CardOpcaoJogoHumano(
        emoji = "🔍",
        titulo = "Achar o Intruso",
        subtitulo = "Descubra qual figura não combina com as outras",
        onClick = { onSelecionarJogo("intruso") }
    )

    Spacer(modifier = Modifier.height(12.dp))

    CardOpcaoJogoHumano(
        emoji = "🔤",
        titulo = "Cruzadinha de Palavras",
        subtitulo = "Leia a dica e monte a palavra correta",
        onClick = { onSelecionarJogo("palavras") }
    )

    Spacer(modifier = Modifier.height(12.dp))

    CardOpcaoJogoHumano(
        emoji = "🔢",
        titulo = "Continhas do Dia",
        subtitulo = "Resolva somas leves para manter a mente ativa",
        onClick = { onSelecionarJogo("matematica") }
    )
}

@Composable
private fun CardOpcaoJogoHumano(
    emoji: String,
    titulo: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = Branco,
        border = BorderStroke(1.dp, Borda),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 26.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulEscuro
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitulo,
                    fontSize = 13.sp,
                    color = TextoSecundario
                )
            }

            Text(
                text = "➔",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AzulPrincipal
            )
        }
    }
}

// ============================================================
// TELA DE PLACAR / RANKING ENTRE OS AMIGOS
// ============================================================

@Composable
private fun RankingView(
    jogadores: List<JogadorRanking>,
    onVoltarJogos: () -> Unit
) {
    Text(
        text = "Jogue mais partidas para subir no placar e acumular estrelas!",
        fontSize = 16.sp,
        color = TextoSecundario,
        lineHeight = 22.sp
    )

    Spacer(modifier = Modifier.height(20.dp))

    jogadores.forEachIndexed { index, jogador ->
        val posicao = index + 1
        val medalha = when (posicao) {
            1 -> "🥇"
            2 -> "🥈"
            3 -> "🥉"
            else -> "${posicao}º"
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = if (jogador.isUsuarioAtual) VerdeClaro else Branco,
            border = BorderStroke(
                width = if (jogador.isUsuarioAtual) 2.dp else 1.dp,
                color = if (jogador.isUsuarioAtual) Verde else Borda
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.width(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = medalha,
                        fontSize = if (posicao <= 3) 28.sp else 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AzulEscuro
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(AzulClaro, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = jogador.avatar, fontSize = 26.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = jogador.nome,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulEscuro
                    )
                    if (jogador.isUsuarioAtual) {
                        Text(
                            text = "Sua pontuação atual",
                            fontSize = 13.sp,
                            color = Verde,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (posicao == 1) OuroClaro else AzulClaro
                ) {
                    Text(
                        text = "${jogador.pontos} ⭐",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (posicao == 1) Color(0xFFB45309) else AzulPrincipal
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = onVoltarJogos,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
    ) {
        Text("Voltar para os Jogos", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
