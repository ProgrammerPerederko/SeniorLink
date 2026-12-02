package com.seniorlink.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.seniorlink.app.R
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.Membro
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.ui.components.CodigoAcessoDialog
import com.seniorlink.app.util.descreverTempoDecorrido
import com.seniorlink.app.ui.viewmodel.PainelResponsavelViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.seniorlink.app.services.iniciarMonitoramentoDeEmergencias

private val AzulEscuro = Color(0xFF123B63)
private val AzulPrincipal = Color(0xFF06466B)
private val VerdeMarca = Color(0xFF159C8C)
private val FundoCinza = Color(0xFFF6FAFB)
private val TextoSuave = Color(0xFF52677A)
private val BordaCard = Color(0xFFD7E3E8)
private val VerdeSuave = Color(0xFFE6F4F1)
private val AlertaFundo = Color(0xFFFFF4E5)
private val AlertaTexto = Color(0xFFB25E09)


@Composable
fun PainelResponsavelScreen(
    onSair: () -> Unit,
    onIrParaLocalizacao: (String) -> Unit,
    onIrParaAgenda: (String) -> Unit,
    onIrParaContatos: (String) -> Unit,
    onIrParaTreinamento: () -> Unit
) {
    val context = LocalContext.current
    val repositorio = remember { SeniorLinkRepository() }
    val viewModel: PainelResponsavelViewModel = viewModel()

    // Sem permissão de notificação o alerta de emergência não aparece com o app fechado.
    val permissaoNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // INICIA O SERVIÇO EM SEGUNDO PLANO PARA FUNCIONAR COM O APP FECHADO
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissaoNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        iniciarMonitoramentoDeEmergencias(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.mensagens.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    val listaVinculados by viewModel.idosos.collectAsState()
    val idosoAtualState by viewModel.idosoAtual.collectAsState()
    val idosoAtual = idosoAtualState
    val emergencias by viewModel.emergencias.collectAsState()
    val idosoEmEmergencia by viewModel.idosoEmEmergencia.collectAsState()
    val membros by viewModel.membros.collectAsState()
    val codigoGerado by viewModel.codigoGerado.collectAsState()
    val gerandoCodigo by viewModel.processando.collectAsState()

    var membroParaRemover by remember { mutableStateOf<Membro?>(null) }

    codigoGerado?.let { gerado ->
        CodigoAcessoDialog(
            titulo = if (gerado.papel == Papel.IDOSO) "Código para o celular de ${gerado.nomeIdoso}" else "Código para o cuidador",
            instrucao = if (gerado.papel == Papel.IDOSO) {
                "No celular de ${gerado.nomeIdoso}, abra o SeniorLink, toque em \"Sou idoso\" e digite este código."
            } else {
                "O cuidador cria uma conta no SeniorLink como \"Cuidador\" e digita este código para acompanhar ${gerado.nomeIdoso}."
            },
            codigo = gerado.codigo,
            onFechar = { viewModel.fecharCodigo() }
        )
    }

    membroParaRemover?.let { membro ->
        val idoso = idosoAtual
        AlertDialog(
            onDismissRequest = { membroParaRemover = null },
            containerColor = Color.White,
            title = { Text("Remover acesso?", fontWeight = FontWeight.Bold, color = AzulPrincipal) },
            text = {
                Text(
                    "${membro.nome.ifBlank { rotuloPapel(membro.papel) }} deixará de ver os dados, a localização e os alertas " +
                        "de ${idoso?.nome ?: "este idoso"}. Para voltar, será preciso um novo código.",
                    color = TextoSuave
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (idoso != null) viewModel.removerMembro(idoso.id, membro)
                        membroParaRemover = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD63636))
                ) { Text("Remover", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { membroParaRemover = null }) { Text("Cancelar", color = AzulPrincipal) }
            }
        )
    }

    var telaAtual by rememberSaveable { mutableStateOf("painel") }
    var idosoEmEdicao by remember { mutableStateOf<PerfilIdosoVinculado?>(null) }

    LaunchedEffect(listaVinculados) {
        val pendente = listaVinculados.firstOrNull { !it.cadastroCompleto }
        if (pendente != null && telaAtual == "painel" && idosoEmEdicao == null) {
            idosoEmEdicao = pendente
            telaAtual = "ficha_detalhada"
        }
    }

    when (telaAtual) {
        "novo_idoso" -> {
            TelaCadastroBasicoIdoso(
                repositorio = repositorio,
                onVoltar = { telaAtual = "painel" },
                onIdosoCriado = { recemCriado ->
                    viewModel.selecionar(recemCriado.id)
                    idosoEmEdicao = recemCriado
                    telaAtual = "ficha_detalhada"
                },
                onIdosoVinculado = { vinculado ->
                    viewModel.selecionar(vinculado.id)
                    telaAtual = "painel"
                }
            )
        }

        "ficha_detalhada" -> {
            val alvo = idosoEmEdicao ?: idosoAtual
            if (alvo != null) {
                TelaFichaAprofundadaIdoso(
                    idoso = alvo,
                    repositorio = repositorio,
                    onVoltar = {
                        idosoEmEdicao = null
                        telaAtual = "painel"
                    },
                    onConcluido = {
                        idosoEmEdicao = null
                        telaAtual = "painel"
                    }
                )
            } else {
                telaAtual = "painel"
            }
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FundoCinza)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_voltar),
                            contentDescription = "Voltar",
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onSair() },
                            contentScale = ContentScale.Fit
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Painel do Responsável",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AzulPrincipal
                            )
                            Text(
                                text = "Acompanhamento e Gestão de Cuidados",
                                fontSize = 13.sp,
                                color = TextoSuave
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // BANNER VERMELHO URGENTE: abre o mapa com a posição do alerta
                    val emergenciaAtual = idosoEmEmergencia
                    if (emergenciaAtual != null) {
                        val alerta = emergencias[emergenciaAtual.id] ?: EstadoEmergencia()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFD63636),
                            shadowElevation = 6.dp
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "🚨 PEDIDO DE AJUDA URGENTE!",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${emergenciaAtual.nome} acionou o botão de emergência " +
                                        descreverTempoDecorrido(alerta.timestamp) + ".",
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val lat = alerta.latitude
                                            val lng = alerta.longitude
                                            if (lat != null && lng != null) {
                                                abrirNoMapa(context, lat, lng, emergenciaAtual.nome)
                                            } else {
                                                Toast.makeText(context, "Aguardando o GPS do idoso. Mostrando a última posição conhecida.", Toast.LENGTH_SHORT).show()
                                                onIrParaLocalizacao(emergenciaAtual.id)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "ABRIR NO MAPA",
                                            color = Color(0xFFD63636),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Button(
                                        onClick = { viewModel.encerrarEmergencia(emergenciaAtual.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AzulEscuro),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "ENCERRAR ALERTA",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Idosos vinculados",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrincipal
                        )

                        Button(
                            onClick = { telaAtual = "novo_idoso" },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeMarca),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                        ) {
                            Text(
                                text = "+ Adicionar Idoso",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (listaVinculados.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable { telaAtual = "novo_idoso" },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BordaCard)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Nenhum idoso vinculado. Toque para adicionar.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextoSuave
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listaVinculados.forEach { idoso ->
                                AbasIdosoItem(
                                    nome = idoso.nome,
                                    selecionado = idoso.id == idosoAtual?.id,
                                    onClick = { viewModel.selecionar(idoso.id) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (idosoAtual != null && !idosoAtual.cadastroCompleto) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .clickable {
                                    idosoEmEdicao = idosoAtual
                                    telaAtual = "ficha_detalhada"
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = AlertaFundo,
                            border = BorderStroke(1.dp, AlertaTexto.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ficha clínica pendente",
                                        fontWeight = FontWeight.Bold,
                                        color = AlertaTexto,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Complete os dados médicos e de emergência de ${idosoAtual.nome}.",
                                        fontSize = 12.sp,
                                        color = AlertaTexto
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AlertaTexto
                                ) {
                                    Text(
                                        text = "Preencher",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, BordaCard)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarIniciais(
                                    nome = idosoAtual?.nome ?: "Idoso",
                                    modifier = Modifier.size(54.dp)
                                )

                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = idosoAtual?.nome ?: "Nenhum idoso",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AzulPrincipal
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (idosoAtual != null) "Idade: ${idosoAtual.idade.ifBlank { "não informada" }}" else "Cadastre um idoso para começar",
                                        fontSize = 12.sp,
                                        color = VerdeMarca,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = BordaCard, thickness = 1.dp)
                            Spacer(modifier = Modifier.height(16.dp))

                            InfoLinhaResumida(
                                rotulo = "Condições Médicas e Tipo Sanguíneo:",
                                valor = if (idosoAtual == null) "-" else "${idosoAtual.condicoesMedicas.ifBlank { "Nenhuma informada" }} | Sangue: ${idosoAtual.tipoSanguineo.ifBlank { "Não inf." }}"
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            InfoLinhaResumida(
                                rotulo = "Medicamentos e Alergias:",
                                valor = if (idosoAtual == null) "-" else "Remédios: ${idosoAtual.medicamentos.ifBlank { "Nenhum" }} | Alergias: ${idosoAtual.alergias.ifBlank { "Nenhuma" }}"
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            InfoLinhaResumida(
                                rotulo = "Endereço e Contato:",
                                valor = if (idosoAtual == null) "-" else "${idosoAtual.endereco.ifBlank { "Endereço pendente" }} | Tel: ${idosoAtual.telefone.ifBlank { "-" }}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Gerenciamento e Rotina",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulPrincipal
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardAcaoRapida(
                            titulo = "Localização Exata",
                            subtitulo = "Ver mapa de ${idosoAtual?.nome ?: "idoso"}",
                            iconeRes = R.drawable.ic_localizacao,
                            modifier = Modifier.weight(1f),
                            onClick = { idosoAtual?.let { onIrParaLocalizacao(it.id) } ?: run { telaAtual = "novo_idoso" } }
                        )
                        CardAcaoRapida(
                            titulo = "Agenda e Lembretes",
                            subtitulo = "Gerenciar rotina e avisos",
                            iconeRes = R.drawable.ic_lembretes,
                            modifier = Modifier.weight(1f),
                            onClick = { idosoAtual?.let { onIrParaAgenda(it.id) } ?: run { telaAtual = "novo_idoso" } }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardAcaoRapida(
                            titulo = "Ficha Clínica",
                            subtitulo = "Editar dados médicos",
                            iconeRes = R.drawable.icon_idoso,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (idosoAtual != null) {
                                    idosoEmEdicao = idosoAtual
                                    telaAtual = "ficha_detalhada"
                                } else {
                                    telaAtual = "novo_idoso"
                                }
                            }
                        )
                        CardAcaoRapida(
                            titulo = "Contatos e Rede",
                            subtitulo = "Equipe de apoio e médicos",
                            iconeRes = R.drawable.ic_contatos,
                            modifier = Modifier.weight(1f),
                            onClick = { idosoAtual?.let { onIrParaContatos(it.id) } ?: run { telaAtual = "novo_idoso" } }
                        )
                    }

                    if (idosoAtual != null) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "Acessos de ${idosoAtual.nome}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrincipal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Gere um código para o celular do idoso ou para um cuidador. Cada código vale uma vez, por 48 horas.",
                            fontSize = 12.sp,
                            color = TextoSuave,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.gerarCodigo(idosoAtual, Papel.IDOSO) },
                                enabled = !gerandoCodigo,
                                modifier = Modifier.weight(1f).height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, AzulPrincipal)
                            ) {
                                Text("Código para o celular do idoso", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AzulPrincipal)
                            }
                            OutlinedButton(
                                onClick = { viewModel.gerarCodigo(idosoAtual, Papel.CUIDADOR) },
                                enabled = !gerandoCodigo,
                                modifier = Modifier.weight(1f).height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, AzulPrincipal)
                            ) {
                                Text("Código para um cuidador", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AzulPrincipal)
                            }
                        }

                        if (membros.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ListaDeAcessos(
                                membros = membros,
                                onRemover = { membroParaRemover = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    OutlinedButton(
                        onClick = onIrParaTreinamento,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, VerdeMarca),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                    ) {
                        Text(
                            text = "Acessar Treinamento do Responsável",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = VerdeMarca
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/** Quem pode ver os dados do idoso, com opção de remover o acesso. */
@Composable
private fun ListaDeAcessos(
    membros: List<Membro>,
    onRemover: (Membro) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BordaCard)
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            membros.forEachIndexed { indice, membro ->
                if (indice > 0) HorizontalDivider(color = BordaCard, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = membro.nome.ifBlank { rotuloPapel(membro.papel) } + if (membro.ehVoce) " (você)" else "",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AzulPrincipal,
                            maxLines = 1
                        )
                        Text(
                            text = rotuloPapel(membro.papel),
                            fontSize = 12.sp,
                            color = TextoSuave
                        )
                    }
                    if (!membro.ehVoce) {
                        TextButton(onClick = { onRemover(membro) }) {
                            Text("Remover", color = Color(0xFFD63636), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

internal fun rotuloPapel(papel: String): String = when (papel) {
    Papel.RESPONSAVEL -> "Responsável"
    Papel.CUIDADOR -> "Cuidador"
    Papel.IDOSO -> "Celular do idoso"
    else -> "Acesso"
}

@Composable
fun AvatarIniciais(nome: String, modifier: Modifier = Modifier) {
    val iniciais = remember(nome) {
        val partes = nome.trim().split(" ").filter { it.isNotBlank() }
        when {
            partes.isEmpty() -> "SL"
            partes.size == 1 -> partes[0].take(2).uppercase()
            else -> "${partes[0].take(1)}${partes.last().take(1)}".uppercase()
        }
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = VerdeSuave,
        border = BorderStroke(1.dp, VerdeMarca.copy(alpha = 0.5f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = iniciais,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = VerdeMarca
            )
        }
    }
}


@Composable
private fun AbasIdosoItem(
    nome: String,
    selecionado: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(44.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selecionado) AzulPrincipal else Color.White,
        border = BorderStroke(1.dp, if (selecionado) AzulPrincipal else BordaCard),
        shadowElevation = if (selecionado) 3.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = nome,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (selecionado) Color.White else AzulPrincipal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InfoLinhaResumida(rotulo: String, valor: String) {
    Column {
        Text(text = rotulo, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextoSuave)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = valor, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AzulPrincipal)
    }
}

@Composable
private fun CardAcaoRapida(
    titulo: String,
    subtitulo: String,
    iconeRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(108.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, BordaCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = titulo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AzulPrincipal)
                Image(
                    painter = painterResource(id = iconeRes),
                    contentDescription = titulo,
                    modifier = Modifier.size(24.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Text(text = subtitulo, fontSize = 12.sp, color = TextoSuave, lineHeight = 16.sp, maxLines = 2)
        }
    }
}
/** Abre a posição no app de mapas; se não houver um, usa o Google Maps na web. */
private fun abrirNoMapa(context: Context, lat: Double, lng: Double, nome: String) {
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(nome)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng"))
        )
    }
}
