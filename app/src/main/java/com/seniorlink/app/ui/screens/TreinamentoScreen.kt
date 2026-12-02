package com.seniorlink.app.ui.screens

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulClaro = Color(0xFFEAF4FC)
private val VerdeClaro = Color(0xFFE8F7F5)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val Texto = Color(0xFF18334D)


// ============================================================
// TREINAMENTO DO RESPONSÁVEL
// ============================================================

@Composable
fun TreinamentoResponsavelScreen(
    onVoltar: () -> Unit
) {

    val passos = listOf(

        "Cadastre o idoso e revise seus dados importantes.",

        "Confirme quem são os contatos de confiança.",

        "Verifique se a localização e as permissões estão ativas.",

        "Ensine o idoso a utilizar os lembretes e o botão de emergência.",

        "Em caso de problema, verifique primeiro permissões e conexão."
    )


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fundo)
            .verticalScroll(
                rememberScrollState()
            )
            .padding(
                horizontal = 22.dp,
                vertical = 24.dp
            )
    ) {

        CabecalhoManagement(
            titulo = "Treinamento",
            subtitulo =
                "Orientações para o responsável.",
            onVoltar = onVoltar
        )


        Spacer(
            modifier = Modifier.height(22.dp)
        )


        Text(
            text =
                "Siga estas orientações para acompanhar " +
                        "o idoso com segurança.",
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = Texto
        )


        Spacer(
            modifier = Modifier.height(18.dp)
        )


        passos.forEachIndexed { index, passo ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        bottom = 10.dp
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Branco
                )
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = AzulClaro,
                                shape =
                                    RoundedCornerShape(
                                        16.dp
                                    )
                            ),
                        contentAlignment =
                            Alignment.Center
                    ) {

                        Text(
                            text = "${index + 1}",
                            fontSize = 20.sp,
                            fontWeight =
                                FontWeight.Bold,
                            color = AzulPrincipal
                        )
                    }


                    Spacer(
                        modifier = Modifier.width(14.dp)
                    )


                    Text(
                        text = passo,
                        modifier = Modifier.weight(1f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = Texto
                    )
                }
            }
        }


        Spacer(
            modifier = Modifier.height(10.dp)
        )


        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = VerdeClaro
            )
        ) {

            Text(
                text =
                    "O treinamento será ampliado conforme " +
                            "as funcionalidades do SeniorLink forem " +
                            "conectadas ao banco e aos serviços reais.",
                modifier = Modifier.padding(18.dp),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Texto
            )
        }


        Spacer(
            modifier = Modifier.height(22.dp)
        )

        RodapeManagement()
    }
}
