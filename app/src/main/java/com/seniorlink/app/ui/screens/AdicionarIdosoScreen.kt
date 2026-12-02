package com.seniorlink.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.CodigoAcesso
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.mensagemDeErro
import kotlinx.coroutines.launch

private val AzulEscuro = Color(0xFF123B63)
private val AzulPrincipal = Color(0xFF06466B)
private val VerdeMarca = Color(0xFF159C8C)
private val FundoCinza = Color(0xFFF6FAFB)
private val TextoSuave = Color(0xFF52677A)
private val BordaCard = Color(0xFFD7E3E8)


@Composable
internal fun TelaCadastroBasicoIdoso(
    repositorio: SeniorLinkRepository,
    onVoltar: () -> Unit,
    onIdosoCriado: (PerfilIdosoVinculado) -> Unit,
    onIdosoVinculado: (PerfilIdosoVinculado) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var usarCodigo by rememberSaveable { mutableStateOf(false) }
    var nomeNovo by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }
    var processando by remember { mutableStateOf(false) }

    val campoColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AzulEscuro,
        unfocusedTextColor = AzulEscuro,
        cursorColor = VerdeMarca,
        focusedBorderColor = VerdeMarca,
        unfocusedBorderColor = BordaCard,
        focusedLabelColor = VerdeMarca,
        unfocusedLabelColor = TextoSuave,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FundoCinza)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_voltar),
                contentDescription = "Voltar",
                modifier = Modifier
                    .size(52.dp)
                    .clickable { if (!processando) onVoltar() },
                contentScale = ContentScale.Fit
            )

            Text(
                text = "Adicionar idoso",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AzulPrincipal
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(false to "Cadastrar novo", true to "Tenho um código").forEach { (valor, rotulo) ->
                    val selecionado = usarCodigo == valor
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable(enabled = !processando) { usarCodigo = valor },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selecionado) VerdeMarca else Color.White,
                        border = BorderStroke(1.dp, if (selecionado) VerdeMarca else BordaCard)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                rotulo,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selecionado) Color.White else AzulPrincipal
                            )
                        }
                    }
                }
            }

            Text(
                text = if (usarCodigo) {
                    "Use esta opção se o idoso já se cadastrou no próprio celular e te passou um código."
                } else {
                    "Etapa 1 de 2 • Informe o nome. Depois você preenche a ficha e gera o código para o celular do idoso."
                },
                fontSize = 15.sp,
                color = TextoSuave,
                lineHeight = 21.sp
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, BordaCard)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (usarCodigo) {
                        OutlinedTextField(
                            value = codigo,
                            onValueChange = { novo ->
                                val limpo = CodigoAcesso.normalizar(novo)
                                if (limpo.length <= CodigoAcesso.TAMANHO) codigo = limpo
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Código do idoso") },
                            placeholder = { Text("Ex.: ABCD-2345") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = campoColors
                        )
                    } else {
                        OutlinedTextField(
                            value = nomeNovo,
                            onValueChange = { nomeNovo = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nome completo do idoso") },
                            placeholder = { Text("Ex: Maria Aparecida Silva") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = campoColors
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                enabled = !processando,
                onClick = {
                    val erroValidacao = when {
                        usarCodigo && !CodigoAcesso.valido(codigo) ->
                            "O código tem ${CodigoAcesso.TAMANHO} letras e números."
                        !usarCodigo && nomeNovo.isBlank() -> "Digite o nome completo do idoso."
                        else -> null
                    }
                    if (erroValidacao != null) {
                        Toast.makeText(context, erroValidacao, Toast.LENGTH_SHORT).show()
                    } else {
                    processando = true
                    coroutineScope.launch {
                        if (usarCodigo) {
                            runCatching { repositorio.resgatarCodigo(codigo, Papel.RESPONSAVEL) }
                                .onSuccess { idoso ->
                                    Toast.makeText(context, "${idoso.nome} foi vinculado(a) à sua conta.", Toast.LENGTH_SHORT).show()
                                    onIdosoVinculado(idoso)
                                }
                                .onFailure { erro -> Toast.makeText(context, mensagemDeErro(erro), Toast.LENGTH_LONG).show() }
                        } else {
                            runCatching { repositorio.criarIdoso(nomeNovo, Papel.RESPONSAVEL) }
                                .onSuccess { idoso -> onIdosoCriado(idoso) }
                                .onFailure { erro -> Toast.makeText(context, mensagemDeErro(erro), Toast.LENGTH_LONG).show() }
                        }
                        processando = false
                    }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeMarca)
            ) {
                if (processando) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp))
                } else {
                    Text(
                        text = if (usarCodigo) "Vincular idoso" else "Continuar para a ficha clínica ›",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
