package com.seniorlink.app.ui.screens

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.services.CompanhiaService
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores

/** Ajustes. [onPerfil], [onContatos] e [onLocalizacao] só existem no aparelho do idoso. */
@Composable
fun ConfiguracoesScreen(
    onVoltar: () -> Unit,
    onSair: () -> Unit,
    onPerfil: (() -> Unit)? = null,
    onContatos: (() -> Unit)? = null,
    onLocalizacao: (() -> Unit)? = null,
    onDocumentos: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var explicarQueda by remember { mutableStateOf(false) }
    var sobre by remember { mutableStateOf(false) }
    var confirmarSaida by remember { mutableStateOf(false) }

    Tela("Ajustes", onVoltar = onVoltar) {
        Secao("Tamanho da letra")
        Cartao(Modifier.padding(bottom = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("Normal", 1f, 20), Triple("Grande", 1.15f, 24), Triple("Extra", 1.3f, 28)).forEach { (nome, escala, tamanho) ->
                    OpcaoDeLetra(nome, tamanho, SeniorLinkPrefs.escalaFonte == escala, Modifier.weight(1f)) { SeniorLinkPrefs.escalaFonte = escala }
                }
            }
            Spacer(Modifier.height(14.dp))
            Texto("As letras vão ficar deste tamanho.", tamanho = 20.sp)
        }

        Secao("Ver e ouvir")
        LinhaChave("Alto contraste", "Fundo escuro, letra amarela", R.drawable.il_contrast, SeniorLinkPrefs.altoContraste) { SeniorLinkPrefs.altoContraste = it }
        if (onPerfil != null) {
            LinhaChave("Leitura em voz alta", "Fala os lembretes ao tocar", R.drawable.il_volume_2, SeniorLinkPrefs.leituraVozAtiva) { SeniorLinkPrefs.leituraVozAtiva = it }
        }
        if (onPerfil != null) {
            var ficha by remember { mutableStateOf(Sessao.fichaNoBloqueio(context)) }
            LinhaChave(
                "Ficha na tela bloqueada", if (ficha) "Quem pegar o celular pode ver sua ficha de saúde" else "Ajuda quem socorrer você",
                R.drawable.il_heart_pulse, ficha
            ) {
                ficha = it
                Sessao.definirFichaNoBloqueio(context, it)
                CompanhiaService.iniciar(context)
            }
        }
        if (onPerfil != null) {
            var queda by remember { mutableStateOf(Sessao.detectaQueda(context)) }
            LinhaChave("Perceber quedas", if (queda) "Pergunta se você está bem antes de avisar" else "Avisa a família se você cair", R.drawable.il_shield_alert, queda) { ligar ->
                val temSensor = context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
                if (ligar && !temSensor) {
                    Toast.makeText(context, "Este celular não tem o sensor necessário.", Toast.LENGTH_LONG).show()
                } else {
                    queda = ligar
                    Sessao.definirDeteccaoDeQueda(context, ligar)
                    CompanhiaService.iniciar(context)
                    explicarQueda = ligar
                }
            }
        }
        // As notificações são controladas pelo Android; uma chave aqui daria uma falsa impressão.
        Linha("Notificações", "Abrir as opções do celular", R.drawable.il_bell, onClick = {
            val intent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
            }
            context.startActivity(intent)
        })

        Spacer(Modifier.height(8.dp))
        Secao(if (onPerfil != null) "Minha conta" else "Conta")
        onPerfil?.let { Linha("Meu perfil", icone = R.drawable.il_user, onClick = it) }
        onContatos?.let { Linha("Contatos de confiança", icone = R.drawable.il_phone, onClick = it) }
        onDocumentos?.let { Linha("Documentos e exames", icone = R.drawable.il_file_text, onClick = it) }
        onLocalizacao?.let { Linha("Minha localização", icone = R.drawable.il_map_pin, onClick = it) }
        Linha("Sobre o SeniorLink", icone = R.drawable.il_info, onClick = { sobre = true })
        Spacer(Modifier.height(6.dp))
        Botao("Sair da conta", { confirmarSaida = true }, tipo = TipoBotao.Remover, icone = R.drawable.il_log_out)
    }

    if (explicarQueda) {
        Painel("Perceber quedas", { explicarQueda = false }) {
            Texto(
                "Leve o celular no bolso ou na cintura. Depois de um impacto forte, ele toca e pergunta se você está bem. Sem resposta em 45 segundos, avisa a família.",
                tamanho = 20.sp
            )
            Spacer(Modifier.height(14.dp))
            Aviso("É uma ajuda, não um equipamento médico: pode não perceber uma queda ou tocar sem motivo. Também gasta mais bateria.", R.drawable.il_triangle_alert, atencao = true)
            Botao("Entendi", { explicarQueda = false }, altura = 64.dp)
        }
    }
    if (sobre) {
        Painel("SeniorLink", { sobre = false }) {
            Texto("Cuidado, autonomia e conexão. O SeniorLink ajuda pessoas idosas, familiares e cuidadores a manter a rotina segura e a usar bem o celular.", tamanho = 20.sp)
            Spacer(Modifier.height(20.dp))
            Botao("Fechar", { sobre = false })
        }
    }
    if (confirmarSaida) {
        Painel("Sair da conta?", { confirmarSaida = false }) {
            Texto(
                if (onPerfil != null) "Os lembretes param de tocar neste celular. Para voltar, você vai precisar de um novo código."
                else "Você deixa de receber pedidos de ajuda neste celular até entrar de novo.",
                tamanho = 20.sp
            )
            Spacer(Modifier.height(20.dp))
            Botao("Sair", onSair, tipo = TipoBotao.Ajuda)
            Spacer(Modifier.height(12.dp))
            Botao("Cancelar", { confirmarSaida = false }, tipo = TipoBotao.Secundario)
        }
    }
}

@Composable
private fun OpcaoDeLetra(nome: String, tamanho: Int, ativa: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(16.dp)
    val cor = if (ativa) c.sobreSelecao else c.titulo
    Column(
        modifier.heightIn(min = 96.dp).clip(forma).background(if (ativa) c.selecao else c.fundo)
            .border(1.5.dp, if (ativa) c.selecao else c.bordaCampo, forma)
            .selectable(selected = ativa, role = Role.RadioButton, onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween
    ) {
        Texto("Aa", tamanho = tamanho.sp, cor = cor, negrito = true)
        Texto(nome, tamanho = 16.sp, cor = cor, negrito = true, maxLinhas = 1)
    }
}
