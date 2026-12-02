package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.google.firebase.database.FirebaseDatabase
import com.seniorlink.app.R
import com.seniorlink.app.ui.viewmodel.EmergenciaViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.location.LocationRepository

private val AzulPrincipal = Color(0xFF1764A5)
private val Vermelho = Color(0xFFE94B4B)
private val VermelhoClaro = Color(0xFFFFF0F0)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val Texto = Color(0xFF18334D)


// ============================================================
// EMERGÊNCIA COM ALERTA E LOCALIZAÇÃO EM TEMPO REAL (BLINDADO)
// ============================================================

@Composable
fun EmergenciaScreen(
    onVoltar: () -> Unit,
    idosoId: String = ""
) {
    val context = LocalContext.current

    // Sem idosoId explícito, quem pede ajuda é o idoso deste aparelho.
    val aparelhoDoIdoso = idosoId.isBlank()
    val idAlvo = remember(idosoId) { idosoId.ifBlank { Sessao.idosoId(context) } }
    val viewModel: EmergenciaViewModel = viewModel(key = "emergencia_$idAlvo") { EmergenciaViewModel(idAlvo) }

    LaunchedEffect(viewModel) {
        viewModel.mensagens.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    var nomeIdoso by remember { mutableStateOf(Sessao.nomeIdoso(context).ifBlank { "Idoso" }) }

    LaunchedEffect(idAlvo) {
        if (idAlvo.isNotBlank()) {
            FirebaseDatabase.getInstance().getReference("usuarios").child(idAlvo).child("nome")
                .get()
                .addOnSuccessListener { snap ->
                    snap.getValue(String::class.java)?.takeIf { it.isNotBlank() }?.let { nomeIdoso = it }
                }
        }
    }

    // Só o aparelho do idoso publica a posição (localizacoes/{idosoId}).
    val locationRepo = remember(idAlvo, aparelhoDoIdoso) {
        LocationRepository(context, idosoId = if (aparelhoDoIdoso) idAlvo else "")
    }

    // O estado vem do banco: ao reabrir a tela, um alerta ativo continua visível.
    val estado by viewModel.estado.collectAsState()
    val alertaAtivo = estado.ativo

    var confirmar by remember { mutableStateOf(false) }
    var ultimaLoc by remember { mutableStateOf<Location?>(null) }

    val temPermissaoLocalizacao = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // Enquanto o alerta está ativo, a posição do alerta acompanha o GPS do idoso.
    DisposableEffect(alertaAtivo, aparelhoDoIdoso) {
        if (alertaAtivo && aparelhoDoIdoso && idAlvo.isNotBlank() && temPermissaoLocalizacao()) {
            locationRepo.iniciarAtualizacao { loc ->
                ultimaLoc = loc
                viewModel.atualizarPosicao(loc.latitude, loc.longitude)
            }
        }
        onDispose {
            locationRepo.pararAtualizacao()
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
            titulo = "Emergência",
            subtitulo = "Peça ajuda quando precisar.",
            onVoltar = onVoltar
        )

        Spacer(Modifier.height(28.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (alertaAtivo) Vermelho else VermelhoClaro
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 20.dp,
                        vertical = 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Box(
                    modifier = Modifier
                        .size(94.dp)
                        .background(
                            Branco,
                            RoundedCornerShape(28.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Image(
                        painter = painterResource(
                            R.drawable.ic_emergencia
                        ),
                        contentDescription = "Emergência",
                        modifier = Modifier.size(68.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = if (alertaAtivo) "ALERTA ENVIADO!" else "Precisa de ajuda?",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (alertaAtivo) Branco else Vermelho,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (alertaAtivo) {
                        "Seu responsável foi notificado e está acompanhando sua localização em tempo real."
                    } else {
                        "Toque no botão abaixo para pedir ajuda com sua localização em tempo real."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = if (alertaAtivo) Branco else Texto,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                if (!alertaAtivo) {
                    Button(
                        onClick = { confirmar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Vermelho)
                    ) {
                        Text(
                            text = "PEDIR AJUDA",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Branco
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.encerrar()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Branco)
                    ) {
                        Text(
                            text = "CANCELAR ALERTA",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Vermelho
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        RodapeTela()
    }

    if (confirmar) {

        AlertDialog(
            onDismissRequest = { confirmar = false },
            containerColor = Branco,

            title = {
                Text(
                    text = "Confirmar pedido de ajuda?",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Vermelho
                )
            },

            text = {
                Text(
                    text = "Um alerta urgente será enviado imediatamente para o painel do seu responsável junto com sua localização em tempo real.",
                    color = Texto,
                    fontSize = 16.sp
                )
            },

            confirmButton = {
                Button(
                    onClick = {
                        confirmar = false
                        viewModel.pedirAjuda(nomeIdoso, ultimaLoc?.latitude, ultimaLoc?.longitude)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Vermelho)
                ) {
                    Text(
                        "SIM, PEDIR AJUDA",
                        color = Branco,
                        fontWeight = FontWeight.Bold
                    )
                }
            },

            dismissButton = {
                TextButton(onClick = { confirmar = false }) {
                    Text(
                        "Cancelar",
                        color = AzulPrincipal
                    )
                }
            }
        )
    }
}
