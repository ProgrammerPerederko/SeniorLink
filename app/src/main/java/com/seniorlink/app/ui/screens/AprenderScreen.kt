package com.seniorlink.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AzulEscuro = Color(0xFF123B63)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val Texto = Color(0xFF18334D)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// APRENDER
// ============================================================

@Composable
fun AprenderScreen(
    onVoltar: () -> Unit
) {

    var aberto by remember {
        mutableIntStateOf(-1)
    }

    val tutoriais = listOf(
        "Aumentar o tamanho das letras" to
                "Abra Configurações, procure por Tela e ajuste o tamanho da fonte.",

        "Fazer uma ligação" to
                "Abra o aplicativo Telefone, escolha um contato e toque no botão de ligar.",

        "Usar o Wi-Fi" to
                "Abra Configurações, entre em Wi-Fi e selecione uma rede conhecida.",

        "Enviar uma mensagem" to
                "Abra o aplicativo de mensagens, escolha um contato, escreva e toque em enviar."
    )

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
            titulo = "Aprender",
            subtitulo = "Aprenda a usar o celular passo a passo.",
            onVoltar = onVoltar
        )

        Spacer(Modifier.height(24.dp))

        tutoriais.forEachIndexed { index, tutorial ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        aberto =
                            if (aberto == index) {
                                -1
                            } else {
                                index
                            }
                    },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Branco
                )
            ) {

                Column(
                    modifier = Modifier.padding(18.dp)
                ) {

                    Text(
                        text = tutorial.first,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulEscuro
                    )

                    if (aberto == index) {

                        Spacer(Modifier.height(12.dp))

                        HorizontalDivider(
                            color = Borda
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = tutorial.second,
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = Texto
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                aberto = -1
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Fechar tutorial")
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(18.dp))

        RodapeTela()
    }
}
