package com.seniorlink.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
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

/** [atalho] é a tela de configurações do Android que resolve o passo, quando existe uma. */
internal data class Passo(val titulo: String, val texto: String, @DrawableRes val icone: Int, val atalho: String? = null)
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
        Passo("Abra o Wi-Fi", "Toque no botão abaixo. As redes que estão perto vão aparecer.", R.drawable.il_wifi, Settings.ACTION_WIFI_SETTINGS),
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

internal val problemas = listOf(
    Licao("O celular está sem som", R.drawable.il_volume_2, listOf(
        Passo("Use os botões do lado", "Aperte algumas vezes o botão de cima, na lateral do celular.", R.drawable.il_volume_2),
        Passo("Confira os volumes", "Toque no botão abaixo e arraste as barras para a direita. A de alarme é a dos lembretes.", R.drawable.il_settings, Settings.ACTION_SOUND_SETTINGS),
        Passo("Veja o modo silencioso", "Se aparecer Não perturbe ligado, desligue. Peça para alguém ligar para você e testar.", R.drawable.il_bell)
    )),
    Licao("Estou sem internet", R.drawable.il_wifi, listOf(
        Passo("Veja o modo avião", "Se o modo avião estiver ligado, nada funciona. Toque no botão abaixo e deixe desligado.", R.drawable.il_navigation, Settings.ACTION_AIRPLANE_MODE_SETTINGS),
        Passo("Confira o Wi-Fi", "Veja se está escrito Conectado no nome da sua rede.", R.drawable.il_wifi, Settings.ACTION_WIFI_SETTINGS),
        Passo("Reinicie o aparelho da internet", "Tire da tomada, espere um minuto e ligue de novo. Aguarde as luzes acenderem.", R.drawable.il_repeat)
    )),
    Licao("A bateria acaba rápido", R.drawable.il_battery_charging, listOf(
        Passo("Diminua o brilho", "Toque no botão abaixo e arraste o brilho um pouco para a esquerda.", R.drawable.il_contrast, Settings.ACTION_DISPLAY_SETTINGS),
        Passo("Carregue todo dia", "Deixe carregando à noite, perto da cama. Use o carregador que veio com o celular.", R.drawable.il_battery_charging),
        Passo("Não feche o SeniorLink", "Ele precisa ficar ativo para avisar os remédios.", R.drawable.il_shield_check)
    )),
    Licao("O lembrete não tocou", R.drawable.il_bell, listOf(
        Passo("Veja se há permissão", "Toque no botão abaixo, procure o SeniorLink e deixe as notificações ligadas.", R.drawable.il_bell, Settings.ACTION_SETTINGS),
        Passo("Aumente o som do alarme", "Toque no botão abaixo e aumente a barra de alarme.", R.drawable.il_volume_2, Settings.ACTION_SOUND_SETTINGS),
        Passo("Confira o horário", "Em Lembretes, veja se o horário e os dias da semana estão certos.", R.drawable.il_calendar_clock)
    ))
)

internal val golpes = listOf(
    Licao("Falso parente pedindo dinheiro", R.drawable.il_users, listOf(
        Passo("Como acontece", "Chega uma mensagem de um número novo: \"Mãe, troquei de celular\". Depois a pessoa pede dinheiro.", R.drawable.il_message_circle),
        Passo("O que fazer", "Não responda e não pague. Ligue para o número antigo do seu parente e pergunte.", R.drawable.il_phone),
        Passo("Combine uma palavra", "Escolha com a família uma palavra secreta. Quem não souber não é da família.", R.drawable.il_key_round)
    )),
    Licao("Falso banco ou falsa central", R.drawable.il_phone, listOf(
        Passo("Como acontece", "Alguém liga dizendo que é do banco e que há uma compra estranha na sua conta.", R.drawable.il_phone),
        Passo("O que o banco nunca pede", "O banco não pede senha, código nem transferência por telefone. E não busca cartão em casa.", R.drawable.il_shield_alert),
        Passo("O que fazer", "Desligue. Ligue você para o número que está atrás do cartão, de outro telefone se puder.", R.drawable.il_check)
    )),
    Licao("Links e códigos", R.drawable.il_link, listOf(
        Passo("Não toque em links", "Prêmio, multa ou encomenda parada por mensagem costuma ser golpe. Não toque.", R.drawable.il_link),
        Passo("Não passe códigos", "O código que chega por mensagem é como uma chave. Não conte para ninguém.", R.drawable.il_lock),
        Passo("Na dúvida, espere", "Golpista tem pressa. Pare, respire e fale com alguém de confiança.", R.drawable.il_clock)
    ))
)

@Composable
fun AprenderScreen(onVoltar: () -> Unit, onGolpe: () -> Unit, rodape: @Composable () -> Unit) {
    val context = LocalContext.current
    var aberta by remember { mutableStateOf<Licao?>(null) }
    val licao = aberta
    if (licao == null) {
        AprenderConteudo(onVoltar, { aberta = it }, onGolpe, rodape)
    } else {
        val voz = remember { Voz(context) }
        DisposableEffect(Unit) { onDispose { voz.encerrar() } }
        BackHandler { aberta = null }
        LicaoConteudo(licao, 0, onSair = { aberta = null }, onOuvir = { voz.falar(it) }, onPararVoz = { voz.parar() }, onAtalho = { abrirConfiguracao(context, it) })
    }
}

@Composable
internal fun AprenderConteudo(onVoltar: () -> Unit, onLicao: (Licao) -> Unit, onGolpe: () -> Unit, rodape: @Composable () -> Unit) {
    val c = Cores.atual
    Tela("Aprender", "Escolha e siga passo a passo.", onVoltar = onVoltar, rodape = rodape) {
        Linha(
            "Recebi algo estranho", "Descubra se pode ser golpe", R.drawable.il_shield_alert, onClick = onGolpe,
            fundo = c.ambarSuave, cor = c.ambar, fundoIcone = c.superficie
        )
        Spacer(Modifier.height(8.dp))
        listOf("Usar o celular" to licoes, "Resolver um problema" to problemas, "Evitar golpes" to golpes).forEach { (secao, lista) ->
            Secao(secao)
            lista.forEach { Linha(it.titulo, "${it.passos.size} passos", it.icone, onClick = { onLicao(it) }) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun abrirConfiguracao(context: Context, acao: String) {
    try {
        context.startActivity(Intent(acao))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Abra as configurações do celular para continuar.", Toast.LENGTH_LONG).show()
    }
}

@Composable
internal fun LicaoConteudo(
    licao: Licao,
    passoInicial: Int,
    onSair: () -> Unit,
    onOuvir: (String) -> Unit,
    onPararVoz: () -> Unit,
    onAtalho: (String) -> Unit = {}
) {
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
        Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)).background(c.menta), contentAlignment = Alignment.Center) {
            Icone(passo.icone, tamanho = 104.dp, cor = c.titulo)
        }
        Spacer(Modifier.height(18.dp))
        Texto(passo.texto, tamanho = 22.sp)
        Spacer(Modifier.height(20.dp))
        if (passo.atalho != null) {
            Botao("Abrir no celular", { onAtalho(passo.atalho) }, tipo = TipoBotao.Secundario, icone = R.drawable.il_settings, altura = 64.dp)
            Spacer(Modifier.height(12.dp))
        }
        Botao("Ouvir a explicação", { onOuvir("${passo.titulo}. ${passo.texto}") }, tipo = TipoBotao.Secundario, icone = R.drawable.il_volume_2, altura = 64.dp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (indice > 0) Botao("Voltar", { ir(indice - 1) }, Modifier.weight(0.6f), TipoBotao.SoTexto, altura = 68.dp)
            Botao(if (ultimo) "Terminar" else "Próximo passo", { if (ultimo) onSair() else ir(indice + 1) }, Modifier.weight(1f), altura = 68.dp)
        }
    }
}
