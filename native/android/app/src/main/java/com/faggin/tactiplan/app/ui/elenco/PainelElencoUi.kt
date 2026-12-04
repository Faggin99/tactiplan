package com.faggin.tactiplan.app.ui.elenco

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.faggin.tactiplan.app.dados.elenco.Disponibilidade
import com.faggin.tactiplan.app.dados.elenco.Setor
import com.faggin.tactiplan.app.dados.elenco.textoDisponibilidade
import com.faggin.tactiplan.app.dados.elenco.textoVolta
import com.faggin.tactiplan.app.design.TactiPlan
import com.faggin.tactiplan.app.design.linhasAcessiveis
import com.faggin.tactiplan.app.design.tabular
import com.faggin.tactiplan.app.ui.comum.Cartao
import com.faggin.tactiplan.app.ui.comum.RotuloSecao
import com.faggin.tactiplan.app.ui.comum.Tom
import com.faggin.tactiplan.app.ui.comum.coresDoTom
import com.faggin.tactiplan.app.ui.semana.Ima

// Elenco 1.1: FAIXA de disponibilidade na cor do clube (ímãs verde/âmbar/vermelho, como a Início do web),
// o cartão do DM (vermelho-claro, motivo e "volta ~30/12") subindo sobre ela, a CAMISA com o número na cor
// do clube e o chip do setor (GOL/DEF/MEI/ATA). Regras em dados/elenco/Disponibilidade.kt.
// Paridade: TactiPlan/Elenco/PainelElencoIOS.swift.

private val SOBRA = 48.dp

@Composable
fun FaixaDisponibilidade(d: Disponibilidade, abrir: (String) -> Unit) {
    val c = TactiPlan.cores
    val temDm = d.dm.isNotEmpty()
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().padding(bottom = if (temDm) SOBRA else 0.dp).background(c.faixa))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = if (temDm) 0.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().testTag("elenco:disponibilidade")
                .semantics(mergeDescendants = true) { contentDescription = textoDisponibilidade(d) },
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumeroSituacao(d.disponiveis, if (d.disponiveis == 1) "disponível" else "disponíveis", c.sinalVerde, Modifier.weight(1f))
                NumeroSituacao(d.transicao, "em transição", c.sinalAmbar, Modifier.weight(1f))
                NumeroSituacao(d.dm.size, "no DM", c.sinalVermelho, Modifier.weight(1f))
            }
            if (temDm) {
                val (fundo, tinta) = coresDoTom(Tom.ERRO)
                Cartao(Modifier.testTag("elenco:dm"), preenchimento = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(fundo), contentAlignment = Alignment.Center) {
                            Text("DM", style = TactiPlan.tipos.legenda11, fontWeight = FontWeight.Bold, color = tinta)
                        }
                        RotuloSecao("Departamento médico", Modifier.padding(start = 10.dp))
                    }
                    d.dm.forEachIndexed { i, n ->
                        if (i > 0) HorizontalDivider(color = c.borda)
                        val volta = textoVolta(n.lesao)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { abrir(n.atleta.id) }
                                .padding(vertical = 8.dp).semantics(mergeDescendants = true) {
                                    contentDescription = listOfNotNull(n.atleta.nome, n.lesao?.tipo, volta).joinToString(", ")
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(n.atleta.nome, style = TactiPlan.tipos.corpo15, fontWeight = FontWeight.SemiBold, color = c.tinta,
                                    maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis)
                                Text(n.lesao?.tipo?.takeIf { it.isNotBlank() } ?: "Lesionado", style = TactiPlan.tipos.corpo13, color = c.tinta2,
                                    maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis)
                            }
                            if (volta != null) Text(volta, style = TactiPlan.tipos.corpo13.tabular(), fontWeight = FontWeight.SemiBold, color = tinta,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(fundo).padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumeroSituacao(n: Int, rotulo: String, cor: Color, modifier: Modifier) {
    val c = TactiPlan.cores
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c.faixaControle).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ima(cor, 12.dp)
            Text("$n", style = TactiPlan.tipos.indicador, color = c.sobreFaixa, modifier = Modifier.padding(start = 8.dp))
        }
        Text(rotulo, style = TactiPlan.tipos.legenda11, color = c.sobreFaixa2, maxLines = linhasAcessiveis(1))
    }
}

/** Camisa com o número, na cor do clube (avatar do atleta sem foto). */
private val FORMA_CAMISA = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(w * 0.32f, h * 0.06f)
    quadraticBezierTo(w * 0.5f, h * 0.20f, w * 0.68f, h * 0.06f)
    lineTo(w * 0.98f, h * 0.22f)
    lineTo(w * 0.88f, h * 0.44f)
    lineTo(w * 0.78f, h * 0.40f)
    lineTo(w * 0.78f, h * 0.96f)
    lineTo(w * 0.22f, h * 0.96f)
    lineTo(w * 0.22f, h * 0.40f)
    lineTo(w * 0.12f, h * 0.44f)
    lineTo(w * 0.02f, h * 0.22f)
    close()
}

@Composable
fun CamisaNumero(numero: Int, tamanho: Dp = 40.dp) {
    val c = TactiPlan.cores
    Box(Modifier.size(tamanho).clip(FORMA_CAMISA).background(c.acao), contentAlignment = Alignment.Center) {
        Text("$numero", color = c.sobreAcao, fontWeight = FontWeight.Bold, fontSize = (tamanho.value * 0.32f).sp,
            modifier = Modifier.padding(top = tamanho * 0.12f), maxLines = 1)
    }
}

@Composable
fun coresDoSetor(s: Setor?): Pair<Color, Color> = when (s) {
    Setor.GOL -> coresDoTom(Tom.AVISO)
    Setor.DEF -> coresDoTom(Tom.INFO)
    Setor.MEI -> coresDoTom(Tom.OK)
    Setor.ATA -> coresDoTom(Tom.ERRO)
    null -> coresDoTom(Tom.NEUTRO)
}

/** Chip da posição colorido pelo setor ("ZAG · D"). */
@Composable
fun ChipPosicao(texto: String, setor: Setor?) {
    val (fundo, tinta) = coresDoSetor(setor)
    Text(texto, style = TactiPlan.tipos.legenda11, fontWeight = FontWeight.SemiBold, color = tinta, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(fundo).padding(horizontal = 6.dp, vertical = 2.dp))
}

/** Ponto da situação: verde disponível, âmbar transição, vermelho DM. */
@Composable
fun PontoSituacao(dm: Boolean, transicao: Boolean) {
    val c = TactiPlan.cores
    Box(Modifier.size(10.dp).clip(CircleShape).background(if (dm) c.sinalVermelho else if (transicao) c.sinalAmbar else c.sinalVerde))
}
