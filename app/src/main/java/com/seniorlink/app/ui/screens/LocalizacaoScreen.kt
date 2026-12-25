package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import com.seniorlink.app.BuildConfig
import com.seniorlink.app.R
import com.seniorlink.app.data.Posicao
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.semSinalRecente
import com.seniorlink.app.location.FiltroDePosicao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import com.seniorlink.app.util.descreverTempoDecorrido
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

/** Sem a chave do Google, o mapa ficaria cinza sem explicação. */
internal fun chaveDoMapaValida(chave: String?): Boolean =
    !chave.isNullOrBlank() && chave !in setOf("SEM_CHAVE", "DEFAULT_API_KEY", "SUA_CHAVE_AQUI")

@Composable
private fun temChaveDoMapa(): Boolean {
    val context = LocalContext.current
    return remember {
        @Suppress("DEPRECATION")
        val dados = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA).metaData
        chaveDoMapaValida(dados?.getString("com.google.android.geo.API_KEY"))
    }
}

@Composable
internal fun Mapa(
    latitude: Double,
    longitude: Double,
    marcador: String,
    interativo: Boolean,
    modifier: Modifier = Modifier,
    precisao: Double? = null
) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(Cores.atual.menta), contentAlignment = Alignment.Center) { Icone(R.drawable.il_map_pin, tamanho = 44.dp, cor = Cores.atual.acao) }
        return
    }
    if (!temChaveDoMapa()) {
        MapaVazio("O mapa não foi configurado neste aplicativo.", modifier)
        return
    }
    val ponto = LatLng(latitude, longitude)
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(ponto, ZOOM) }

    if (!interativo) {
        // O modo leve desenha só uma imagem: não trava a rolagem nem gasta como o mapa completo.
        LaunchedEffect(ponto) { camera.move(CameraUpdateFactory.newLatLngZoom(ponto, ZOOM)) }
        GoogleMap(
            modifier = modifier,
            cameraPositionState = camera,
            googleMapOptionsFactory = { GoogleMapOptions().liteMode(true) },
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false)
        ) { Marker(state = rememberUpdatedMarkerState(ponto), title = marcador) }
        return
    }

    var carregou by remember { mutableStateOf(false) }
    var demorou by remember { mutableStateOf(false) }
    var seguindo by remember { mutableStateOf(true) }
    val travarRolagem = LocalTravaRolagem.current

    LaunchedEffect(Unit) {
        delay(12_000)
        demorou = true
    }
    // Quando a pessoa arrasta o mapa, ele para de voltar sozinho para o ponto.
    LaunchedEffect(camera.isMoving) {
        if (camera.isMoving && camera.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE) seguindo = false
    }
    LaunchedEffect(ponto, seguindo, carregou) {
        if (carregou && seguindo) {
            val zoom = camera.position.zoom.coerceAtLeast(14f)
            camera.animate(CameraUpdateFactory.newLatLngZoom(ponto, zoom), 500)
        }
    }

    Box(modifier) {
        GoogleMap(
            modifier = Modifier.matchParentSize().pointerInput(Unit) {
                // Só observa o toque: o mapa continua recebendo todos os gestos.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    travarRolagem(true)
                    try {
                        do {
                            val evento = awaitPointerEvent(PointerEventPass.Initial)
                        } while (evento.changes.any { it.pressed })
                    } finally {
                        travarRolagem(false)
                    }
                }
            },
            cameraPositionState = camera,
            onMapLoaded = { carregou = true },
            uiSettings = MapUiSettings(
                zoomControlsEnabled = true, rotationGesturesEnabled = false, tiltGesturesEnabled = false,
                mapToolbarEnabled = false, compassEnabled = false, myLocationButtonEnabled = false
            )
        ) {
            if (precisao != null && precisao in 15.0..1000.0) {
                Circle(center = ponto, radius = precisao, fillColor = Color(0x2200766C), strokeColor = Color(0x9900766C), strokeWidth = 3f)
            }
            Marker(state = rememberUpdatedMarkerState(ponto), title = marcador)
        }
        if (!carregou && !demorou) {
            Box(Modifier.matchParentSize().background(Cores.atual.menta).padding(20.dp), contentAlignment = Alignment.Center) {
                Texto("Abrindo o mapa…", alinhar = TextAlign.Center)
            }
        } else if (!carregou) {
            // Uma chave recusada pelo Google se comporta como falta de internet; só quem desenvolve precisa saber.
            Texto(
                if (BuildConfig.DEBUG) "As ruas não carregaram. Se a internet está boa, o Google recusou a chave do mapa. Veja \"Google Android Maps SDK\" no Logcat."
                else "As ruas não carregaram. Confira a internet do celular.",
                Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Cores.atual.ambarSuave).padding(14.dp), 17.sp, Cores.atual.ambar
            )
        } else if (!seguindo) {
            Row(
                Modifier.align(Alignment.TopCenter).padding(12.dp).heightIn(min = 52.dp).clip(CircleShape).background(Cores.atual.acao)
                    .clickable(role = Role.Button) { seguindo = true }.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icone(R.drawable.il_locate_fixed, cor = Cores.atual.sobreAcao)
                Spacer(Modifier.width(8.dp))
                Texto("Voltar ao ponto", cor = Cores.atual.sobreAcao, negrito = true)
            }
        }
    }
}

private const val ZOOM = 16f

/** Se a localização do aparelho está ligada; confere de novo a cada 3 segundos. */
@Composable
private fun gpsLigado(): Boolean {
    val context = LocalContext.current
    fun ler() = context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) ?: true
    val ligado by produceState(ler()) {
        while (true) {
            delay(3_000)
            value = ler()
        }
    }
    return ligado
}

@Composable
internal fun MapaVazio(texto: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Cores.atual.menta).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icone(R.drawable.il_map_pin, tamanho = 48.dp, cor = Cores.atual.textoSuave)
        Spacer(Modifier.height(10.dp))
        Texto(texto, alinhar = TextAlign.Center)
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
            localizacao.iniciarAtualizacao {
                val nova = Posicao(it.latitude, it.longitude, it.accuracy.toDouble(), it.time)
                val anterior = posicao
                if (FiltroDePosicao.aceitar(anterior, nova)) {
                    // Parado: atualiza só a hora, sem fazer o ponto tremer.
                    posicao = if (anterior == null || FiltroDePosicao.mexeu(anterior, nova)) nova else anterior.copy(timestamp = nova.timestamp)
                }
            }
        }
        onDispose { localizacao.pararAtualizacao() }
    }
    val endereco = enderecoDe(posicao?.latitude, posicao?.longitude)
    val ligado = gpsLigado()

    Tela("Onde estou", onVoltar = onVoltar, rodape = rodape) {
        val atual = posicao
        if (atual != null) {
            Mapa(atual.latitude, atual.longitude, "Você está aqui", true, Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(20.dp)), atual.precisao)
        } else {
            MapaVazio(if (permitido && ligado) "Procurando o sinal do GPS…" else "A localização está desligada.", Modifier.height(320.dp))
        }
        Spacer(Modifier.height(16.dp))
        if (!permitido) {
            Botao("Ligar localização", { pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, icone = R.drawable.il_map_pin, altura = 68.dp)
            Spacer(Modifier.height(16.dp))
        } else if (!ligado) {
            Botao("Ligar o GPS", {
                runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
            }, icone = R.drawable.il_map_pin, altura = 68.dp)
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
    carregando: Boolean = false,
    extra: @Composable () -> Unit = {}
) {
    val primeiroNome = nome.substringBefore(" ")
    Tela("Onde $primeiroNome está", rodape = rodape) {
        if (posicao == null && carregando) {
            MapaVazio("Procurando a última posição…", Modifier.height(300.dp))
            return@Tela
        }
        if (posicao == null) {
            MapaVazio("Ainda não há localização de $primeiroNome.", Modifier.height(300.dp))
            Spacer(Modifier.height(16.dp))
            Aviso("O celular do idoso precisa estar com o SeniorLink aberto, a localização ligada e o compartilhamento ativo.")
            Botao("Ligar para $primeiroNome", onLigar, icone = R.drawable.il_phone)
            return@Tela
        }
        val semSinal = semSinalRecente(posicao.timestamp, agora)
        Mapa(posicao.latitude, posicao.longitude, primeiroNome, true, Modifier.fillMaxWidth().height(if (semSinal) 280.dp else 360.dp).clip(RoundedCornerShape(20.dp)), posicao.precisao)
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
    val leitura by remember(idosoId) { repositorio.observarPosicao(idosoId).map { true to it } }.collectAsState(initial = false to null)
    val (chegou, posicao) = leitura
    MapaDoIdosoConteudo(
        nome, posicao, enderecoDe(posicao?.latitude, posicao?.longitude), relogio(),
        onLigar = { ligarPara(context, telefone) },
        onComoChegar = { posicao?.let { abrirRota(context, it.latitude, it.longitude) } },
        rodape = rodape, carregando = !chegou, extra = extra
    )
}

/** Hora atual que se renova a cada 30 segundos, para textos como "há 3 min". */
@Composable
internal fun relogio(): Long {
    val agora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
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
