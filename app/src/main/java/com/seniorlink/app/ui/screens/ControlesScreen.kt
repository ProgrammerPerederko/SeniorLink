package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.seniorlink.app.R
import com.seniorlink.app.data.Controles
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.ui.components.*
import kotlinx.coroutines.launch

/** Controles em vigor neste aparelho; sem resposta do banco, nada é bloqueado. */
@Composable
internal fun controlesDoAparelho(): Controles {
    val context = LocalContext.current
    val idoso by remember { SeniorLinkRepository().observarIdoso(Sessao.idosoId(context)) }.collectAsState(initial = null)
    return idoso?.controles ?: Controles()
}

@Composable
fun ControlesScreen(idoso: PerfilIdosoVinculado, onVoltar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    ControlesConteudo(idoso.nome.substringBefore(" "), idoso.controles, onVoltar) { novo ->
        escopo.launch {
            runCatching { repositorio.salvarControles(idoso.id, novo) }
                .onFailure { Toast.makeText(context, "Não foi possível salvar.", Toast.LENGTH_LONG).show() }
        }
    }
}

@Composable
internal fun ControlesConteudo(nome: String, atual: Controles, onVoltar: () -> Unit, onMudar: (Controles) -> Unit) {
    Tela("O que $nome pode usar", "Vale para o aplicativo no celular do idoso.", onVoltar = onVoltar) {
        LinhaChave("Criar e mudar lembretes", if (atual.editarLembretes) "Pode alterar" else "Só pode marcar como feito", R.drawable.il_calendar_clock, atual.editarLembretes) { onMudar(atual.copy(editarLembretes = it)) }
        LinhaChave("Mudar contatos", if (atual.editarContatos) "Pode alterar" else "Só pode ligar", R.drawable.il_phone, atual.editarContatos) { onMudar(atual.copy(editarContatos = it)) }
        LinhaChave("Jogos", if (atual.jogos) "Aparecem no início" else "Escondidos", R.drawable.il_gamepad_2, atual.jogos) { onMudar(atual.copy(jogos = it)) }
        Spacer(Modifier.height(8.dp))
        Aviso("O pedido de ajuda e as ligações continuam sempre liberados. Combine as mudanças com $nome antes.")
        Aviso("Limitar os contatos evita que alguém convença $nome a salvar o número de um golpista.", R.drawable.il_shield_alert)
    }
}
