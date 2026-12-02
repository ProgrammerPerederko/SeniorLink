package com.seniorlink.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.seniorlink.app.alarm.LembreteScheduler
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.ui.viewmodel.LembretesViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val Verde = Color(0xFF079B91)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// LEMBRETES (ISOLADOS POR IDOSO + ALARME NA TELA BLOQUEADA)
// ============================================================

@Composable
fun LembretesScreen(
    onVoltar: () -> Unit,
    idosoId: String = ""
) {
    val context = LocalContext.current

    // Sem idosoId explícito, a tela é do próprio idoso neste aparelho.
    val aparelhoDoIdoso = idosoId.isBlank()
    val idAlvo = remember(idosoId) { idosoId.ifBlank { Sessao.idosoId(context) } }

    val viewModel: LembretesViewModel = viewModel(key = "lembretes_$idAlvo") { LembretesViewModel(idAlvo) }
    val lembretesRemotos by viewModel.lembretes.collectAsState()
    val lembretes = lembretesRemotos.orEmpty()

    LaunchedEffect(viewModel) {
        viewModel.mensagens.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (aparelhoDoIdoso && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Os alarmes tocam no aparelho do idoso; nos demais a tela só gerencia a lista.
    LaunchedEffect(lembretesRemotos) {
        val lista = lembretesRemotos
        if (aparelhoDoIdoso && lista != null) {
            LembreteScheduler.sincronizar(context, idAlvo, lista)
        }
    }

    var mostrarNovoModal by remember { mutableStateOf(false) }

    val concluidos = lembretes.count { it.concluido }
    val total = lembretes.size
    val progresso = if (total > 0) concluidos.toFloat() / total else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Fundo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 22.dp,
                    top = 42.dp,
                    end = 22.dp,
                    bottom = 20.dp
                )
        ) {
            CabecalhoTela(
                titulo = "Meus Lembretes",
                subtitulo = "Avisos sonoros mesmo com tela bloqueada.",
                onVoltar = onVoltar
            )

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = AzulEscuro,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Rotina de Hoje",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Branco
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (total == 0) "Nenhum lembrete agendado" else "$concluidos de $total concluídos",
                                fontSize = 14.sp,
                                color = Branco.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Verde,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${(progresso * 100).toInt()}%",
                                    color = Branco,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { progresso },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = Verde,
                        trackColor = Branco.copy(alpha = 0.2f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (lembretes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⏰", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tudo tranquilo por aqui!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulEscuro
                        )
                        Text(
                            text = "Toque no botão abaixo para criar um aviso.",
                            fontSize = 14.sp,
                            color = TextoSecundario
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(lembretes, key = { it.id }) { lembrete ->
                        CardLembreteBonito(
                            lembrete = lembrete,
                            onAlternarConcluido = { viewModel.alternarConcluido(lembrete) },
                            onExcluir = {
                                viewModel.excluir(lembrete) {
                                    LembreteScheduler.cancelarLembrete(context, lembrete.id)
                                }
                            }
                        )
                    }
                }
            }
        }

        Button(
            onClick = { mostrarNovoModal = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .height(60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Verde),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
        ) {
            Text(
                text = "+ Criar Novo Lembrete",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Branco
            )
        }

        if (mostrarNovoModal) {
            var tituloNovo by remember { mutableStateOf("") }
            var categoriaSelecionada by remember { mutableStateOf("Remédio") }
            var horarioSelecionado by remember { mutableStateOf("08:00") }

            val calendar = Calendar.getInstance()
            val timePickerDialog = TimePickerDialog(
                context,
                { _, hora, minuto ->
                    horarioSelecionado = String.format(Locale.getDefault(), "%02d:%02d", hora, minuto)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            )

            AlertDialog(
                onDismissRequest = { mostrarNovoModal = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = Branco,
                title = {
                    Text(
                        text = "Novo Lembrete",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AzulEscuro
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = tituloNovo,
                            onValueChange = { tituloNovo = it },
                            label = {
                                Text(
                                    text = "O que lembrar?",
                                    color = Color(0xFF123B63),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "Ex: Tomar Losartana 50mg",
                                    color = Color(0xFF66788A)
                                )
                            },
                            textStyle = TextStyle(
                                color = Color(0xFF0A2E4D),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0A2E4D),
                                unfocusedTextColor = Color(0xFF0A2E4D),
                                disabledTextColor = Color(0xFF0A2E4D),
                                focusedContainerColor = Color(0xFFF0F4F8),
                                unfocusedContainerColor = Color(0xFFF0F4F8),
                                cursorColor = Color(0xFF079B91),
                                focusedBorderColor = Color(0xFF079B91),
                                unfocusedBorderColor = Color(0xFF1764A5),
                                focusedLabelColor = Color(0xFF079B91),
                                unfocusedLabelColor = Color(0xFF123B63),
                                selectionColors = TextSelectionColors(
                                    handleColor = Color(0xFF079B91),
                                    backgroundColor = Color(0xFF079B91).copy(alpha = 0.25f)
                                )
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clickable { timePickerDialog.show() },
                            shape = RoundedCornerShape(16.dp),
                            color = Fundo,
                            border = BorderStroke(1.5.dp, Verde)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Horário do Alarme:", fontSize = 15.sp, color = TextoSecundario, fontWeight = FontWeight.Medium)
                                Text("⏰ $horarioSelecionado", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = AzulEscuro)
                            }
                        }

                        Text("Categoria:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AzulEscuro)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Remédio", "Consulta", "Água / Rotina").forEach { cat ->
                                val ativo = categoriaSelecionada == cat
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clickable { categoriaSelecionada = cat },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (ativo) AzulEscuro else Fundo,
                                    border = BorderStroke(1.dp, if (ativo) AzulEscuro else Borda)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = cat,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ativo) Branco else AzulEscuro
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.criar(tituloNovo, horarioSelecionado, categoriaSelecionada) {
                                mostrarNovoModal = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Verde)
                    ) {
                        Text("Agendar Alarme", color = Branco, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarNovoModal = false }) {
                        Text("Cancelar", color = TextoSecundario)
                    }
                }
            )
        }
    }
}

@Composable
private fun CardLembreteBonito(
    lembrete: Lembrete,
    onAlternarConcluido: () -> Unit,
    onExcluir: () -> Unit
) {
    val corCategoria = when (lembrete.categoria) {
        "Remédio" -> Verde
        "Consulta" -> AzulPrincipal
        else -> Color(0xFFE67E22)
    }

    val iconeEmoji = when (lembrete.categoria) {
        "Remédio" -> "💊"
        "Consulta" -> "🩺"
        else -> "💧"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAlternarConcluido() },
        shape = RoundedCornerShape(20.dp),
        color = if (lembrete.concluido) Color(0xFFEFF4F6) else Branco,
        shadowElevation = if (lembrete.concluido) 0.dp else 3.dp,
        border = BorderStroke(
            width = if (lembrete.concluido) 1.dp else 1.5.dp,
            color = if (lembrete.concluido) Borda else corCategoria.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (lembrete.concluido) Color.LightGray.copy(alpha = 0.3f) else corCategoria.copy(alpha = 0.12f),
                modifier = Modifier
                    .width(76.dp)
                    .height(68.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = iconeEmoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = lembrete.horario,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (lembrete.concluido) TextoSecundario else corCategoria
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lembrete.categoria.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (lembrete.concluido) TextoSecundario else corCategoria
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lembrete.titulo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (lembrete.concluido) TextoSecundario else AzulEscuro,
                    textDecoration = if (lembrete.concluido) TextDecoration.LineThrough else TextDecoration.None
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (lembrete.concluido) "✓ Concluído" else "Toque para marcar como feito",
                    fontSize = 12.sp,
                    color = if (lembrete.concluido) Verde else TextoSecundario,
                    fontWeight = if (lembrete.concluido) FontWeight.Bold else FontWeight.Normal
                )
            }

            IconButton(onClick = onExcluir) {
                Text("🗑️", fontSize = 18.sp)
            }
        }
    }
}
