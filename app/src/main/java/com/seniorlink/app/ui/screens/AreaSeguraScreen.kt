package com.seniorlink.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.AreaSegura
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.descreverRaio
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.launch

private val raios = listOf(500, 1000, 2000, 5000)

@Composable
fun AreaSeguraScreen(idoso: PerfilIdosoVinculado, onVoltar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    val posicao by remember(idoso.id) { repositorio.observarPosicao(idoso.id) }.collectAsState(initial = null)
    fun salvar(area: AreaSegura?) {
        escopo.launch {
            runCatching { repositorio.salvarArea(idoso.id, area) }
                .onSuccess {
                    Toast.makeText(context, if (area == null) "Aviso desligado." else "Aviso ligado.", Toast.LENGTH_LONG).show()
                    onVoltar()
                }
                .onFailure { Toast.makeText(context, "Não foi possível salvar.", Toast.LENGTH_LONG).show() }
        }
    }
    AreaSeguraConteudo(
        idoso.nome.substringBefore(" "), idoso.area, posicao,
        enderecoDe(idoso.area?.latitude, idoso.area?.longitude), enderecoDe(posicao?.latitude, posicao?.longitude), onVoltar, ::salvar
    )
}

@Composable
internal fun AreaSeguraConteudo(
    nome: String,
    atual: AreaSegura?,
    posicao: Posicao?,
    enderecoAtual: String?,
    enderecoPosicao: String?,
    onVoltar: () -> Unit,
    onSalvar: (AreaSegura?) -> Unit
) {
    var raio by remember(atual) { mutableIntStateOf(atual?.raioMetros ?: 2000) }
    var mudarCentro by remember(atual) { mutableStateOf(atual == null) }
    Tela("Área combinada", "Você recebe um aviso quando $nome se afastar deste ponto.", onVoltar = onVoltar) {
        Secao("Centro da área")
        when {
            !mudarCentro && atual != null -> {
                Linha(enderecoAtual ?: "Ponto já marcado", "Centro atual", R.drawable.il_map_pin)
                if (posicao != null) Botao("Usar onde $nome está agora", { mudarCentro = true }, tipo = TipoBotao.Secundario, tamanho = 18.sp)
            }
            posicao != null -> {
                Linha(enderecoPosicao ?: "Onde $nome está agora", "Marque quando $nome estiver em casa", R.drawable.il_map_pin)
            }
            else -> Aviso("Ainda não há localização de $nome para marcar o centro.", R.drawable.il_triangle_alert, atencao = true)
        }
        Spacer(Modifier.height(18.dp))
        Texto("Distância máxima", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(raios.map(::descreverRaio), descreverRaio(raio), { r -> raio = raios.first { descreverRaio(it) == r } })
        Aviso("Combine isso com $nome. O aviso depende do GPS e da internet do celular e pode levar alguns minutos.")
        Botao("Salvar", {
            if (!mudarCentro && atual != null) onSalvar(atual.copy(raioMetros = raio))
            else posicao?.let { onSalvar(AreaSegura(it.latitude, it.longitude, raio)) }
        }, altura = 64.dp, habilitado = posicao != null || (!mudarCentro && atual != null))
        if (atual != null) {
            Spacer(Modifier.height(12.dp))
            Botao("Desligar o aviso", { onSalvar(null) }, tipo = TipoBotao.Remover)
        }
    }
}
