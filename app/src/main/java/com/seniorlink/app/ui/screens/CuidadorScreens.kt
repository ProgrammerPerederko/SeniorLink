package com.seniorlink.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.seniorlink.app.R
import com.seniorlink.app.data.CodigoAcesso
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.mensagemDeErro
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.services.iniciarMonitoramentoDeEmergencias
import kotlinx.coroutines.launch

// ============================================================
// CORES DO SENIORLINK
// ============================================================

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val AzulClaro = Color(0xFFEAF4FC)

private val Verde = Color(0xFF079B91)
private val VerdeClaro = Color(0xFFE8F7F5)

private val Vermelho = Color(0xFFE94B4B)

private val Fundo = Color(0xFFF7F9FC)
private val Texto = Color(0xFF18334D)
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// ÁREA DO CUIDADOR
// ============================================================

@Composable
fun CuidadorScreen(
    onSair: () -> Unit,
    onAgenda: () -> Unit,
    onLocalizacao: () -> Unit,
    onEmergencia: () -> Unit,
    onOrientacoes: () -> Unit
) {
    val context = LocalContext.current
    val escala = SeniorLinkPrefs.escalaFonte
    val coroutineScope = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }

    val vinculados by repositorio.observarIdososVinculados()
        .collectAsState(initial = null as List<PerfilIdosoVinculado>?)

    var idosoId by remember { mutableStateOf(Sessao.idosoId(context)) }

    // Mantém um idoso selecionado e salvo na sessão para as telas de detalhe.
    LaunchedEffect(vinculados) {
        val lista = vinculados ?: return@LaunchedEffect
        val escolhido = lista.find { it.id == idosoId } ?: lista.firstOrNull()
        if (escolhido != null) {
            idosoId = escolhido.id
            Sessao.selecionarIdoso(context, escolhido.id, escolhido.nome)
        } else {
            idosoId = ""
        }
    }

    val idosoAtual = vinculados?.find { it.id == idosoId }
    val nomeRealIdoso = idosoAtual?.nome ?: if (vinculados == null) "Carregando..." else "Nenhum idoso vinculado"

    val permissaoNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    var codigo by remember { mutableStateOf("") }
    var vinculando by remember { mutableStateOf(false) }

    // Pedidos de ajuda também chegam ao cuidador com o app fechado.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissaoNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        iniciarMonitoramentoDeEmergencias(context)
    }

    fun comIdoso(acao: () -> Unit): () -> Unit = {
        if (idosoAtual != null) acao()
        else Toast.makeText(context, "Primeiro vincule um idoso com o código do responsável.", Toast.LENGTH_LONG).show()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Fundo
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    top = 40.dp,
                    end = 20.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // ====================================================
                // CABEÇALHO
                // ====================================================
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .clickable { onSair() },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_voltar),
                                contentDescription = "Voltar",
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Área do cuidador",
                                fontSize = (22 * escala).sp,
                                fontWeight = FontWeight.Bold,
                                color = AzulEscuro
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Cuidados, rotina e segurança.",
                                fontSize = (13 * escala).sp,
                                color = TextoSecundario
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VerdeClaro),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.icon_cuidador),
                                contentDescription = "Cuidador",
                                modifier = Modifier.size(34.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                // ====================================================
                // SAUDAÇÃO
                // ====================================================
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Olá, cuidador!",
                        fontSize = (26 * escala).sp,
                        fontWeight = FontWeight.Bold,
                        color = Texto
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Acompanhe os principais cuidados do idoso durante o dia.",
                        fontSize = (15 * escala).sp,
                        lineHeight = (22 * escala).sp,
                        color = TextoSecundario
                    )
                }

                // ====================================================
                // PESSOA ACOMPANHADA (NOME REAL DINÂMICO)
                // ====================================================
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Borda),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(AzulClaro),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.icon_idoso),
                                    contentDescription = "Idoso",
                                    modifier = Modifier.size(46.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Pessoa acompanhada",
                                    fontSize = (12 * escala).sp,
                                    color = TextoSecundario
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = nomeRealIdoso,
                                    fontSize = (20 * escala).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AzulEscuro
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Cuidados em andamento",
                                    fontSize = (13 * escala).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Verde
                                )
                            }
                        }
                    }
                }

                // ====================================================
                // TROCAR DE IDOSO (QUANDO HÁ MAIS DE UM)
                // ====================================================
                val lista = vinculados.orEmpty()
                if (lista.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lista.forEach { idoso ->
                                val selecionado = idoso.id == idosoId
                                Surface(
                                    modifier = Modifier.clickable {
                                        idosoId = idoso.id
                                        Sessao.selecionarIdoso(context, idoso.id, idoso.nome)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (selecionado) AzulPrincipal else Color.White,
                                    border = BorderStroke(1.dp, if (selecionado) AzulPrincipal else Borda)
                                ) {
                                    Text(
                                        text = idoso.nome,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selecionado) Color.White else AzulPrincipal
                                    )
                                }
                            }
                        }
                    }
                }

                // ====================================================
                // VINCULAR IDOSO COM CÓDIGO
                // ====================================================
                if (vinculados != null) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Borda)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (idosoAtual == null) "Vincule o idoso que você acompanha" else "Acompanhar outro idoso",
                                    fontSize = (16 * escala).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AzulEscuro
                                )
                                Text(
                                    text = "Peça ao responsável o código \"para um cuidador\" e digite abaixo.",
                                    fontSize = (13 * escala).sp,
                                    color = TextoSecundario
                                )
                                OutlinedTextField(
                                    value = codigo,
                                    onValueChange = { novo ->
                                        val limpo = CodigoAcesso.normalizar(novo)
                                        if (limpo.length <= CodigoAcesso.TAMANHO) codigo = limpo
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text("Código do cuidador") },
                                    placeholder = { Text("Ex.: ABCD-2345") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Button(
                                    enabled = !vinculando,
                                    onClick = {
                                        if (!CodigoAcesso.valido(codigo)) {
                                            Toast.makeText(context, "O código tem ${CodigoAcesso.TAMANHO} letras e números.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            vinculando = true
                                            coroutineScope.launch {
                                                runCatching { repositorio.resgatarCodigo(codigo, Papel.CUIDADOR) }
                                                    .onSuccess { idoso ->
                                                        codigo = ""
                                                        idosoId = idoso.id
                                                        Sessao.selecionarIdoso(context, idoso.id, idoso.nome)
                                                        Toast.makeText(context, "Agora você acompanha ${idoso.nome}.", Toast.LENGTH_SHORT).show()
                                                    }
                                                    .onFailure { erro ->
                                                        Toast.makeText(context, mensagemDeErro(erro), Toast.LENGTH_LONG).show()
                                                    }
                                                vinculando = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Verde)
                                ) {
                                    Text(if (vinculando) "Vinculando..." else "Vincular", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }

                // ====================================================
                // TÍTULO
                // ====================================================
                item {
                    Text(
                        text = "Cuidados de hoje",
                        fontSize = (20 * escala).sp,
                        fontWeight = FontWeight.Bold,
                        color = Texto
                    )
                }

                // ====================================================
                // AGENDA DE CUIDADOS
                // ====================================================
                item {
                    AcaoCuidadorCard(
                        titulo = "Agenda de cuidados",
                        descricao = "Veja os lembretes e tarefas do dia.",
                        iconRes = R.drawable.ic_lembretes,
                        fundoIcone = AzulClaro,
                        escala = escala,
                        onClick = comIdoso(onAgenda)
                    )
                }

                // ====================================================
                // LOCALIZAÇÃO
                // ====================================================
                item {
                    AcaoCuidadorCard(
                        titulo = "Localização",
                        descricao = "Confira a localização do idoso.",
                        iconRes = R.drawable.ic_localizacao,
                        fundoIcone = AzulClaro,
                        escala = escala,
                        onClick = comIdoso(onLocalizacao)
                    )
                }

                // ====================================================
                // EMERGÊNCIA
                // ====================================================
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = comIdoso(onEmergencia)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Vermelho),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_emergencia),
                                    contentDescription = "Emergência",
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Emergência",
                                    fontSize = (19 * escala).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Acesse rapidamente a função de ajuda.",
                                    fontSize = (13 * escala).sp,
                                    lineHeight = (19 * escala).sp,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }

                // ====================================================
                // ORIENTAÇÕES
                // ====================================================
                item {
                    AcaoCuidadorCard(
                        titulo = "Orientações",
                        descricao = "Aprenda a utilizar os recursos do SeniorLink.",
                        iconRes = R.drawable.icon_cuidador,
                        fundoIcone = VerdeClaro,
                        escala = escala,
                        onClick = onOrientacoes
                    )
                }

                // ====================================================
                // MENSAGEM
                // ====================================================
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "O SeniorLink ajuda o cuidador a manter a rotina do idoso mais segura e organizada.",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontSize = (13 * escala).sp,
                        lineHeight = (20 * escala).sp,
                        color = TextoSecundario
                    )
                }
            }

            // ====================================================
            // RODAPÉ
            // ====================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SeniorLink",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulPrincipal
                )
                Text(
                    text = "  •  Cuidado, autonomia e conexão",
                    fontSize = 12.sp,
                    color = TextoSecundario
                )
            }
        }
    }
}


// ============================================================
// CARD DO CUIDADOR
// ============================================================

@Composable
private fun AcaoCuidadorCard(
    titulo: String,
    descricao: String,
    iconRes: Int,
    fundoIcone: Color,
    escala: Float,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Borda),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(fundoIcone),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = titulo,
                    modifier = Modifier.size(36.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = titulo,
                    fontSize = (17 * escala).sp,
                    fontWeight = FontWeight.Bold,
                    color = AzulEscuro
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = descricao,
                    fontSize = (13 * escala).sp,
                    lineHeight = (18 * escala).sp,
                    color = TextoSecundario
                )
            }
        }
    }
}