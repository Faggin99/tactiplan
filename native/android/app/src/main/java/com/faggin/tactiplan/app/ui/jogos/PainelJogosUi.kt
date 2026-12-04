package com.faggin.tactiplan.app.ui.jogos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.faggin.tactiplan.app.dados.coresDoClube
import com.faggin.tactiplan.app.dados.jogo.Campanha
import com.faggin.tactiplan.app.dados.jogo.DiaDoJogo
import com.faggin.tactiplan.app.dados.jogo.JogoDaLista
import com.faggin.tactiplan.app.dados.jogo.Resultado
import com.faggin.tactiplan.app.dados.jogo.resultadoDo
import com.faggin.tactiplan.app.dados.jogo.resumoCampanha
import com.faggin.tactiplan.app.dados.jogo.rotuloLocal
import com.faggin.tactiplan.app.dados.jogo.rotuloSequencia
import com.faggin.tactiplan.app.dados.jogo.textoAnalise
import com.faggin.tactiplan.app.dados.jogo.textoFaltam
import com.faggin.tactiplan.app.dados.jogo.textoSaldo
import com.faggin.tactiplan.app.dados.logoDoClube
import com.faggin.tactiplan.app.dados.treino.rotuloDiaCurto
import com.faggin.tactiplan.app.design.TactiPlan
import com.faggin.tactiplan.app.design.cor
import com.faggin.tactiplan.app.design.linhasAcessiveis
import com.faggin.tactiplan.app.design.tabular
import com.faggin.tactiplan.app.ui.casca.AmbienteClube
import com.faggin.tactiplan.app.ui.comum.CartaoSecao
import com.faggin.tactiplan.app.ui.comum.Icones
import com.faggin.tactiplan.app.ui.comum.LogoClube
import com.faggin.tactiplan.app.ui.comum.Pastilha
import com.faggin.tactiplan.app.ui.comum.Tom

// Jogos 1.1: FAIXA da campanha na cor do clube (aproveitamento, V/E/D, gols, sequência dos últimos 5),
// cartão "Próximo jogo" (escudos, horário, local, apresentação, análise, convocação) e resultados como
// PLACAR (os dois escudos, mandante em cima, placar tabular e o fio na cor do resultado). Regras em
// dados/jogo/Campanha.kt. Paridade: TactiPlan/Jogos/PainelJogosIOS.swift.

private val SOBRA = 56.dp

@Composable
fun corDoResultado(r: Resultado): Color {
    val c = TactiPlan.cores
    return when (r) {
        Resultado.VITORIA -> c.sinalVerde
        Resultado.EMPATE -> c.sinalNeutro
        Resultado.DERROTA -> c.sinalVermelho
    }
}

/** Faixa da campanha; `sobre` = o cartão que sobe sobre ela (Próximo jogo). */
@Composable
fun FaixaCampanha(c0: Campanha?, carregando: Boolean, sobre: (@Composable () -> Unit)?) {
    val c = TactiPlan.cores
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().padding(bottom = if (sobre != null) SOBRA else 0.dp).background(c.faixa))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = if (sobre != null) 0.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (carregando || c0 == null) {
                Box(Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(14.dp)).background(c.faixaControle))
            } else if (c0.jogos == 0) {
                Text("Nenhum jogo realizado no período", style = TactiPlan.tipos.corpo15, color = c.sobreFaixa2,
                    modifier = Modifier.padding(vertical = 8.dp).testTag("jogos:campanha"))
            } else {
                Row(Modifier.fillMaxWidth().testTag("jogos:campanha")
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Aproveitamento ${c0.aproveitamento} por cento. ${c0.jogos} jogos: ${c0.vitorias} vitórias, " +
                            "${c0.empates} empates, ${c0.derrotas} derrotas. ${c0.golsPro} gols pró, ${c0.golsContra} contra, saldo ${c0.saldo}. " +
                            rotuloSequencia(c0.sequencia)
                    },
                    verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("Aproveitamento", style = TactiPlan.tipos.legenda11, color = c.sobreFaixa2)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${c0.aproveitamento}", style = TactiPlan.tipos.titulo32.tabular().copy(fontSize = 40.sp), color = c.sobreFaixa)
                            Text("%", style = TactiPlan.tipos.titulo20, color = c.sobreFaixa2, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
                        }
                        Text(resumoCampanha(c0), style = TactiPlan.tipos.corpo13.tabular(), fontWeight = FontWeight.SemiBold, color = c.sobreFaixa)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            NumeroFaixa("Pró", "${c0.golsPro}")
                            NumeroFaixa("Contra", "${c0.golsContra}")
                            NumeroFaixa("Saldo", textoSaldo(c0.saldo))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            c0.sequencia.forEach { r -> BolinhaResultado(r) }
                        }
                    }
                }
            }
            sobre?.invoke()
        }
    }
}

@Composable
private fun NumeroFaixa(rotulo: String, valor: String) {
    val c = TactiPlan.cores
    Column(horizontalAlignment = Alignment.End) {
        Text(valor, style = TactiPlan.tipos.cabecalho17.tabular(), color = c.sobreFaixa)
        Text(rotulo, style = TactiPlan.tipos.legenda11, color = c.sobreFaixa2)
    }
}

/** Bolinha da sequência (V/E/D na cor do resultado, com a letra). */
@Composable
fun BolinhaResultado(r: Resultado, tamanho: Dp = 22.dp) {
    Box(Modifier.size(tamanho).clip(CircleShape).background(corDoResultado(r)), contentAlignment = Alignment.Center) {
        Text(r.letra, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (tamanho.value * 0.48f).sp, maxLines = 1)
    }
}

/** Os dois escudos do jogo da lista (mandante primeiro). Sem imagem do adversário: a sigla numa placa. */
@Composable
fun EscudoDoTime(amb: AmbienteClube, nosso: Boolean, adversario: String?, tamanho: Dp) {
    val c = TactiPlan.cores
    val ctx = amb.contexto
    if (nosso) {
        val cores = coresDoClube(ctx.clube?.personalizacao, c.escuro)
        LogoClube(logoDoClube(ctx.clube?.personalizacao, c.escuro), ctx.nome, cores.acao.cor, cores.sobreAcao.cor, tamanho)
    } else {
        LogoClube(null, adversario?.trim().orEmpty().ifEmpty { "Adversário" }, c.sinalNeutro, Color.White, tamanho)
    }
}

/** Cartão do próximo jogo (sobe sobre a faixa da campanha). */
@Composable
fun CartaoProximoJogo(
    amb: AmbienteClube,
    j: JogoDaLista,
    dia: DiaDoJogo?,
    campeonato: String?,
    hoje: String,
    analise: Int?,
    abrir: () -> Unit,
    convocacao: (() -> Unit)?,
    exportando: Boolean,
) {
    val c = TactiPlan.cores
    val adv = j.adversario?.takeIf { it.isNotBlank() } ?: "Adversário"
    val foraDeCasa = j.local == "away"
    CartaoSecao("Próximo jogo", Modifier.testTag("jogos:proximo"), icone = Icones.trofeu, acao = "Abrir" to abrir) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = abrir).padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TimeColuna(amb, nosso = !foraDeCasa, adv, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("×", style = TactiPlan.tipos.titulo20, color = c.tinta3)
                dia?.horario?.takeIf { it.length >= 4 }?.let { h ->
                    Text(h.take(5).replace(":", "h"), style = TactiPlan.tipos.corpo15.tabular(), fontWeight = FontWeight.SemiBold, color = c.tinta)
                }
            }
            TimeColuna(amb, nosso = foraDeCasa, adv, Modifier.weight(1f))
        }
        val linha1 = listOfNotNull(rotuloDiaCurto(j.data), rotuloLocal(j.local), campeonato).joinToString(" · ")
        Text(linha1, style = TactiPlan.tipos.corpo13, color = c.tinta2, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        val linha2 = listOfNotNull(dia?.localDoJogo?.takeIf { it.isNotBlank() },
            dia?.apresentacao?.takeIf { it.isNotBlank() }?.let { "apresentação ${it.take(5).replace(":", "h")}" }).joinToString(" · ")
        if (linha2.isNotEmpty()) Text(linha2, style = TactiPlan.tipos.corpo13, color = c.tinta2, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
            Pastilha(textoFaltam(j.data, hoje), Tom.INFO)
        }
        if (analise != null || convocacao != null) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (analise != null) {
                    Icon(Icones.prancheta, null, tint = if (analise > 0) c.acaoTinta else c.tinta3, modifier = Modifier.size(16.dp))
                    Text(textoAnalise(analise), style = TactiPlan.tipos.corpo13, color = c.tinta2, maxLines = linhasAcessiveis(2),
                        modifier = Modifier.weight(1f).padding(start = 6.dp).testTag("jogos:proximo:analise"))
                } else Spacer(Modifier.weight(1f))
                if (convocacao != null) {
                    Row(
                        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = !exportando, role = Role.Button, onClick = convocacao)
                            .padding(horizontal = 8.dp).testTag("jogos:proximo:convocacao"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (exportando) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = c.acaoTinta)
                        else Icon(Icones.documento, null, tint = c.acaoTinta, modifier = Modifier.size(16.dp))
                        Text("Convocação (PDF)", style = TactiPlan.tipos.corpo13, fontWeight = FontWeight.SemiBold, color = c.acaoTinta,
                            modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeColuna(amb: AmbienteClube, nosso: Boolean, adversario: String, modifier: Modifier) {
    val c = TactiPlan.cores
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        EscudoDoTime(amb, nosso, adversario, 48.dp)
        Text(if (nosso) amb.contexto.nome else adversario, style = TactiPlan.tipos.corpo13, fontWeight = FontWeight.SemiBold, color = c.tinta,
            textAlign = TextAlign.Center, maxLines = linhasAcessiveis(2), overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Resultado como placar: fio na cor do resultado, mandante em cima, placar tabular, chips embaixo. */
@Composable
fun LinhaResultado(amb: AmbienteClube, j: JogoDaLista, campeonato: String?, aoTocar: () -> Unit) {
    val c = TactiPlan.cores
    val r = resultadoDo(j.golsFeitos, j.golsSofridos)
    val adv = j.adversario?.takeIf { it.isNotBlank() } ?: "Adversário"
    val fora = j.local == "away"
    val linhas = if (fora) listOf(Triple(false, adv, j.golsSofridos), Triple(true, amb.contexto.nome, j.golsFeitos))
    else listOf(Triple(true, amb.contexto.nome, j.golsFeitos), Triple(false, adv, j.golsSofridos))
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 76.dp).clickable(role = Role.Button, onClick = aoTocar)
            .padding(vertical = 10.dp).testTag(TAG_JOGO + j.sessaoId)
            .semantics(mergeDescendants = true) {
                contentDescription = "${rotuloResultado(r)}. ${linhas[0].second} ${linhas[0].third}, ${linhas[1].second} ${linhas[1].third}. " +
                    listOfNotNull(rotuloDiaCurto(j.data), rotuloLocal(j.local), campeonato).joinToString(", ")
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().clip(CircleShape).background(corDoResultado(r)))
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            linhas.forEach { (nosso, nome, gols) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EscudoDoTime(amb, nosso, adv, 22.dp)
                    Text(nome, style = TactiPlan.tipos.corpo15, fontWeight = if (nosso) FontWeight.SemiBold else FontWeight.Normal, color = c.tinta,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    val outro = if (nosso) j.golsSofridos else j.golsFeitos
                    Text("$gols", style = TactiPlan.tipos.placar, color = if (gols >= outro) c.tinta else c.tinta3,
                        modifier = Modifier.padding(start = 8.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(listOfNotNull(rotuloDiaCurto(j.data), rotuloLocal(j.local)).joinToString(" · "),
                    style = TactiPlan.tipos.corpo13.copy(fontSize = 12.sp), color = c.tinta2, maxLines = 1)
                campeonato?.let { Pastilha(it, Tom.NEUTRO) }
            }
        }
    }
}

/** Linha dos outros próximos jogos: data em bloco, "vs Adversário", detalhe. */
@Composable
fun LinhaProximo(amb: AmbienteClube, j: JogoDaLista, campeonato: String?, aoTocar: () -> Unit) {
    val c = TactiPlan.cores
    val adv = j.adversario?.takeIf { it.isNotBlank() } ?: "Adversário"
    val (sigla, num) = com.faggin.tactiplan.app.dados.treino.siglaEDia(j.data)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = aoTocar).padding(vertical = 8.dp)
            .testTag(TAG_JOGO + j.sessaoId).semantics(mergeDescendants = true) {
                contentDescription = "Contra $adv. " + listOfNotNull(rotuloDiaCurto(j.data), rotuloLocal(j.local), campeonato).joinToString(", ")
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(44.dp).clip(RoundedCornerShape(10.dp)).background(c.fundo).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(sigla, style = TactiPlan.tipos.legenda11, fontWeight = FontWeight.SemiBold, color = c.tinta2)
            Text(num, style = TactiPlan.tipos.cabecalho17.tabular(), color = c.tinta)
        }
        Box(Modifier.padding(start = 12.dp)) { EscudoDoTime(amb, false, adv, 28.dp) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("vs $adv", style = TactiPlan.tipos.corpo15, fontWeight = FontWeight.SemiBold, color = c.tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(rotuloLocal(j.local), campeonato, j.rodada?.takeIf { it.isNotEmpty() }?.let { "Rodada $it" }).joinToString(" · "),
                style = TactiPlan.tipos.corpo13, color = c.tinta2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icones.direita, null, Modifier.size(18.dp), tint = c.tinta3)
    }
}

/** Esqueleto do miolo dos jogos. */
@Composable
fun EsqueletoJogos() {
    val c = TactiPlan.cores
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics { contentDescription = "Carregando os jogos" }) {
        repeat(4) { Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(14.dp)).background(c.skeleton)) }
    }
}
