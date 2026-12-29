// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fincalc.yrrc.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalResources

private const val REPO_URL = "https://github.com/Yago-Roberto/calculadora-financeira"

private data class Item(val nome: String, val detalhe: String, val licenca: Int)

@Composable
private fun componentes() = listOf(
    Item(stringResource(R.string.app_name), stringResource(R.string.credito_app), R.raw.licenca_apache2),
    Item("Kotlin, kotlinx.serialization", stringResource(R.string.credito_kotlin), R.raw.licenca_apache2),
    Item("AndroidX, Jetpack Compose", stringResource(R.string.credito_androidx), R.raw.licenca_apache2),
)

/** Sobre e, a partir dela, a lista de licenças. */
@Composable
fun AboutScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    var licencas by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(enabled = false) {}) {
        if (licencas) {
            BackHandler { licencas = false }
            Licenses(onBack = { licencas = false })
        } else {
            About(onBack = onClose, onLicenses = { licencas = true })
        }
    }
}

/** Página de informações do app, no estilo das telas "Sobre" da One UI. */
@Composable
private fun About(onBack: () -> Unit, onLicenses: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeDoTopo(R.drawable.ic_back, stringResource(R.string.voltar), onBack)
            Spacer(Modifier.weight(1f))
            IconeDoTopo(R.drawable.ic_info, stringResource(R.string.info_no_android)) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
        // o conteúdo ocupa a tela toda e, quando não cabe (paisagem), rola
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val baixa = maxHeight < 480.dp
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    Modifier.padding(top = if (baixa) 0.dp else 72.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.app_name), fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Light,
                        color = cs.onBackground, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 14.dp),
                    )
                    Text(stringResource(R.string.versao, version), fontSize = 16.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                Botao(stringResource(R.string.licencas), Modifier.padding(bottom = 28.dp), onLicenses)
            }
        }
    }
}

@Composable
private fun IconeDoTopo(icon: Int, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(28.dp))
    }
}

/** Botão em pílula das telas "Sobre" da One UI. */
@Composable
private fun Botao(texto: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.clip(RoundedCornerShape(30.dp)).background(cs.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick).height(54.dp).padding(horizontal = 30.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, fontSize = 15.sp, color = cs.onBackground)
    }
}

/** Licença do app e as dos componentes, com o texto completo ao tocar e, no fim, o caminho para o código. */
@Composable
private fun Licenses(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    val cs = MaterialTheme.colorScheme
    val cartao = if (cs.background.luminance() < 0.5f) Color(0xFF1C1C1C) else Color.White
    var aberto by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeDoTopo(R.drawable.ic_back, stringResource(R.string.voltar), onBack)
            Text(stringResource(R.string.licencas), Modifier.padding(start = 4.dp), fontSize = 19.sp, color = cs.onBackground)
        }
        val componentes = componentes()
        val estado = rememberLazyListState()
        // numa tela larga, linhas de ponta a ponta são difíceis de ler
        Box(Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) { ComDegrade(estado, alturaDaBase = 72.dp) {
            LazyColumn(
                Modifier.fillMaxSize(), estado,
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(componentes, key = { it.nome }) { c ->
                    val estaAberto = aberto == c.nome
                    val giro by animateFloatAsState(if (estaAberto) 180f else 0f, label = "seta")
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cartao)) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { aberto = if (estaAberto) "" else c.nome }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.nome, fontSize = 17.sp, color = cs.onBackground)
                                Text(c.detalhe, fontSize = 13.sp, lineHeight = 18.sp, color = cs.onSurfaceVariant)
                            }
                            Icon(
                                painterResource(R.drawable.ic_chevron),
                                contentDescription = stringResource(if (estaAberto) R.string.ocultar_licenca else R.string.ver_licenca),
                                tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp).rotate(giro),
                            )
                        }
                        if (estaAberto) LicenseText(c.licenca)
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                        Botao(stringResource(R.string.codigo_no_github)) { runCatching { uri.openUri(REPO_URL) } }
                    }
                }
            }
        } }
    }
}

@Composable
private fun LicenseText(res: Int) {
    val recursos = LocalResources.current
    val texto by produceState("", res) {
        value = withContext(Dispatchers.IO) { recursos.openRawResource(res).bufferedReader().use { it.readText() } }
    }
    Text(
        texto, Modifier.padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 11.sp, lineHeight = 15.sp, fontFamily = FontFamily.Monospace,
    )
}
