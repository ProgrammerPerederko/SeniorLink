package com.seniorlink.app.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.Contato
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.services.FichaBloqueio
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.screens.FichaResumida
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.ui.theme.SeniorLinkTheme

/** Ficha para quem socorre, aberta pela notificação com o celular bloqueado. Só leitura. */
class FichaBloqueioActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ficha = FichaBloqueio.ler(this)
        if (!Sessao.fichaNoBloqueio(this) || ficha == null) {
            finish()
            return
        }
        SeniorLinkPrefs.inicializar(applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)

        setContent {
            SeniorLinkTheme {
                val contatos by remember { SeniorLinkRepository().observarContatos(Sessao.idosoId(this)) }.collectAsState(emptyList())
                Box(Modifier.fillMaxSize().background(Cores.atual.fundo).systemBarsPadding()) {
                    FichaEmergenciaConteudo(ficha, contatos.take(2), { ligarPara(this@FichaBloqueioActivity, it) }, ::finish)
                }
            }
        }
    }
}

@Composable
internal fun FichaEmergenciaConteudo(ficha: PerfilIdosoVinculado, contatos: List<Contato>, onLigar: (String) -> Unit, onFechar: () -> Unit) {
    Tela("Ficha de emergência", voltar = "Fechar", onVoltar = onFechar) {
        Texto(ficha.nome, tamanho = 24.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(14.dp))
        FichaResumida(
            listOf(
                "Alergias" to ficha.alergias,
                "Condições" to ficha.condicoesMedicas,
                "Remédios de uso contínuo" to ficha.medicamentos,
                "Idade e sangue" to listOf(ficha.idade.ifBlank { "" }.let { if (it.isBlank()) "" else "$it anos" }, ficha.tipoSanguineo).filter { it.isNotBlank() }.joinToString(", ")
            )
        )
        Botao("Ligar para o SAMU 192", { onLigar("192") }, tipo = TipoBotao.Ajuda, icone = R.drawable.il_heart_pulse, altura = 68.dp)
        Spacer(Modifier.height(16.dp))
        contatos.forEach { Linha(it.nome, "${it.parentesco}\n${it.telefone}".trim(), avatar = it.nome, onClick = { onLigar(it.telefone) }, fim = { Texto("Ligar", tamanho = 17.sp, cor = Cores.atual.acao, negrito = true) }) }
    }
}
