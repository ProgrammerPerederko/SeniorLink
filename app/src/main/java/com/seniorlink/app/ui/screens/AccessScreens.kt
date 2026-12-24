package com.seniorlink.app.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.seniorlink.app.R
import com.seniorlink.app.auth.AuthViewModel
import com.seniorlink.app.data.CodigoAcesso
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.SeniorLinkRepository
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.data.mensagemDeErro
import com.seniorlink.app.ui.components.*
import com.seniorlink.app.ui.theme.Cores
import kotlinx.coroutines.launch

private const val WEB_CLIENT_ID = "214010694497-man1b5ob5lcnaj6oh1d121mkgip9p3rk.apps.googleusercontent.com"

// ============================================================
// ENTRADA
// ============================================================

@Composable
fun LoginSeniorLinkScreen(
    onEntrar: () -> Unit,
    onEntrarResponsavel: () -> Unit,
    onEntrarCuidador: () -> Unit,
    onCriarConta: () -> Unit
) {
    var tipoAcesso by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = tipoAcesso != null) { tipoAcesso = null }

    when (tipoAcesso) {
        null -> EscolherPerfil(onEscolher = { tipoAcesso = it }, onCriarConta = onCriarConta)
        Papel.IDOSO -> EntrarComCodigo(onVoltar = { tipoAcesso = null }, onEntrar = onEntrar)
        else -> EntrarComEmail(
            papel = tipoAcesso.orEmpty(),
            onVoltar = { tipoAcesso = null },
            onCriarConta = onCriarConta,
            onEntrar = if (tipoAcesso == Papel.CUIDADOR) onEntrarCuidador else onEntrarResponsavel
        )
    }
}

@Composable
internal fun EscolherPerfil(onEscolher: (String) -> Unit, onCriarConta: () -> Unit) {
    Tela {
        // A logo tem letras escuras, então fica sobre branco também no alto contraste.
        Box(
            Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(24.dp))
                .background(if (Cores.atual.altoContraste) androidx.compose.ui.graphics.Color.White else Cores.atual.fundo)
        ) {
            Image(painterResource(R.drawable.seniorlink_logo), "SeniorLink", Modifier.size(180.dp), contentScale = ContentScale.Fit)
        }
        Titulo("Como você vai usar o aplicativo?")
        Spacer(Modifier.height(18.dp))
        CartaoPerfil("Sou idoso", "Quero usar o SeniorLink", R.drawable.icon_idoso) { onEscolher(Papel.IDOSO) }
        CartaoPerfil("Sou responsável", "Quero acompanhar alguém", R.drawable.icon_responsavel) { onEscolher(Papel.RESPONSAVEL) }
        CartaoPerfil("Sou cuidador", "Cuido de uma pessoa idosa", R.drawable.icon_cuidador) { onEscolher(Papel.CUIDADOR) }
        Spacer(Modifier.height(8.dp))
        Botao("Criar uma conta", onCriarConta, tipo = TipoBotao.Secundario)
    }
}

@Composable
private fun CartaoPerfil(titulo: String, apoio: String, @DrawableRes imagem: Int, onClick: () -> Unit) {
    val c = Cores.atual
    val forma = RoundedCornerShape(22.dp)
    Row(
        Modifier.padding(bottom = 14.dp).fillMaxWidth().heightIn(min = 112.dp).clip(forma).background(c.superficie)
            .border(1.5.dp, c.linha, forma).clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // A imagem do cuidador tem margens laterais; cortar deixa as três do mesmo tamanho.
        Image(painterResource(imagem), null, Modifier.size(84.dp), contentScale = ContentScale.Crop)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Texto(titulo, tamanho = 23.sp, cor = c.titulo, negrito = true)
            Texto(apoio, tamanho = 17.sp, cor = c.textoSuave)
        }
        Icone(R.drawable.il_chevron_right)
    }
}

@Composable
private fun EntrarComCodigo(onVoltar: () -> Unit, onEntrar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    var codigo by rememberSaveable { mutableStateOf("") }
    var validando by remember { mutableStateOf(false) }

    CodigoDoIdosoConteudo(
        codigo = codigo,
        onCodigo = { codigo = it },
        validando = validando,
        onVoltar = onVoltar,
        onEntrar = {
            if (!CodigoAcesso.valido(codigo)) {
                Toast.makeText(context, "O código tem ${CodigoAcesso.TAMANHO} letras e números.", Toast.LENGTH_LONG).show()
            } else {
                validando = true
                escopo.launch {
                    runCatching {
                        repositorio.garantirSessaoDoAparelho()
                        repositorio.resgatarCodigo(codigo, Papel.IDOSO)
                    }.onSuccess { idoso ->
                        Sessao.salvarPapel(context, Papel.IDOSO)
                        Sessao.selecionarIdoso(context, idoso.id, idoso.nome)
                        onEntrar()
                    }.onFailure { Toast.makeText(context, mensagemDeErro(it), Toast.LENGTH_LONG).show() }
                    validando = false
                }
            }
        }
    )
}

@Composable
internal fun CodigoDoIdosoConteudo(
    codigo: String,
    onCodigo: (String) -> Unit,
    validando: Boolean,
    onVoltar: () -> Unit,
    onEntrar: () -> Unit
) {
    var ajuda by remember { mutableStateOf(false) }
    Tela("Digite o seu código", "São 8 letras e números que o seu responsável enviou.", onVoltar = onVoltar) {
        CampoCodigo(codigo, onCodigo, onEntrar)
        Spacer(Modifier.height(20.dp))
        Botao("Entrar", onEntrar, altura = 68.dp, carregando = validando)
        Spacer(Modifier.height(8.dp))
        Botao("Não tenho o código", { ajuda = true }, tipo = TipoBotao.SoTexto)
    }
    if (ajuda) {
        Painel("Como conseguir o código", { ajuda = false }) {
            Texto(
                "Peça ao seu responsável para abrir o SeniorLink no celular dele, tocar em Acessos e depois em " +
                    "\"Código para o celular\". Ele vai receber as 8 letras e números para você digitar aqui.",
                tamanho = 20.sp
            )
            Spacer(Modifier.height(20.dp))
            Botao("Entendi", { ajuda = false }, altura = 68.dp)
        }
    }
}

/** Oito casas grandes, uma por letra ou número, sobre um único campo de texto. */
@Composable
private fun CampoCodigo(codigo: String, onCodigo: (String) -> Unit, onPronto: () -> Unit) {
    val c = Cores.atual
    BasicTextField(
        value = TextFieldValue(codigo, TextRange(codigo.length)),
        onValueChange = { onCodigo(CodigoAcesso.normalizar(it.text).take(CodigoAcesso.TAMANHO)) },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Código de acesso" },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onPronto() }),
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(CodigoAcesso.TAMANHO) { i ->
                    if (i == CodigoAcesso.TAMANHO / 2) Spacer(Modifier.width(8.dp))
                    val atual = i == codigo.length
                    val forma = RoundedCornerShape(12.dp)
                    Box(
                        Modifier.weight(1f).height(66.dp).clip(forma).background(c.superficie)
                            .border(if (atual) 3.dp else 1.5.dp, if (atual) c.acao else c.bordaCampo, forma),
                        contentAlignment = Alignment.Center
                    ) { Texto(codigo.getOrNull(i)?.toString().orEmpty(), tamanho = 26.sp, cor = c.titulo, negrito = true, maxLinhas = 1) }
                }
            }
        }
    )
}

@Composable
private fun EntrarComEmail(
    papel: String,
    onVoltar: () -> Unit,
    onCriarConta: () -> Unit,
    onEntrar: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val carregando by authViewModel.isLoading.collectAsState()
    var email by rememberSaveable { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    AvisosDeConta(authViewModel)

    // Guarda o perfil escolhido para que o app reabra na área certa.
    val aoEntrar = {
        Sessao.salvarPapel(context, papel)
        onEntrar()
    }

    Tela(
        if (papel == Papel.CUIDADOR) "Acesso do cuidador" else "Acesso do responsável",
        "Entre com seus dados.", onVoltar = onVoltar
    ) {
        Campo("E-mail", email, { email = it }, exemplo = "seuemail@exemplo.com", teclado = KeyboardType.Email, maiusculas = KeyboardCapitalization.None)
        Campo("Senha", senha, { senha = it }, exemplo = "Digite sua senha", teclado = KeyboardType.Password, maiusculas = KeyboardCapitalization.None, acaoTeclado = ImeAction.Done, senha = true)
        Botao("Entrar", {
            if (email.isBlank() || senha.isBlank()) {
                Toast.makeText(context, "Preencha o e-mail e a senha.", Toast.LENGTH_LONG).show()
            } else authViewModel.login(email.trim(), senha, aoEntrar)
        }, carregando = carregando)
        Spacer(Modifier.height(4.dp))
        Botao("Esqueci minha senha", {
            if (email.isBlank()) {
                Toast.makeText(context, "Digite seu e-mail acima para recuperar a senha.", Toast.LENGTH_LONG).show()
            } else authViewModel.recuperarSenha(email.trim()) { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        }, tipo = TipoBotao.SoTexto, tamanho = 18.sp)
        Ou()
        Botao("Entrar com o Google", { escopo.launch { iniciarFluxoGoogle(context, authViewModel, aoEntrar) } }, tipo = TipoBotao.Secundario, habilitado = !carregando)
        Spacer(Modifier.height(16.dp))
        Botao("Criar uma conta", onCriarConta, tipo = TipoBotao.SoTexto)
    }
}

@Composable
private fun AvisosDeConta(authViewModel: AuthViewModel) {
    val context = LocalContext.current
    val mensagem by authViewModel.authMessage.collectAsState()
    LaunchedEffect(mensagem) {
        mensagem?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            authViewModel.limparMensagem()
        }
    }
}

@Composable
private fun Ou() {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = Cores.atual.linha)
        Texto("ou", Modifier.padding(horizontal = 14.dp), tamanho = 17.sp, cor = Cores.atual.textoSuave)
        HorizontalDivider(Modifier.weight(1f), color = Cores.atual.linha)
    }
}

// ============================================================
// CADASTRO
// ============================================================

@Composable
fun CadastroSeniorLinkScreen(
    onVoltar: () -> Unit,
    onEntrarIdoso: () -> Unit,
    onEntrarResponsavel: () -> Unit,
    onEntrarCuidador: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val repositorio = remember { SeniorLinkRepository() }
    val carregando by authViewModel.isLoading.collectAsState()
    var papel by rememberSaveable { mutableStateOf(Papel.IDOSO) }
    var nome by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var salvandoIdoso by remember { mutableStateOf(false) }
    var codigoGerado by remember { mutableStateOf<String?>(null) }
    AvisosDeConta(authViewModel)

    val rotulos = listOf(Papel.IDOSO to "Idoso", Papel.RESPONSAVEL to "Responsável", Papel.CUIDADOR to "Cuidador")
    val aoCadastrar = {
        Sessao.salvarPapel(context, papel)
        if (papel == Papel.CUIDADOR) onEntrarCuidador() else onEntrarResponsavel()
    }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    fun cadastrarIdoso() {
        salvandoIdoso = true
        escopo.launch {
            runCatching {
                repositorio.garantirSessaoDoAparelho()
                val idoso = repositorio.criarIdoso(nome, Papel.IDOSO)
                Sessao.salvarPapel(context, Papel.IDOSO)
                Sessao.selecionarIdoso(context, idoso.id, idoso.nome)
                repositorio.gerarCodigo(idoso.id, Papel.RESPONSAVEL)
            }.onSuccess { codigoGerado = it }
                .onFailure {
                    avisar(mensagemDeErro(it))
                    // Se o cadastro foi criado mas o código falhou, segue para o app.
                    if (Sessao.idosoId(context).isNotBlank()) onEntrarIdoso()
                }
            salvandoIdoso = false
        }
    }

    Tela("Criar conta", onVoltar = onVoltar) {
        Texto("Eu sou", tamanho = 17.sp, cor = Cores.atual.titulo, negrito = true)
        Spacer(Modifier.height(6.dp))
        Opcoes(rotulos.map { it.second }, rotulos.first { it.first == papel }.second, { r -> papel = rotulos.first { it.second == r }.first })
        Campo(
            if (papel == Papel.IDOSO) "Seu nome" else "Nome completo", nome, { nome = it }, exemplo = "Digite seu nome",
            maiusculas = KeyboardCapitalization.Words, acaoTeclado = if (papel == Papel.IDOSO) ImeAction.Done else ImeAction.Next
        )
        if (papel == Papel.IDOSO) {
            Aviso("Você não precisa de e-mail nem de senha. No fim, aparece um código para passar a quem cuida de você.")
            Botao("Criar conta", { if (nome.isBlank()) avisar("Digite seu nome.") else cadastrarIdoso() }, altura = 68.dp, carregando = salvandoIdoso)
        } else {
            Campo("E-mail", email, { email = it }, exemplo = "seuemail@exemplo.com", teclado = KeyboardType.Email, maiusculas = KeyboardCapitalization.None)
            Campo("Senha", senha, { senha = it }, exemplo = "Mínimo de 6 caracteres", teclado = KeyboardType.Password, maiusculas = KeyboardCapitalization.None, senha = true)
            Campo("Confirmar senha", confirmar, { confirmar = it }, exemplo = "Digite a senha novamente", teclado = KeyboardType.Password, maiusculas = KeyboardCapitalization.None, acaoTeclado = ImeAction.Done, senha = true)
            Botao("Criar conta", {
                when {
                    nome.isBlank() -> avisar("Digite seu nome.")
                    email.isBlank() -> avisar("Digite seu e-mail.")
                    senha.length < 6 -> avisar("A senha precisa ter pelo menos 6 caracteres.")
                    senha != confirmar -> avisar("As senhas não são iguais.")
                    else -> authViewModel.cadastrar(nome.trim(), email.trim(), senha, aoCadastrar)
                }
            }, carregando = carregando)
            Ou()
            Botao("Cadastrar com o Google", { escopo.launch { iniciarFluxoGoogle(context, authViewModel, aoCadastrar) } }, tipo = TipoBotao.Secundario, habilitado = !carregando)
        }
    }

    codigoGerado?.let {
        PainelCodigo(
            titulo = "Cadastro feito",
            instrucao = "Passe este código para a pessoa que vai cuidar de você. Ela digita no SeniorLink dela, em \"Adicionar idoso\".",
            codigo = it,
            onFechar = {
                codigoGerado = null
                onEntrarIdoso()
            }
        )
    }
}

// ============================================================
// CÓDIGO GERADO
// ============================================================

@Composable
internal fun PainelCodigo(titulo: String, instrucao: String, codigo: String, onFechar: () -> Unit) {
    val context = LocalContext.current
    val formatado = CodigoAcesso.formatar(codigo)
    Painel(titulo, onFechar) {
        Texto(instrucao, tamanho = 19.sp)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Cores.atual.menta).padding(vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) { Texto(formatado, tamanho = 40.sp, cor = Cores.atual.titulo, negrito = true, alinhar = TextAlign.Center) }
        Spacer(Modifier.height(10.dp))
        Texto("Vale por 48 horas e só uma vez.", Modifier.fillMaxWidth(), cor = Cores.atual.textoSuave, alinhar = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Botao("Enviar código", {
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_TEXT, "Seu código de acesso ao SeniorLink: $formatado")
            context.startActivity(android.content.Intent.createChooser(intent, "Enviar código"))
        }, icone = R.drawable.il_share_2)
        Spacer(Modifier.height(12.dp))
        Botao("Copiar", {
            val area = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            area.setPrimaryClip(android.content.ClipData.newPlainText("Código SeniorLink", formatado))
            Toast.makeText(context, "Código copiado.", Toast.LENGTH_SHORT).show()
        }, tipo = TipoBotao.Secundario, icone = R.drawable.il_copy)
        Botao("Concluir", onFechar, tipo = TipoBotao.SoTexto)
    }
}

// ============================================================
// LOGIN COM GOOGLE
// ============================================================

private suspend fun iniciarFluxoGoogle(
    context: Context,
    authViewModel: AuthViewModel,
    onSuccess: () -> Unit
) {
    try {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val result = credentialManager.getCredential(context, request)
        val credential = result.credential

        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            authViewModel.loginComGoogle(googleIdTokenCredential.idToken, onSuccess)
        } else {
            Toast.makeText(context, "Credencial do Google inválida.", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        if (e.javaClass.simpleName != "GetCredentialCancellationException") {
            Toast.makeText(context, "Erro no Google: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}