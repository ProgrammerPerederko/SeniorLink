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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R
import com.seniorlink.app.data.PerfilIdosoVinculado
import com.seniorlink.app.data.SeniorLinkRepository

private val AzulEscuro = Color(0xFF123B63)
private val AzulPrincipal = Color(0xFF06466B)
private val VerdeMarca = Color(0xFF159C8C)
private val FundoCinza = Color(0xFFF6FAFB)
private val TextoSuave = Color(0xFF52677A)
private val BordaCard = Color(0xFFD7E3E8)


@Composable
internal fun TelaFichaAprofundadaIdoso(
    idoso: PerfilIdosoVinculado,
    repositorio: SeniorLinkRepository,
    onVoltar: () -> Unit,
    onConcluido: () -> Unit
) {
    val context = LocalContext.current
    var idade by remember { mutableStateOf(idoso.idade) }
    var tipoSanguineo by remember { mutableStateOf(idoso.tipoSanguineo) }
    var telefone by remember { mutableStateOf(idoso.telefone) }
    var endereco by remember { mutableStateOf(idoso.endereco) }
    var condicoesMedicas by remember { mutableStateOf(idoso.condicoesMedicas) }
    var medicamentos by remember { mutableStateOf(idoso.medicamentos) }
    var alergias by remember { mutableStateOf(idoso.alergias) }
    var salvando by remember { mutableStateOf(false) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_voltar),
                    contentDescription = "Voltar",
                    modifier = Modifier
                        .size(52.dp)
                        .clickable { if (!salvando) onVoltar() },
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Ficha de ${idoso.nome}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AzulPrincipal
                    )
                    Text(
                        text = "Informações clínicas e de segurança",
                        fontSize = 13.sp,
                        color = TextoSuave
                    )
                }
            }

            Text("Dados Pessoais e Contato", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AzulPrincipal)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BordaCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = idade,
                            onValueChange = { if (it.length <= 3 && it.all { c -> c.isDigit() }) idade = it },
                            label = { Text("Idade *") },
                            placeholder = { Text("Ex: 74") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = campoColors
                        )

                        OutlinedTextField(
                            value = tipoSanguineo,
                            onValueChange = { tipoSanguineo = it.uppercase() },
                            label = { Text("Tipo Sang. *") },
                            placeholder = { Text("Ex: O+") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = campoColors
                        )
                    }

                    OutlinedTextField(
                        value = telefone,
                        onValueChange = { telefone = it },
                        label = { Text("Telefone / Contato de Emergência *") },
                        placeholder = { Text("(11) 99999-9999") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = campoColors
                    )

                    OutlinedTextField(
                        value = endereco,
                        onValueChange = { endereco = it },
                        label = { Text("Endereço Residencial Completo *") },
                        placeholder = { Text("Rua, número, bairro e cidade") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = campoColors
                    )
                }
            }

            Text("Histórico Médico e Rotina", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AzulPrincipal)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BordaCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = condicoesMedicas,
                        onValueChange = { condicoesMedicas = it },
                        label = { Text("Condições Médicas / Doenças Crônicas") },
                        placeholder = { Text("Ex: Hipertensão, Diabetes, Alzheimer...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = campoColors
                    )

                    OutlinedTextField(
                        value = medicamentos,
                        onValueChange = { medicamentos = it },
                        label = { Text("Medicamentos de Uso Contínuo") },
                        placeholder = { Text("Ex: Losartana 50mg (manhã), AAS (almoço)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = campoColors
                    )

                    OutlinedTextField(
                        value = alergias,
                        onValueChange = { alergias = it },
                        label = { Text("Alergias (Remédios ou Alimentos)") },
                        placeholder = { Text("Ex: Dipirona, Penicilina ou Nenhuma") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = campoColors
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                enabled = !salvando,
                onClick = {
                    if (idade.isBlank() || tipoSanguineo.isBlank() || telefone.isBlank() || endereco.isBlank()) {
                        Toast.makeText(context, "Preencha todos os campos obrigatórios (*).", Toast.LENGTH_SHORT).show()
                    } else {
                        salvando = true
                        repositorio.atualizarFichaCompletaIdoso(
                            idosoId = idoso.id,
                            idade = idade,
                            tipoSanguineo = tipoSanguineo,
                            condicoesMedicas = condicoesMedicas,
                            alergias = alergias,
                            medicamentos = medicamentos,
                            endereco = endereco,
                            telefone = telefone,
                            onSuccess = {
                                salvando = false
                                Toast.makeText(context, "Ficha de ${idoso.nome} salva com sucesso!", Toast.LENGTH_SHORT).show()
                                onConcluido()
                            },
                            onError = { msg ->
                                salvando = false
                                Toast.makeText(context, "Erro ao salvar: $msg", Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeMarca)
            ) {
                if (salvando) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(26.dp))
                } else {
                    Text(
                        text = "Salvar Ficha Completa",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
