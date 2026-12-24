package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores

internal val sinaisDeGolpe = listOf(
    "Pedem dinheiro, Pix ou um cartão?",
    "Pedem senha ou um código que chegou no celular?",
    "Dizem que é urgente ou fazem ameaça?",
    "Mandaram um link para você tocar?",
    "Dizem ser da família ou do banco, mas o número é outro?"
)

/** Perguntas curtas para a pessoa decidir com calma, antes de responder ou pagar. */
@Composable
fun GolpesScreen(onVoltar: () -> Unit) {
    val context = LocalContext.current
    val repositorio = remember { SeniorLinkRepository() }
    val contatos by remember { repositorio.observarContatos(Sessao.idosoId(context)) }.collectAsState(initial = emptyList())
    GolpesConteudo(contatos.firstOrNull(), onVoltar, { ligarPara(context, it) })
}

@Composable
internal fun GolpesConteudo(contato: Contato?, onVoltar: () -> Unit, onLigar: (String) -> Unit, respostasIniciais: List<Boolean> = emptyList()) {
    var respostas by remember { mutableStateOf(respostasIniciais) }
    val terminou = respostas.size == sinaisDeGolpe.size
    BackHandler(enabled = respostas.isNotEmpty()) { respostas = respostas.dropLast(1) }

    Tela("Pode ser golpe?", onVoltar = onVoltar) {
        if (!terminou) {
            BarraProgresso((respostas.size + 1f) / sinaisDeGolpe.size, 10.dp)
            Spacer(Modifier.height(16.dp))
            Texto("Pergunta ${respostas.size + 1} de ${sinaisDeGolpe.size}", cor = Cores.atual.acao, negrito = true)
            Cartao(Modifier.padding(vertical = 12.dp), fundo = Cores.atual.menta, borda = null, respiro = 24.dp) {
                Texto(sinaisDeGolpe[respostas.size], tamanho = 27.sp, cor = Cores.atual.titulo, negrito = true)
            }
            Spacer(Modifier.height(8.dp))
            Botao("Sim", { respostas = respostas + true }, tipo = TipoBotao.Secundario, altura = 80.dp, tamanho = 24.sp)
            Spacer(Modifier.height(12.dp))
            Botao("Não", { respostas = respostas + false }, tipo = TipoBotao.Secundario, altura = 80.dp, tamanho = 24.sp)
            return@Tela
        }
        if (respostas.any { it }) {
            Aviso("Isso parece golpe.", R.drawable.il_shield_alert, atencao = true)
            Texto("Não responda, não pague e não toque em nenhum link. Se já passou dinheiro ou senha, ligue agora para o seu banco.", tamanho = 22.sp)
        } else {
            Aviso("Não apareceu nenhum sinal comum de golpe.")
            Texto("Mesmo assim, na dúvida, confirme com alguém de confiança antes de responder.", tamanho = 22.sp)
        }
        Spacer(Modifier.height(20.dp))
        if (contato != null) {
            Botao("Ligar para ${contato.nome.substringBefore(" ")}", { onLigar(contato.telefone) }, icone = R.drawable.il_phone, altura = 72.dp)
            Spacer(Modifier.height(12.dp))
        }
        Botao("Conferir outra mensagem", { respostas = emptyList() }, tipo = TipoBotao.Secundario, altura = 64.dp)
    }
}
