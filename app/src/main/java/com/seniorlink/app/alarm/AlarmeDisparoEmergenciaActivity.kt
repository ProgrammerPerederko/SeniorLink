package com.seniorlink.app.alarm

import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.data.EstadoEmergencia
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.location.enderecoDe
import com.seniorlink.app.model.SeniorLinkPrefs
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.screens.Mapa
import com.seniorlink.app.ui.theme.SeniorLinkTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

class AlarmeDisparoEmergenciaActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null
    private var autoCloseJob: Job? = null
    private var dbRef: DatabaseReference? = null
    private var firebaseListener: ValueEventListener? = null

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SeniorLinkPrefs.inicializar(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val idosoId = intent.getStringExtra("IDOSO_ID") ?: ""
        val nomeIdoso = intent.getStringExtra("NOME_IDOSO") ?: "Idoso"

        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(applicationContext, alarmUri)
            ringtone?.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (idosoId.isNotBlank()) {
            dbRef = FirebaseDatabase.getInstance().getReference("emergencias").child(idosoId).child("ativo")
            firebaseListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val ativo = snapshot.getValue(Boolean::class.java) == true
                    if (!ativo) {
                        pararAlarmeEFechar()
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            }
            dbRef?.addValueEventListener(firebaseListener!!)
        }

        autoCloseJob = lifecycleScope.launch {
            delay(1.minutes)
            pararAlarmeEFechar()
        }

        val repositorio = SeniorLinkRepository()
        setContent {
            SeniorLinkTheme {
                val estado by remember { repositorio.observarEmergencia(idosoId) }.collectAsState(EstadoEmergencia(nomeIdoso = nomeIdoso))
                val idoso by remember { repositorio.observarIdoso(idosoId) }.collectAsState(null)
                AlarmeEmergenciaConteudo(
                    nome = nomeIdoso.substringBefore(" "),
                    endereco = enderecoDe(estado.latitude, estado.longitude),
                    latitude = estado.latitude,
                    longitude = estado.longitude,
                    onAtender = {
                        // Avisa quem pediu ajuda e abre o painel; o alerta só termina em "Encerrar".
                        repositorio.atenderEmergencia(idosoId)
                        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        pararAlarmeEFechar()
                    },
                    onLigar = {
                        try { ringtone?.stop() } catch (_: Exception) { }
                        ligarPara(this, idoso?.telefone.orEmpty())
                    }
                )
            }
        }
    }

    private fun pararAlarmeEFechar() {
        autoCloseJob?.cancel()
        if (dbRef != null && firebaseListener != null) {
            dbRef?.removeEventListener(firebaseListener!!)
        }
        try {
            ringtone?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        finishAndRemoveTask()
    }

    override fun onDestroy() {
        autoCloseJob?.cancel()
        if (dbRef != null && firebaseListener != null) {
            dbRef?.removeEventListener(firebaseListener!!)
        }
        super.onDestroy()
        try {
            ringtone?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

@Composable
internal fun AlarmeEmergenciaConteudo(
    nome: String,
    endereco: String?,
    latitude: Double?,
    longitude: Double?,
    onAtender: () -> Unit,
    onLigar: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFB83232)).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(160.dp).clip(CircleShape).background(Color(0xFFC95454)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(122.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icone(R.drawable.il_siren, tamanho = 74.dp, cor = Color(0xFFB83232))
            }
        }
        Spacer(Modifier.height(20.dp))
        Titulo("$nome pediu ajuda", tamanho = 36.sp, cor = Color.White, alinhar = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Texto(
            endereco ?: if (latitude == null) "Localização a caminho" else "Veja o ponto no mapa",
            tamanho = 20.sp, cor = Color.White, alinhar = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (latitude != null && longitude != null) {
            Mapa(latitude, longitude, nome, false, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(20.dp)))
        }
        Spacer(Modifier.height(24.dp))
        Botao("Estou atendendo", onAtender, tipo = TipoBotao.SobreAlerta, icone = R.drawable.il_check, altura = 84.dp, tamanho = 23.sp)
        Spacer(Modifier.height(14.dp))
        Botao("Ligar para $nome", onLigar, tipo = TipoBotao.ContornoClaro, icone = R.drawable.il_phone, altura = 68.dp)
    }
}
