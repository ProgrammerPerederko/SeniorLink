package com.seniorlink.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.R

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val Branco = Color.White
private val Texto = Color(0xFF18334D)
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// CABEÇALHO
// ============================================================

@Composable
internal fun CabecalhoTela(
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
                    cardFundo,
                    RoundedCornerShape(16.dp)
                )
                .clickable {
                    onVoltar()
                },
            contentAlignment = Alignment.Center
        ) {

            Image(
                painter = painterResource(
                    R.drawable.ic_voltar
                ),
                contentDescription = "Voltar",
                modifier = Modifier.size(28.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = titulo,
                fontSize = (28 * escala).sp,
                fontWeight = FontWeight.Bold,
                color = tituloCor
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = subtitulo,
                fontSize = (14 * escala).sp,
                lineHeight = (19 * escala).sp,
                color = subtituloCor
            )
        }
    }
}


// ============================================================
// CARD DE SEÇÃO
// ============================================================

@Composable
internal fun CardSecao(
    titulo: String,
    escala: Float = 1.0f,
    cardFundo: Color = Branco,
    tituloCor: Color = AzulEscuro,
    conteudo: @Composable () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardFundo
        )
    ) {

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                text = titulo,
                fontSize = (19 * escala).sp,
                fontWeight = FontWeight.Bold,
                color = tituloCor
            )

            conteudo()
        }
    }
}


// ============================================================
// INFORMAÇÃO
// ============================================================

@Composable
internal fun LinhaInformacao(
    titulo: String,
    valor: String
) {

    Column {

        Text(
            text = titulo,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextoSecundario
        )

        Spacer(Modifier.height(3.dp))

        Text(
            text = valor,
            fontSize = 16.sp,
            color = Texto
        )

        Spacer(Modifier.height(10.dp))
    }
}


// ============================================================
// FOOTER
// ============================================================

@Composable
internal fun RodapeTela(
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

        Spacer(Modifier.height(10.dp))

        Text(
            text = "SeniorLink",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = AzulPrincipal
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = "Cuidado, autonomia e conexão",
            fontSize = 11.sp,
            color = subtituloCor
        )

        Spacer(Modifier.height(10.dp))
    }
}
