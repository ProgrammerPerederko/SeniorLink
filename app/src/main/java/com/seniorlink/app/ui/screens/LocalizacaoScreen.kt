package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import com.seniorlink.app.R
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository
import com.seniorlink.app.util.descreverTempoDecorrido
import kotlinx.coroutines.launch

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val AzulClaro = Color(0xFFEAF4FC)
private val Verde = Color(0xFF079B91)
private val VerdeClaro = Color(0xFFE8F7F5)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val TextoSecundario = Color(0xFF66788A)


// ============================================================
// LOCALIZAÇÃO (TEMPO REAL DO IDOSO E MAPA DO RESPONSÁVEL)
// ============================================================

@Composable
private fun MapaLocalizacao(
    location: Location,
    tituloMarcador: String = "Idoso",
    modifier: Modifier = Modifier
) {

    val posicao = LatLng(
        location.latitude,
        location.longitude
    )

    val cameraPositionState =
        rememberCameraPositionState {
            position =
                CameraPosition.fromLatLngZoom(
                    posicao,
                    16f
                )
        }

    val markerState =
        rememberUpdatedMarkerState(
            position = posicao
        )

    LaunchedEffect(
        location.latitude,
        location.longitude
    ) {
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(
                posicao,
                16f
            )
        )
        markerState.position = posicao
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isBuildingEnabled = true,
            isTrafficEnabled = false,
            isIndoorEnabled = false
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            scrollGesturesEnabled = true,
            zoomGesturesEnabled = true,
            rotationGesturesEnabled = true
        )
    ) {
        Marker(
            state = markerState,
            title = tituloMarcador,
            snippet = "Localização atual do SeniorLink"
        )
    }
}

@Composable
fun LocalizacaoScreen(
    onVoltar: () -> Unit,
    idosoId: String = ""
) {
    val context = LocalContext.current
    // Sem idosoId: este aparelho é o do idoso e publica a própria posição.
    // Com idosoId: responsável ou cuidador acompanhando a posição publicada.
    val idosoIdLocal = remember(idosoId) { if (idosoId.isBlank()) Sessao.idosoId(context) else "" }
    val locationRepository = remember(idosoIdLocal) {
        LocationRepository(context, idosoId = idosoIdLocal)
    }

    var localizacaoLocal by remember { mutableStateOf<Location?>(null) }
    var latRemota by remember { mutableStateOf<Double?>(null) }
    var lngRemota by remember { mutableStateOf<Double?>(null) }
    var precisaoRemota by remember { mutableStateOf<Float?>(null) }
    var nomeIdosoRemoto by remember { mutableStateOf("Idoso") }

    var rastreamentoAtivo by remember { mutableStateOf(false) }
    var mensagemStatus by remember { mutableStateOf("Aguardando sinal de GPS...") }

    LaunchedEffect(idosoId) {
        if (idosoId.isNotBlank()) {
            FirebaseDatabase.getInstance().getReference("usuarios").child(idosoId).child("nome")
                .get()
                .addOnSuccessListener { snap ->
                    snap.getValue(String::class.java)?.takeIf { it.isNotBlank() }?.let { nomeIdosoRemoto = it }
                }
        }
    }

    // MODO ACOMPANHAMENTO: escuta a localização publicada pelo aparelho do idoso
    DisposableEffect(idosoId) {
        if (idosoId.isNotBlank()) {
            val ref = FirebaseDatabase.getInstance().getReference("localizacoes").child(idosoId)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val lat = snapshot.child("latitude").getValue(Double::class.java)
                    val lng = snapshot.child("longitude").getValue(Double::class.java)
                    val prec = snapshot.child("precisao").getValue(Double::class.java)?.toFloat()
                    val timestamp = snapshot.child("timestamp").getValue(Long::class.java)

                    if (lat != null && lng != null) {
                        latRemota = lat
                        lngRemota = lng
                        precisaoRemota = prec
                        rastreamentoAtivo = true
                        mensagemStatus = "Última atualização: " + descreverTempoDecorrido(timestamp)
                    } else {
                        rastreamentoAtivo = false
                        mensagemStatus = "Aguardando $nomeIdosoRemoto abrir o aplicativo e liberar o GPS."
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    mensagemStatus = "Sem permissão para ver esta localização."
                }
            }
            ref.addValueEventListener(listener)
            onDispose { ref.removeEventListener(listener) }
        } else {
            onDispose { }
        }
    }

    // MODO IDOSO: Captura o GPS do próprio aparelho
    fun possuiPermissaoLocalizacao(): Boolean {
        val permissaoPrecisa = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val permissaoAproximada = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return permissaoPrecisa || permissaoAproximada
    }

    fun iniciarLocalizacaoLocal() {
        if (!possuiPermissaoLocalizacao()) {
            mensagemStatus = "Permissão de localização necessária."
            return
        }

        locationRepository.iniciarAtualizacao { location ->
            localizacaoLocal = location
            rastreamentoAtivo = true
            mensagemStatus = "Localização atualizada."
        }
    }

    val permissaoLocalizacaoLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissoes ->
            val precisa = permissoes[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val aproximada = permissoes[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (precisa || aproximada) {
                mensagemStatus = "Permissão concedida."
                iniciarLocalizacaoLocal()
            } else {
                mensagemStatus = "A permissão de localização foi negada."
            }
        }

    DisposableEffect(Unit) {
        if (idosoId.isBlank() && possuiPermissaoLocalizacao()) {
            iniciarLocalizacaoLocal()
        }
        onDispose {
            locationRepository.pararAtualizacao()
        }
    }

    val locationParaMapa: Location? = remember(latRemota, lngRemota, localizacaoLocal, idosoId) {
        if (idosoId.isNotBlank() && latRemota != null && lngRemota != null) {
            Location("firebase").apply {
                latitude = latRemota!!
                longitude = lngRemota!!
                accuracy = precisaoRemota ?: 10f
            }
        } else {
            localizacaoLocal
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fundo)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 22.dp,
                top = 42.dp,
                end = 22.dp,
                bottom = 24.dp
            )
    ) {

        CabecalhoTela(
            titulo = if (idosoId.isNotBlank()) "Localização de $nomeIdosoRemoto" else "Localização",
            subtitulo = "Acompanhe a localização em tempo real.",
            onVoltar = onVoltar
        )

        Spacer(Modifier.height(26.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (rastreamentoAtivo) VerdeClaro else AzulClaro
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .background(
                            if (rastreamentoAtivo) Verde else AzulPrincipal,
                            RoundedCornerShape(50)
                        )
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (rastreamentoAtivo) "Localização ativa" else "Localização aguardando",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (rastreamentoAtivo) Verde else AzulPrincipal
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = mensagemStatus,
                        fontSize = 12.sp,
                        color = TextoSecundario
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Branco)
        ) {
            if (locationParaMapa != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                ) {
                    MapaLocalizacao(
                        location = locationParaMapa,
                        tituloMarcador = if (idosoId.isNotBlank()) nomeIdosoRemoto else "Idoso",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(R.drawable.ic_localizacao),
                            contentDescription = "Localização",
                            modifier = Modifier.size(76.dp),
                            contentScale = ContentScale.Fit
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Aguardando localização",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulEscuro
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = mensagemStatus,
                            fontSize = 13.sp,
                            color = TextoSecundario,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        CardSecao(titulo = "Informações da localização") {
            LinhaInformacao(
                "Latitude",
                locationParaMapa?.latitude?.toString() ?: "Ainda não disponível"
            )

            LinhaInformacao(
                "Longitude",
                locationParaMapa?.longitude?.toString() ?: "Ainda não disponível"
            )

            LinhaInformacao(
                "Precisão",
                locationParaMapa?.accuracy?.let { "${it.toInt()} metros" } ?: "Ainda não disponível"
            )

            LinhaInformacao(
                "Status",
                if (rastreamentoAtivo) "Atualizando" else "Aguardando"
            )
        }

        if (idosoId.isBlank()) {
            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    if (possuiPermissaoLocalizacao()) {
                        iniciarLocalizacaoLocal()
                    } else {
                        permissaoLocalizacaoLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
            ) {
                Text(
                    text = if (rastreamentoAtivo) "Atualizar localização" else "Ativar localização",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))

            if (localizacaoLocal != null) {
                OutlinedButton(
                    onClick = {
                        locationRepository.pararAtualizacao()
                        rastreamentoAtivo = false
                        mensagemStatus = "Atualização de localização pausada."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = "Pausar localização",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulPrincipal
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        RodapeTela()
    }
}
