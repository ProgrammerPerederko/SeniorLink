package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import com.seniorlink.app.R
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.semSinalRecente
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.descreverTempoDecorrido

@Composable
internal fun Mapa(latitude: Double, longitude: Double, marcador: String, interativo: Boolean, modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(Cores.atual.menta), contentAlignment = Alignment.Center) { Icone(R.drawable.il_map_pin, tamanho = 44.dp, cor = Cores.atual.acao) }
        return
    }
    val ponto = LatLng(latitude, longitude)
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(ponto, 16f) }
    LaunchedEffect(latitude, longitude) { camera.animate(CameraUpdateFactory.newLatLng(ponto)) }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = interativo, scrollGesturesEnabled = interativo, zoomGesturesEnabled = interativo,
            rotationGesturesEnabled = false, tiltGesturesEnabled = false, mapToolbarEnabled = false
        )
    ) { Marker(state = rememberUpdatedMarkerState(ponto), title = marcador) }
}

@Composable
internal fun MapaVazio(texto: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Cores.atual.menta).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icone(R.drawable.il_map_pin, tamanho = 48.dp, cor = Cores.atual.textoSuave)
        Spacer(Modifier.height(10.dp))
        Texto(texto, alinhar = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Mapa do próprio idoso, com a escolha de mostrar ou não a posição para a família. */
@Composable
fun MinhaLocalizacaoScreen(onVoltar: () -> Unit, rodape: @Composable () -> Unit) {
    val context = LocalContext.current
    val idosoId = remember { Sessao.idosoId(context) }
    val repositorio = remember { SeniorLinkRepository() }
    val localizacao = remember(idosoId) { LocationRepository(context, idosoId) }
    var permitido by remember { mutableStateOf(temPermissaoDeLocalizacao(context)) }
    var posicao by remember { mutableStateOf<Posicao?>(null) }
    var compartilha by remember { mutableStateOf(Sessao.compartilhaLocalizacao(context)) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permitido = temPermissaoDeLocalizacao(context) }

    DisposableEffect(permitido) {
        if (permitido) {
            localizacao.iniciarAtualizacao { posicao = Posicao(it.latitude, it.longitude, it.accuracy.toDouble(), it.time) }
        }
        onDispose { localizacao.pararAtualizacao() }
    }
    val endereco = enderecoDe(posicao?.latitude, posicao?.longitude)

    Tela("Onde estou", onVoltar = onVoltar, rodape = rodape) {
        val atual = posicao
        if (atual != null) {
            Mapa(atual.latitude, atual.longitude, "Você está aqui", true, Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(20.dp)))
        } else {
            MapaVazio(if (permitido) "Procurando o sinal do GPS…" else "A localização está desligada.", Modifier.height(320.dp))
        }
        Spacer(Modifier.height(16.dp))
        if (!permitido) {
            Botao("Ligar localização", { pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, icone = R.drawable.il_map_pin, altura = 68.dp)
            Spacer(Modifier.height(16.dp))
        } else if (atual != null) {
            Linha(endereco ?: "Você está neste ponto do mapa", "Atualizado ${descreverTempoDecorrido(atual.timestamp)}", R.drawable.il_map_pin)
        }
        LinhaChave(
            "Mostrar para quem me acompanha",
            if (compartilha) "Eles podem ver onde você está" else "Só no pedido de ajuda",
            R.drawable.il_users, compartilha
        ) {
            compartilha = it
            Sessao.definirCompartilhamento(context, it)
            if (!it) repositorio.apagarPosicao(idosoId)
            com.seniorlink.app.services.CompanhiaService.iniciar(context)
        }
    }
}

/** Posição do idoso para o responsável ou cuidador. */
@Composable
internal fun MapaDoIdosoConteudo(
    nome: String,
    posicao: Posicao?,
    endereco: String?,
    agora: Long,
    onLigar: () -> Unit,
    onComoChegar: () -> Unit,
    rodape: @Composable () -> Unit,
    extra: @Composable () -> Unit = {}
) {
    val primeiroNome = nome.substringBefore(" ")
    Tela("Onde $primeiroNome está", rodape = rodape) {
        if (posicao == null) {
            MapaVazio("Ainda não há localização de $primeiroNome.", Modifier.height(300.dp))
            Spacer(Modifier.height(16.dp))
            Aviso("O celular do idoso precisa estar com o SeniorLink aberto, a localização ligada e o compartilhamento ativo.")
            Botao("Ligar para $primeiroNome", onLigar, icone = R.drawable.il_phone)
            return@Tela
        }
        val semSinal = semSinalRecente(posicao.timestamp, agora)
        Mapa(posicao.latitude, posicao.longitude, primeiroNome, true, Modifier.fillMaxWidth().height(if (semSinal) 280.dp else 380.dp).clip(RoundedCornerShape(20.dp)))
        Spacer(Modifier.height(16.dp))
        if (semSinal) {
            Aviso(
                "Última posição ${descreverTempoDecorrido(posicao.timestamp, agora)}. O aplicativo pode estar fechado, ou o celular sem internet.",
                R.drawable.il_triangle_alert, atencao = true
            )
        }
        Linha(
            endereco ?: "Ponto marcado no mapa",
            "Atualizado ${descreverTempoDecorrido(posicao.timestamp, agora)}" + (posicao.precisao?.let { ". Precisão de ${it.toInt()} metros." } ?: ""),
            R.drawable.il_map_pin
        )
        Spacer(Modifier.height(2.dp))
        Botao("Como chegar", onComoChegar, icone = R.drawable.il_navigation)
        Spacer(Modifier.height(12.dp))
        Botao("Ligar para $primeiroNome", onLigar, tipo = TipoBotao.Secundario, icone = R.drawable.il_phone)
        Spacer(Modifier.height(16.dp))
        extra()
    }
}

@Composable
fun MapaDoIdosoScreen(idosoId: String, nome: String, telefone: String, rodape: @Composable () -> Unit, extra: @Composable () -> Unit = {}) {
    val context = LocalContext.current
    val repositorio = remember { SeniorLinkRepository() }
    val posicao by remember(idosoId) { repositorio.observarPosicao(idosoId) }.collectAsState(initial = null)
    MapaDoIdosoConteudo(
        nome, posicao, enderecoDe(posicao?.latitude, posicao?.longitude), relogio(),
        onLigar = { ligarPara(context, telefone) },
        onComoChegar = { posicao?.let { abrirRota(context, it.latitude, it.longitude) } },
        rodape = rodape, extra = extra
    )
}

/** Hora atual que se renova a cada 30 segundos, para textos como "há 3 min". */
@Composable
internal fun relogio(): Long {
    val agora by produceState(System.currentTimeMillis()) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    return agora
}

internal fun abrirRota(context: Context, lat: Double, lng: Double) {
    val rota = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"))
    try {
        context.startActivity(rota)
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "Nenhum aplicativo de mapas encontrado.", android.widget.Toast.LENGTH_LONG).show()
    }
}
