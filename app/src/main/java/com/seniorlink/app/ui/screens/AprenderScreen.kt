package com.seniorlink.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.Voz

internal data class Passo(val titulo: String, val texto: String, @DrawableRes val icone: Int)
internal data class Licao(val titulo: String, @DrawableRes val icone: Int, val passos: List<Passo>)

internal val licoes = listOf(
    Licao("Aumentar as letras", R.drawable.il_type, listOf(
        Passo("Abra os Ajustes", "Na tela inicial do SeniorLink, toque na engrenagem, no canto de cima.", R.drawable.il_settings),
        Passo("Escolha o tamanho", "Toque em Normal, Grande ou Extra. A letra muda na hora.", R.drawable.il_type),
        Passo("Pronto", "O SeniorLink guarda a sua escolha. Você pode mudar quando quiser.", R.drawable.il_check)
    )),
    Licao("Fazer uma ligação", R.drawable.il_phone, listOf(
        Passo("Abra os contatos", "Na tela inicial do SeniorLink, toque em Ligar.", R.drawable.il_phone),
        Passo("Escolha a pessoa", "Toque no botão verde ao lado do nome de quem você quer chamar.", R.drawable.il_user),
        Passo("Confirme a ligação", "O número aparece pronto. Toque no botão de telefone para chamar.", R.drawable.il_check)
    )),
    Licao("Usar o Wi-Fi", R.drawable.il_wifi, listOf(
        Passo("Abra as configurações do celular", "Procure o desenho de engrenagem na lista de aplicativos e toque nele.", R.drawable.il_settings),
        Passo("Entre em Wi-Fi", "Toque em Rede e internet, ou em Conexões, e depois em Wi-Fi.", R.drawable.il_wifi),
        Passo("Escolha a sua rede", "Toque no nome da rede da sua casa. Se pedir, digite a senha.", R.drawable.il_key_round),
        Passo("Confira o sinal", "Quando aparecer Conectado, a internet já está funcionando.", R.drawable.il_check)
    )),
    Licao("Enviar uma mensagem", R.drawable.il_message_circle, listOf(
        Passo("Abra o aplicativo de mensagens", "Pode ser o WhatsApp ou o aplicativo Mensagens do celular.", R.drawable.il_message_circle),
        Passo("Escolha a pessoa", "Toque no nome de quem vai receber a mensagem.", R.drawable.il_user),
        Passo("Escreva", "Toque na linha de baixo e use o teclado para escrever.", R.drawable.il_pencil),
        Passo("Envie", "Toque na setinha ao lado do texto. Pronto, a mensagem foi enviada.", R.drawable.il_navigation)
    ))
)

@Composable
fun AprenderScreen(onVoltar: () -> Unit, rodape: @Composable () -> Unit) {
    var aberta by remember { mutableStateOf<Licao?>(null) }
    val licao = aberta
    if (licao == null) {
        Tela("Aprender", "Escolha uma lição e siga passo a passo.", onVoltar = onVoltar, rodape = rodape) {
            licoes.forEach { Linha(it.titulo, "${it.passos.size} passos", it.icone, onClick = { aberta = it }) }
        }
    } else {
        val context = LocalContext.current
        val voz = remember { Voz(context) }
        DisposableEffect(Unit) { onDispose { voz.encerrar() } }
        BackHandler { aberta = null }
        LicaoConteudo(licao, 0, onSair = { aberta = null }, onOuvir = { voz.falar(it) }, onPararVoz = { voz.parar() })
    }
}

@Composable
internal fun LicaoConteudo(licao: Licao, passoInicial: Int, onSair: () -> Unit, onOuvir: (String) -> Unit, onPararVoz: () -> Unit) {
    val c = Cores.atual
    var indice by remember(licao) { mutableIntStateOf(passoInicial) }
    val passo = licao.passos[indice]
    val ultimo = indice == licao.passos.lastIndex
    fun ir(novo: Int) {
        onPararVoz()
        indice = novo
    }
    Tela(voltar = "Sair da lição", onVoltar = onSair) {
        BarraProgresso((indice + 1f) / licao.passos.size, 10.dp)
        Spacer(Modifier.height(16.dp))
        Texto("${licao.titulo}: passo ${indice + 1} de ${licao.passos.size}", cor = c.acao, negrito = true)
        Titulo(passo.titulo)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(24.dp)).background(c.menta), contentAlignment = Alignment.Center) {
            Icone(passo.icone, tamanho = 110.dp, cor = c.titulo)
        }
        Spacer(Modifier.height(18.dp))
        Texto(passo.texto, tamanho = 22.sp)
        Spacer(Modifier.height(20.dp))
        Botao("Ouvir a explicação", { onOuvir("${passo.titulo}. ${passo.texto}") }, tipo = TipoBotao.Secundario, icone = R.drawable.il_volume_2, altura = 64.dp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (indice > 0) Botao("Voltar", { ir(indice - 1) }, Modifier.weight(0.6f), TipoBotao.SoTexto, altura = 68.dp)
            Botao(if (ultimo) "Terminar" else "Próximo passo", { if (ultimo) onSair() else ir(indice + 1) }, Modifier.weight(1f), altura = 68.dp)
        }
    }
}
