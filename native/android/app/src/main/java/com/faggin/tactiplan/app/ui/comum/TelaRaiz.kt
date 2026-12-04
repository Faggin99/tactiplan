package com.faggin.tactiplan.app.ui.comum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import com.faggin.tactiplan.app.design.linhasAcessiveis
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.faggin.tactiplan.app.design.TactiPlan

/**
 * Esqueleto das telas: título 24/600 que recolhe ao rolar (MediumTopAppBar do Material 3) e conteúdo
 * que rola (padding 16, espaço 12). Com `aoVoltar`, a seta de voltar na barra (o gesto de voltar do
 * sistema é tratado pela casca). 1.1: `subtitulo` = a linha de contexto ("Uberlândia EC · Semana 49");
 * `comFaixa` = a barra e o `cabecalho` (largura total, antes do conteúdo) na cor do CLUBE (faixa do topo).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaRaiz(
    titulo: String,
    aoVoltar: (() -> Unit)? = null,
    acoes: @Composable RowScope.() -> Unit = {},
    pequena: Boolean = false,
    subtitulo: String? = null,
    comFaixa: Boolean = false,
    cabecalho: (@Composable ColumnScope.() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val c = TactiPlan.cores
    val comportamento = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val fundoBarra = if (comFaixa) c.faixa else c.fundo
    val tintaBarra = if (comFaixa) c.sobreFaixa else c.tinta
    val acaoBarra = if (comFaixa) c.sobreFaixa else c.acaoTinta
    val cores = TopAppBarDefaults.topAppBarColors(
        containerColor = fundoBarra, scrolledContainerColor = if (comFaixa) c.faixa else c.superficie,
        titleContentColor = tintaBarra, navigationIconContentColor = acaoBarra, actionIconContentColor = acaoBarra,
    )
    // Faixa na cor do clube por trás da barra de status: ícones claros ou escuros conforme a faixa;
    // ao sair da tela volta ao do tema.
    if (comFaixa) {
        val vista = androidx.compose.ui.platform.LocalView.current
        val iconesEscuros = c.sobreFaixa.luminance() < 0.5f
        androidx.compose.runtime.DisposableEffect(iconesEscuros, c.escuro) {
            val janela = (vista.context as? android.app.Activity)?.window
            val ctl = janela?.let { androidx.core.view.WindowCompat.getInsetsController(it, vista) }
            ctl?.isAppearanceLightStatusBars = iconesEscuros
            onDispose { ctl?.isAppearanceLightStatusBars = !c.escuro }
        }
    }
    val voltar: @Composable () -> Unit = {
        if (aoVoltar != null) IconButton(onClick = aoVoltar) { Icon(Icones.esquerda, contentDescription = "Voltar") }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(comportamento.nestedScrollConnection),
        containerColor = c.fundo,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            if (pequena) {
                TopAppBar(
                    title = { Text(titulo, style = TactiPlan.tipos.cabecalho17, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = voltar, actions = acoes, scrollBehavior = comportamento, colors = cores,
                )
            } else {
                MediumTopAppBar(
                    title = { Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = voltar, actions = acoes, scrollBehavior = comportamento, colors = cores,
                )
            }
        },
    ) { dentro ->
        Column(
            Modifier
                .padding(dentro)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            if (cabecalho != null || (comFaixa && subtitulo != null)) {
                Column(Modifier.fillMaxWidth()) {
                    if (subtitulo != null && comFaixa) {
                        Box(Modifier.fillMaxWidth().background(c.faixa).padding(horizontal = 16.dp).padding(bottom = 4.dp)) {
                            Text(subtitulo, style = TactiPlan.tipos.corpo13, color = c.sobreFaixa2,
                                maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis)
                        }
                    }
                    cabecalho?.invoke(this)
                }
            }
            Column(
                Modifier.padding(horizontal = 16.dp).padding(top = if (cabecalho != null) 12.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (subtitulo != null && !comFaixa) {
                    Text(subtitulo, style = TactiPlan.tipos.corpo13, color = c.tinta2,
                        maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp))
                }
                conteudo()
            }
        }
    }
}

@Composable
fun LinhaDeAcoes(conteudo: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = conteudo)
