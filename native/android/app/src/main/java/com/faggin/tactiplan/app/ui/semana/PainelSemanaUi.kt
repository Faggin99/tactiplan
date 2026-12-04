package com.faggin.tactiplan.app.ui.semana

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.faggin.tactiplan.app.dados.contagem
import com.faggin.tactiplan.app.dados.logoDoClube
import com.faggin.tactiplan.app.dados.urlDoServidor
import com.faggin.tactiplan.app.dados.treino.AtividadeDoDia
import com.faggin.tactiplan.app.dados.treino.ColunaQuadro
import com.faggin.tactiplan.app.dados.treino.Dia
import com.faggin.tactiplan.app.dados.treino.IndicadoresSemana
import com.faggin.tactiplan.app.dados.treino.SemanaISO
import com.faggin.tactiplan.app.dados.treino.TemaDoMes
import com.faggin.tactiplan.app.dados.treino.TipoDia
import com.faggin.tactiplan.app.dados.treino.atividadesDoDia
import com.faggin.tactiplan.app.dados.treino.listaPeriodos
import com.faggin.tactiplan.app.dados.treino.cabecalhoHoje
import com.faggin.tactiplan.app.dados.treino.chipsDoDia
import com.faggin.tactiplan.app.dados.treino.detalheDaLinha
import com.faggin.tactiplan.app.dados.treino.fraseDoJogo
import com.faggin.tactiplan.app.dados.treino.pilarDe
import com.faggin.tactiplan.app.dados.treino.rotuloColunaQuadro
import com.faggin.tactiplan.app.dados.treino.rotuloDiaMinusculo
import com.faggin.tactiplan.app.dados.treino.rotuloPeriodo
import com.faggin.tactiplan.app.dados.treino.rotuloPilar
import com.faggin.tactiplan.app.dados.treino.resumoDoDiaInteiro
import com.faggin.tactiplan.app.dados.treino.seloPeriodos
import com.faggin.tactiplan.app.dados.treino.siglaEDia
import com.faggin.tactiplan.app.dados.treino.textoMinutos
import com.faggin.tactiplan.app.dados.treino.textoPilar
import com.faggin.tactiplan.app.dados.treino.textoSessoes
import com.faggin.tactiplan.app.dados.treino.tituloDaLinhaDoDia
import com.faggin.tactiplan.app.design.TactiPlan
import com.faggin.tactiplan.app.design.cor
import com.faggin.tactiplan.app.design.linhasAcessiveis
import com.faggin.tactiplan.app.design.tabular
import com.faggin.tactiplan.app.ui.casca.AmbienteClube
import com.faggin.tactiplan.app.ui.comum.Cartao
import com.faggin.tactiplan.app.ui.comum.CartaoSecao
import com.faggin.tactiplan.app.ui.comum.FORMA_CARTAO
import com.faggin.tactiplan.app.ui.comum.Icones
import com.faggin.tactiplan.app.ui.comum.Indicador
import com.faggin.tactiplan.app.ui.comum.LogoClube
import com.faggin.tactiplan.app.ui.comum.Pastilha
import com.faggin.tactiplan.app.ui.comum.Tom

// Semana 1.1 ("Prancheta de bolso"): a FAIXA do clube no topo com a navegação da semana e o QUADRO DA
// SEMANA (ímãs por pilar, um por atividade — a Início do web no bolso); o cartão de INDICADORES sobe
// sobre a faixa; o "Hoje" lista as atividades; a Programação mostra chips coloridos. A regra está em
// dados/treino/PainelSemana.kt. Paridade: TactiPlan/Treino/PainelSemanaIOS.swift.

/** Quanto do fim do cabeçalho fica FORA da faixa (o cartão de indicadores "sobe" sobre ela). */
private val SOBRA_FAIXA = 52.dp

/** Cor do pilar (ímã/ponto/chip); sem pilar = tinta3. */
@Composable
fun corDoIma(pilar: String?): Color = pilarDe(pilar)?.let { com.faggin.tactiplan.app.dados.Cor.de(it.corHex).cor } ?: TactiPlan.cores.tinta3

/**
 * O cabeçalho da Semana: faixa na cor do clube com escudo, "Semana 49 · 30 nov – 6 dez" e as setas, o
 * quadro da semana numa placa (superfície) e, embaixo, o cartão de indicadores meio sobre a faixa.
 */
@Composable
fun FaixaSemana(
    amb: AmbienteClube,
    semana: SemanaISO,
    colunas: List<ColunaQuadro>,
    indicadores: IndicadoresSemana?,
    hoje: String,
    carregando: Boolean,
    foraDeHoje: Boolean,
    mudarSemana: (Int) -> Unit,
    irParaHoje: () -> Unit,
    abrirDia: (String) -> Unit,
) {
    val c = TactiPlan.cores
    val ctx = amb.contexto
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().padding(bottom = if (indicadores != null) SOBRA_FAIXA else 0.dp).background(c.faixa))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = if (indicadores != null) 0.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // navegação da semana: ‹ Semana 49 · 30 nov – 6 dez › [Hoje]
            Row(verticalAlignment = Alignment.CenterVertically) {
                // sem logo: a sigla numa placa translúcida (a placa na cor do clube sumiria na faixa da mesma cor)
                LogoClube(logoDoClube(ctx.clube?.personalizacao, c.escuro), ctx.nome, c.faixaControle, c.sobreFaixa, 36.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Semana ${semana.numero}", style = TactiPlan.tipos.secao15, color = c.sobreFaixa, maxLines = 1)
                    Text(rotuloPeriodo(semana), style = TactiPlan.tipos.corpo13, color = c.sobreFaixa2, maxLines = 1,
                        modifier = Modifier.semantics { contentDescription = "Semana de ${rotuloPeriodo(semana)}" }.testTag("semana:periodo"))
                }
                if (foraDeHoje) {
                    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = irParaHoje).testTag("semana:hoje-botao"),
                        contentAlignment = Alignment.Center) {
                        Text("Hoje", style = TactiPlan.tipos.corpo13, fontWeight = FontWeight.SemiBold, color = c.sobreFaixa,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(c.faixaControle).padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                BotaoFaixa(Icones.esquerda, "Semana anterior", "semana:anterior") { mudarSemana(-1) }
                BotaoFaixa(Icones.direita, "Próxima semana", "semana:proxima") { mudarSemana(1) }
            }
            QuadroSemana(amb, colunas, hoje, carregando, abrirDia)
            if (indicadores != null) CartaoIndicadores(indicadores)
        }
    }
}

@Composable
private fun BotaoFaixa(icone: ImageVector, descricao: String, tag: String, aoTocar: () -> Unit) {
    val c = TactiPlan.cores
    IconButton(onClick = aoTocar, modifier = Modifier.testTag(tag)) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.faixaControle), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = descricao, tint = c.sobreFaixa, modifier = Modifier.size(20.dp))
        }
    }
}

/** A placa do quadro: 7 colunas (SEG–DOM) com os ímãs; toque na coluna abre o dia. */
@Composable
fun QuadroSemana(amb: AmbienteClube, colunas: List<ColunaQuadro>, hoje: String, carregando: Boolean, abrirDia: (String) -> Unit) {
    val c = TactiPlan.cores
    Row(
        Modifier.fillMaxWidth().clip(FORMA_CARTAO).background(c.superficie).padding(6.dp).testTag("semana:quadro"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        colunas.forEach { col -> ColunaDoQuadro(amb, col, col.data == hoje, carregando, Modifier.weight(1f)) { abrirDia(col.data) } }
    }
}

private const val MAX_IMAS = 5

@Composable
private fun ColunaDoQuadro(amb: AmbienteClube, col: ColunaQuadro, hoje: Boolean, carregando: Boolean, modifier: Modifier, abrir: () -> Unit) {
    val c = TactiPlan.cores
    val forma = RoundedCornerShape(10.dp)
    Column(
        modifier.heightIn(min = 148.dp).clip(forma)
            .background(if (col.tipo == TipoDia.DESCANSO) c.neutroFundo.copy(alpha = 0.6f) else c.fundo)
            .then(if (hoje) Modifier.border(1.5.dp, c.acaoTinta, forma) else Modifier)
            .clickable(role = Role.Button, onClick = abrir)
            .semantics(mergeDescendants = true) { contentDescription = rotuloColunaQuadro(col) + if (hoje) ", hoje" else "" }
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .testTag(TAG_DIA_QUADRO + col.data),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(col.sigla, style = TactiPlan.tipos.legenda11.copy(fontSize = 10.sp), fontWeight = FontWeight.SemiBold,
            color = if (hoje) c.acaoTinta else c.tinta2, maxLines = 1)
        Text(col.numero, style = TactiPlan.tipos.secao15.tabular(), color = if (hoje) c.acaoTinta else c.tinta, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Column(Modifier.weight(1f, fill = false).heightIn(min = 70.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                carregando -> repeat(2) { Box(Modifier.size(14.dp).clip(CircleShape).background(c.skeleton)) }
                col.tipo == TipoDia.JOGO -> {
                    Text("JOGO!", style = TactiPlan.tipos.legenda11.copy(fontSize = 10.sp), fontWeight = FontWeight.Bold, color = c.erro, maxLines = 1)
                    col.jogo?.let { j -> EscudoAdversario(amb, j, 24.dp) }
                }
                col.tipo == TipoDia.DESCANSO -> {
                    Icon(Icones.lua, null, tint = c.tinta3, modifier = Modifier.size(16.dp))
                    Text("Folga", style = TactiPlan.tipos.legenda11.copy(fontSize = 10.sp), color = c.tinta2, maxLines = 1)
                }
                col.tipo == TipoDia.AVALIACAO && col.imas.isEmpty() -> {
                    Icon(Icones.prancheta, null, tint = c.acaoTinta, modifier = Modifier.size(16.dp))
                    Text("Aval.", style = TactiPlan.tipos.legenda11.copy(fontSize = 10.sp), color = c.tinta2, maxLines = 1)
                }
                col.vazio -> Text("—", style = TactiPlan.tipos.corpo13, color = c.tinta3)
                else -> {
                    col.imas.take(MAX_IMAS).forEach { p -> Ima(corDoIma(p)) }
                    if (col.imas.size > MAX_IMAS) Text("+${col.imas.size - MAX_IMAS}", style = TactiPlan.tipos.legenda11.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold, color = c.tinta2)
                    if (col.avaliacao) Icon(Icones.prancheta, null, tint = c.acaoTinta, modifier = Modifier.size(12.dp))
                }
            }
        }
        if (col.transicao) Box(Modifier.padding(top = 4.dp).width(22.dp).height(3.dp).clip(CircleShape).background(c.sinalAmbar))
        Spacer(Modifier.height(4.dp))
        Text(if (col.minutos > 0) "${col.minutos}′" else " ", style = TactiPlan.tipos.legenda11.tabular(), fontWeight = FontWeight.SemiBold,
            color = c.tinta2, maxLines = 1)
    }
}

/** Ímã do quadro (círculo com brilho discreto, como o ímã da prancheta). */
@Composable
fun Ima(cor: Color, tamanho: Dp = 14.dp) {
    Box(Modifier.size(tamanho).clip(CircleShape).background(cor), contentAlignment = Alignment.TopStart) {
        Box(Modifier.padding(start = tamanho * 0.22f, top = tamanho * 0.18f).size(tamanho * 0.3f).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.45f)))
    }
}

/** Só o escudo do ADVERSÁRIO (a coluna do quadro é estreita). */
@Composable
private fun EscudoAdversario(amb: AmbienteClube, j: Dia, tamanho: Dp) {
    val c = TactiPlan.cores
    val adv = j.adversario?.trim().orEmpty().ifEmpty { "Adversário" }
    LogoClube(urlDoServidor(j.escudoAdversario, amb.apiBase), adv, c.sinalNeutro, Color.White, tamanho)
}

/** Os 3 indicadores da semana + a barra dos pilares. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartaoIndicadores(i: IndicadoresSemana) {
    val c = TactiPlan.cores
    Cartao(Modifier.testTag("semana:indicadores"), preenchimento = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        val (vs, cs) = textoSessoes(i)
        val (vm, cm) = textoMinutos(i)
        val (vp, cp) = textoPilar(i)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Indicador("Sessões", vs.substringBefore(' '), cs, Modifier.weight(1f))
            VerticalDivider(Modifier.padding(horizontal = 10.dp), color = c.borda)
            Indicador("Minutos", vm.substringBefore(' '), cm, Modifier.weight(1f))
            VerticalDivider(Modifier.padding(horizontal = 10.dp), color = c.borda)
            Indicador("Pilar", vp, cp, Modifier.weight(1f))
        }
        if (i.minutosPorPilar.any { it.second > 0 }) {
            BarraDePilares(i.minutosPorPilar, Modifier.padding(top = 12.dp))
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                i.minutosPorPilar.filter { it.second > 0 }.forEach { (p, _) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(corDoIma(p)))
                        Text(rotuloPilar(p), style = TactiPlan.tipos.legenda11, color = c.tinta2, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

/** Barra empilhada dos pilares (por minutos). */
@Composable
fun BarraDePilares(partes: List<Pair<String, Int>>, modifier: Modifier = Modifier, altura: Dp = 6.dp) {
    val total = partes.sumOf { maxOf(it.second, 0) }.coerceAtLeast(1)
    Row(modifier.fillMaxWidth().height(altura).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        partes.filter { it.second > 0 }.forEach { (p, m) ->
            Box(Modifier.weight(m.toFloat() / total).fillMaxHeight().background(corDoIma(p)))
        }
    }
}

/** Ações do topo com NOME (pílulas): Estatísticas · Arquivos (3) · Exportar. */
@Composable
fun AcoesComNome(acoes: List<AcaoNomeada>) {
    if (acoes.isEmpty()) return
    val c = TactiPlan.cores
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        acoes.forEach { a ->
            Box(Modifier.heightIn(min = 48.dp).clickable(enabled = !a.ocupado, role = Role.Button, onClick = a.aoTocar).testTag(a.tag)
                .semantics(mergeDescendants = true) { contentDescription = a.descricao }, contentAlignment = Alignment.Center) {
                Row(
                    Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(50)).background(c.superficie)
                        .border(1.dp, c.borda, RoundedCornerShape(50)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (a.ocupado) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = c.acaoTinta)
                    else Icon(a.icone, null, tint = c.acaoTinta, modifier = Modifier.size(16.dp))
                    Text(a.rotulo, style = TactiPlan.tipos.corpo13, fontWeight = FontWeight.SemiBold, color = c.tinta,
                        modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    if (a.contador != null && a.contador > 0) Text("${a.contador}", style = TactiPlan.tipos.legenda11.tabular(),
                        fontWeight = FontWeight.SemiBold, color = c.sobreAcao,
                        modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(50)).background(c.acao).padding(horizontal = 6.dp, vertical = 1.dp))
                }
            }
        }
    }
}

class AcaoNomeada(
    val rotulo: String, val icone: ImageVector, val descricao: String, val tag: String,
    val contador: Int? = null, val ocupado: Boolean = false, val aoTocar: () -> Unit,
)

/** Cartão "Hoje": treino = uma linha por atividade; jogo = os escudos e "Abrir o jogo". */
@Composable
fun CartaoHoje(amb: AmbienteClube, d: Dia, tema: TemaDoMes?, abrirDia: () -> Unit, abrirJogo: ((String) -> Unit)?) {
    val c = TactiPlan.cores
    val jogo = d.listaPeriodos.firstOrNull { it.tipo == TipoDia.JOGO }
    val podeAbrirJogo = jogo?.id != null && abrirJogo != null
    CartaoSecao(
        "Hoje · ${rotuloDiaMinusculo(d.data)}", Modifier.testTag("semana:hoje"), icone = Icones.relogio,
        acao = if (podeAbrirJogo) "Abrir o jogo" to { abrirJogo!!(jogo!!.id!!) } else "Abrir o dia" to abrirDia,
    ) {
        if (jogo != null) {
            val (titulo, det) = fraseDoJogo(jogo)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                EscudosDoJogo(amb, jogo, tamanho = 36.dp, comHorario = false)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(titulo, style = TactiPlan.tipos.corpo15, fontWeight = FontWeight.SemiBold, color = c.tinta, maxLines = linhasAcessiveis(2))
                    det?.let { Text(it, style = TactiPlan.tipos.corpo13, color = c.tinta2) }
                }
            }
        }
        val ativs = atividadesDoDia(d)
        val r = resumoDoDiaInteiro(d)
        if (jogo == null) {
            Text(cabecalhoHoje(d), style = TactiPlan.tipos.corpo15, fontWeight = FontWeight.SemiBold, color = c.tinta,
                modifier = Modifier.padding(top = 6.dp), maxLines = linhasAcessiveis(2))
            if (r.avaliacao != null && r.tipo != TipoDia.AVALIACAO) Box(Modifier.padding(top = 4.dp)) { Pastilha("Avaliação: ${r.avaliacao}", Tom.INFO) }
        }
        if (ativs.isNotEmpty()) {
            Column(Modifier.padding(top = 6.dp)) {
                ativs.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider(color = c.borda)
                    LinhaAtividadeHoje(a)
                }
            }
        } else if (jogo == null && r.tipo == TipoDia.TREINO) {
            Text("Nenhuma atividade planejada", style = TactiPlan.tipos.corpo13, color = c.tinta2, modifier = Modifier.padding(top = 4.dp))
        } else if (r.tipo == TipoDia.DESCANSO) {
            Text("Dia de descanso", style = TactiPlan.tipos.corpo13, color = c.tinta2, modifier = Modifier.padding(top = 4.dp))
        }
        tema?.frase?.let { Text(it, style = TactiPlan.tipos.corpo13, color = c.tinta2, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun LinhaAtividadeHoje(a: AtividadeDoDia) {
    val c = TactiPlan.cores
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(a.periodo, a.titulo, a.pilar?.let { rotuloPilar(it) },
                    if (a.minutos > 0) "${a.minutos} minutos" else null,
                    if (a.goleiro) "treino de goleiro, paralelo" else null, if (a.transicao) "transição" else null).joinToString(", ")
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(corDoIma(a.pilar)))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(a.titulo, style = TactiPlan.tipos.corpo15, color = c.tinta, maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis)
            val meta = listOfNotNull(a.periodo, a.bloco.takeIf { it != a.titulo }).joinToString(" · ")
            if (meta.isNotEmpty() || a.goleiro || a.transicao) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (meta.isNotEmpty()) Text(meta, style = TactiPlan.tipos.corpo13.copy(fontSize = 12.sp), color = c.tinta2, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (a.goleiro) Text("paralelo", style = TactiPlan.tipos.legenda11, color = c.tinta2, modifier = Modifier.padding(start = 6.dp))
                    if (a.transicao) Text("transição", style = TactiPlan.tipos.legenda11, color = c.avisoTinta, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        if (a.minutos > 0) Text("${a.minutos}′", style = TactiPlan.tipos.corpo15.tabular(), fontWeight = FontWeight.SemiBold,
            color = if (a.goleiro || a.transicao) c.tinta2 else c.tinta, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Linha do dia na Programação (1.1): data, título, chips de atividade na cor do pilar e o detalhe. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinhaDiaProgramacao(amb: AmbienteClube, d: Dia, hoje: Boolean, aoTocar: () -> Unit) {
    val c = TactiPlan.cores
    val r = resumoDoDiaInteiro(d)
    val selo = seloPeriodos(d)
    val (sigla, num) = siglaEDia(d.data)
    val titulo = tituloDaLinhaDoDia(d)
    val chips = chipsDoDia(d)
    val detalhe = detalheDaLinha(r.copy(minutosGoleiro = 0, transicao = false))
    val jogo = d.listaPeriodos.firstOrNull { it.tipo == TipoDia.JOGO }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = aoTocar)
            .padding(vertical = 10.dp).testTag(TAG_DIA + d.data)
            .semantics(mergeDescendants = true) {
                contentDescription = "${com.faggin.tactiplan.app.dados.treino.rotuloDiaCurto(d.data)}${if (hoje) ", hoje" else ""}. $titulo. " +
                    (selo?.let { "$it. " } ?: "") + chips.atividades.joinToString(", ") { it.titulo } +
                    (if (chips.mais > 0) " e mais ${chips.mais}. " else ". ") + detalhe +
                    (if (r.minutosGoleiro > 0) ". Mais ${r.minutosGoleiro} minutos de goleiro" else "") +
                    (if (r.anexos > 0) ". ${contagem(r.anexos, "anexo", "anexos")}" else "")
            },
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            Modifier.width(44.dp).clip(RoundedCornerShape(10.dp)).background(if (hoje) c.acao else c.fundo).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(sigla, style = TactiPlan.tipos.legenda11, fontWeight = FontWeight.SemiBold, color = if (hoje) c.sobreAcao else c.tinta2)
            Text(num, style = TactiPlan.tipos.cabecalho17.tabular(), color = if (hoje) c.sobreAcao else c.tinta)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (r.tipo) {
                    TipoDia.DESCANSO -> Icon(Icones.lua, null, Modifier.padding(end = 4.dp).size(15.dp), tint = c.tinta2)
                    TipoDia.AVALIACAO -> Icon(Icones.prancheta, null, Modifier.padding(end = 4.dp).size(15.dp), tint = c.acaoTinta)
                    else -> {}
                }
                Text(titulo, style = TactiPlan.tipos.corpo15, fontWeight = FontWeight.SemiBold, color = c.tinta,
                    maxLines = linhasAcessiveis(1), overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (selo != null) Box(Modifier.padding(start = 6.dp).testTag("dia:selo-periodos")) { Pastilha(selo, Tom.NEUTRO) }
            }
            if (jogo != null) EscudosDoJogo(amb, jogo, tamanho = 24.dp)
            if (r.transicao) Box(Modifier.width(40.dp).height(3.dp).clip(CircleShape).background(c.sinalAmbar))
            if (chips.atividades.isNotEmpty() || r.minutosGoleiro > 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chips.atividades.forEach { a -> ChipAtividade(a.titulo, corDoIma(a.pilar)) }
                    if (chips.mais > 0) ChipTexto("+${chips.mais}")
                    if (r.minutosGoleiro > 0) ChipTexto("+${r.minutosGoleiro}′ gol")
                }
            }
            if (detalhe.isNotEmpty() || r.anexos > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (detalhe.isNotEmpty()) Text(detalhe, style = TactiPlan.tipos.corpo13, color = c.tinta2)
                    if (r.anexos > 0) {
                        Icon(Icones.clipe, null, Modifier.padding(start = 6.dp).size(13.dp), tint = c.tinta2)
                        Text("${r.anexos}", style = TactiPlan.tipos.corpo13, color = c.tinta2)
                    }
                }
            }
        }
        Icon(Icones.direita, null, Modifier.padding(top = 2.dp).size(18.dp), tint = c.tinta3)
    }
}

@Composable
private fun ChipAtividade(texto: String, cor: Color) {
    val c = TactiPlan.cores
    Row(
        Modifier.widthIn(max = 200.dp).clip(RoundedCornerShape(50)).background(cor.copy(alpha = if (c.escuro) 0.22f else 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(cor))
        Text(texto, style = TactiPlan.tipos.corpo13.copy(fontSize = 12.sp), fontWeight = FontWeight.Medium, color = c.tinta,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
    }
}

@Composable
private fun ChipTexto(texto: String) {
    val c = TactiPlan.cores
    Text(texto, style = TactiPlan.tipos.corpo13.copy(fontSize = 12.sp).tabular(), fontWeight = FontWeight.Medium, color = c.tinta2,
        textAlign = TextAlign.Center,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(c.neutroFundo).padding(horizontal = 8.dp, vertical = 3.dp))
}

const val TAG_DIA_QUADRO = "semana:quadro:"
