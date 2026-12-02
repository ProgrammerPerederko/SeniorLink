package com.seniorlink.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val AzulClaro = Color(0xFFEAF4FC)
private val Verde = Color(0xFF079B91)
private val Branco = Color.White
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// CABEÇALHO
// ============================================================

@Composable
internal fun CabecalhoManagement(
    titulo: String,
    subtitulo: String,
    onVoltar: () -> Unit,
    escala: Float = 1.0f,
    cardFundo: Color = Branco,
    tituloCor: Color = AzulEscuro,
    subtituloCor: Color = TextoSecundario
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = cardFundo,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable {
                    onVoltar()
                },
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "‹",
                fontSize = 34.sp,
                color = AzulPrincipal
            )
        }


        Spacer(
            modifier = Modifier.width(14.dp)
        )


        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = titulo,
                fontSize = (28 * escala).sp,
                fontWeight = FontWeight.Bold,
                color = tituloCor
            )

            Spacer(
                modifier = Modifier.height(3.dp)
            )

            Text(
                text = subtitulo,
                fontSize = (14 * escala).sp,
                color = subtituloCor
            )
        }
    }
}


// ============================================================
// OPÇÃO
// ============================================================

@Composable
internal fun ManagementOption(
    titulo: String,
    subtitulo: String,
    escala: Float = 1.0f,
    cardFundo: Color = Branco,
    tituloCor: Color = AzulEscuro,
    subtituloCor: Color = TextoSecundario,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                vertical = 5.dp
            )
            .background(
                color = cardFundo,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable {
                onClick()
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = AzulClaro,
                    shape = RoundedCornerShape(15.dp)
                ),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "›",
                fontSize = 30.sp,
                color = AzulPrincipal
            )
        }


        Spacer(
            modifier = Modifier.width(14.dp)
        )


        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = titulo,
                fontSize = (16 * escala).sp,
                fontWeight = FontWeight.Bold,
                color = tituloCor
            )

            Spacer(
                modifier = Modifier.height(2.dp)
            )

            Text(
                text = subtitulo,
                fontSize = (12 * escala).sp,
                color = subtituloCor
            )
        }


        Text(
            text = "›",
            fontSize = 30.sp,
            color = AzulPrincipal
        )
    }
}


// ============================================================
// SWITCH
// ============================================================

@Composable
internal fun SwitchOption(
    titulo: String,
    subtitulo: String,
    valor: Boolean,
    escala: Float = 1.0f,
    cardFundo: Color = Branco,
    tituloCor: Color = AzulEscuro,
    subtituloCor: Color = TextoSecundario,
    onChange: (Boolean) -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = cardFundo,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = titulo,
                fontSize = (16 * escala).sp,
                fontWeight = FontWeight.Bold,
                color = tituloCor
            )

            Spacer(
                modifier = Modifier.height(2.dp)
            )

            Text(
                text = subtitulo,
                fontSize = (12 * escala).sp,
                color = subtituloCor
            )
        }


        Switch(
            checked = valor,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Branco,
                checkedTrackColor = Verde
            )
        )
    }


    Spacer(
        modifier = Modifier.height(7.dp)
    )
}


// ============================================================
// RODAPÉ
// ============================================================

@Composable
internal fun RodapeManagement(
    subtituloCor: Color = TextoSecundario
) {

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        HorizontalDivider(
            color = Borda,
            thickness = 1.dp
        )

        Spacer(
            modifier = Modifier.height(10.dp)
        )

        Text(
            text = "SeniorLink",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = AzulPrincipal
        )

        Spacer(
            modifier = Modifier.height(2.dp)
        )

        Text(
            text = "Cuidado, autonomia e conexão",
            fontSize = 11.sp,
            color = subtituloCor
        )

        Spacer(
            modifier = Modifier.height(10.dp)
        )
    }
}
