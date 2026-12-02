package com.seniorlink.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.model.SeniorLinkPrefs

private val AzulPrincipal = Color(0xFF1764A5)
private val AzulEscuro = Color(0xFF123B63)
private val AzulClaro = Color(0xFFEAF4FC)
private val Verde = Color(0xFF079B91)
private val Vermelho = Color(0xFFE94B4B)
private val Fundo = Color(0xFFF7F9FC)
private val Branco = Color.White
private val TextoSecundario = Color(0xFF66788A)
private val Borda = Color(0xFFE1E8EF)


// ============================================================
// CONFIGURAÇÕES (ACESSIBILIDADE E PREFERÊNCIAS DO IDOSO)
// ============================================================

@Composable
fun ConfiguracoesSeniorLinkScreen(
    onVoltar: () -> Unit,
    onPerfil: () -> Unit,
    onContatos: () -> Unit,
    onTreinamentoResponsavel: () -> Unit,
    onLogout: () -> Unit
) {
    val escala = SeniorLinkPrefs.escalaFonte
    val altoContraste = SeniorLinkPrefs.altoContraste

    val fundoAtual = if (altoContraste) Color.Black else Fundo
    val cardFundo = if (altoContraste) Color(0xFF1A1A1A) else Branco
    val tituloAtual = if (altoContraste) Color.Yellow else AzulEscuro
    val subtituloAtual = if (altoContraste) Color.White else TextoSecundario

    var notificacoes by remember {
        mutableStateOf(true)
    }

    var mostrarSobre by remember {
        mutableStateOf(false)
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fundoAtual)
            .verticalScroll(
                rememberScrollState()
            )
            .padding(
                horizontal = 22.dp,
                vertical = 24.dp
            )
    ) {

        CabecalhoManagement(
            titulo = "Configurações",
            subtitulo = "Personalize o SeniorLink.",
            onVoltar = onVoltar,
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual
        )


        Spacer(
            modifier = Modifier.height(22.dp)
        )


        // ====================================================
        // CONTA
        // ====================================================

        Text(
            text = "Minha conta",
            fontSize = (19 * escala).sp,
            fontWeight = FontWeight.Bold,
            color = tituloAtual
        )


        Spacer(
            modifier = Modifier.height(8.dp)
        )


        ManagementOption(
            titulo = "Meu perfil",
            subtitulo = "Dados médicos e informações pessoais",
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual
        ) {
            onPerfil()
        }


        ManagementOption(
            titulo = "Contatos de confiança",
            subtitulo = "Pessoas que podem ajudar",
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual
        ) {
            onContatos()
        }


        Spacer(
            modifier = Modifier.height(16.dp)
        )


        // ====================================================
        // ACESSIBILIDADE E TAMANHO DA FONTE
        // ====================================================

        Text(
            text = "Tamanho da letra e visualização",
            fontSize = (19 * escala).sp,
            fontWeight = FontWeight.Bold,
            color = tituloAtual
        )


        Spacer(
            modifier = Modifier.height(8.dp)
        )


        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cardFundo,
            border = BorderStroke(1.dp, Borda)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Tamanho do texto",
                    fontSize = (16 * escala).sp,
                    fontWeight = FontWeight.Bold,
                    color = tituloAtual
                )

                Text(
                    text = "Exemplo de como as letras ficam no aplicativo.",
                    fontSize = (14 * escala).sp,
                    color = subtituloAtual
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        1.0f to "Normal",
                        1.25f to "Grande",
                        1.45f to "Extra"
                    ).forEach { (valor, rotulo) ->
                        val selecionado = SeniorLinkPrefs.escalaFonte == valor
                        Button(
                            onClick = { SeniorLinkPrefs.escalaFonte = valor },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selecionado) Verde else AzulClaro
                            )
                        ) {
                            Text(
                                text = rotulo,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selecionado) Branco else AzulPrincipal
                            )
                        }
                    }
                }
            }
        }


        Spacer(
            modifier = Modifier.height(10.dp)
        )


        SwitchOption(
            titulo = "Modo alto contraste",
            subtitulo = "Fundo escuro com letras amarelas para facilitar a leitura",
            valor = SeniorLinkPrefs.altoContraste,
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual,
            onChange = {
                SeniorLinkPrefs.altoContraste = it
            }
        )


        SwitchOption(
            titulo = "Leitura em voz alta",
            subtitulo = "Falar os avisos e lembretes de remédios",
            valor = SeniorLinkPrefs.leituraVozAtiva,
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual,
            onChange = {
                SeniorLinkPrefs.leituraVozAtiva = it
            }
        )


        SwitchOption(
            titulo = "Notificações",
            subtitulo = "Receber alertas e lembretes",
            valor = notificacoes,
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual,
            onChange = {
                notificacoes = it
            }
        )


        Spacer(
            modifier = Modifier.height(16.dp)
        )


        // ====================================================
        // TREINAMENTO
        // ====================================================

        Text(
            text = "Ajuda",
            fontSize = (19 * escala).sp,
            fontWeight = FontWeight.Bold,
            color = tituloAtual
        )


        Spacer(
            modifier = Modifier.height(8.dp)
        )


        ManagementOption(
            titulo = "Treinamento do responsável",
            subtitulo = "Aprenda a acompanhar o idoso",
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual
        ) {
            onTreinamentoResponsavel()
        }


        ManagementOption(
            titulo = "Sobre o SeniorLink",
            subtitulo = "Informações sobre o aplicativo",
            escala = escala,
            cardFundo = cardFundo,
            tituloCor = tituloAtual,
            subtituloCor = subtituloAtual
        ) {
            mostrarSobre = true
        }


        Spacer(
            modifier = Modifier.height(22.dp)
        )


        // ====================================================
        // SAIR
        // ====================================================

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, Vermelho)
        ) {

            Text(
                text = "Sair da conta",
                color = Vermelho,
                fontSize = (16 * escala).sp,
                fontWeight = FontWeight.Bold
            )
        }


        Spacer(
            modifier = Modifier.height(22.dp)
        )

        RodapeManagement(subtituloCor = subtituloAtual)
    }


    // ========================================================
    // SOBRE
    // ========================================================

    if (mostrarSobre) {

        AlertDialog(
            onDismissRequest = {
                mostrarSobre = false
            },

            title = {
                Text(
                    text = "SeniorLink",
                    color = AzulPrincipal,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {
                Text(
                    text =
                        "Cuidado, autonomia e conexão.\n\n" +
                                "Aplicativo desenvolvido para " +
                                "auxiliar idosos e responsáveis " +
                                "no uso seguro do celular."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        mostrarSobre = false
                    }
                ) {

                    Text(
                        text = "Fechar",
                        color = AzulPrincipal
                    )
                }
            }
        )
    }
}
