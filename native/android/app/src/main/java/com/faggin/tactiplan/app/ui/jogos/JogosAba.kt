package com.faggin.tactiplan.app.ui.jogos

import com.faggin.tactiplan.app.dados.jogo.DiaDoJogo
import com.faggin.tactiplan.app.dados.jogo.campanha
import com.faggin.tactiplan.app.dados.jogo.secoesPreenchidas
import com.faggin.tactiplan.app.dados.jogo.corpoConvocacao
import com.faggin.tactiplan.app.dados.jogo.nomePdfConvocacao
import com.faggin.tactiplan.app.dados.jogo.MSG_ENVIE_ANTES
import com.faggin.tactiplan.app.ui.comum.CartaoSecao
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.faggin.tactiplan.app.dados.jogo.ApiJogo
import com.faggin.tactiplan.app.dados.jogo.Campeonato
import com.faggin.tactiplan.app.dados.jogo.JogoDaLista
import com.faggin.tactiplan.app.dados.jogo.MSG_CRIAR_SEM_REDE
import com.faggin.tactiplan.app.dados.jogo.PeriodoJogos
import com.faggin.tactiplan.app.dados.jogo.ResultadoEnvio
import com.faggin.tactiplan.app.dados.jogo.ServicoJogo
import com.faggin.tactiplan.app.dados.jogo.SincronizadorJogos
import com.faggin.tactiplan.app.dados.jogo.corpoRelatorioJogos
import com.faggin.tactiplan.app.dados.jogo.detalheDaLinhaJogo
import com.faggin.tactiplan.app.dados.jogo.emQuantosDias
import com.faggin.tactiplan.app.dados.jogo.mensagemErroJogo
import com.faggin.tactiplan.app.dados.jogo.nomePdfJogos
import com.faggin.tactiplan.app.dados.jogo.organizarJogos
import com.faggin.tactiplan.app.dados.jogo.placarDaLinha
import com.faggin.tactiplan.app.dados.jogo.resultadoDo
import com.faggin.tactiplan.app.dados.jogo.rotuloLocal
import com.faggin.tactiplan.app.dados.semRede
import com.faggin.tactiplan.app.dados.treino.SemanaISO
import com.faggin.tactiplan.app.dados.treino.ServicoTreino
import com.faggin.tactiplan.app.dados.treino.TipoDia
import com.faggin.tactiplan.app.dados.treino.diaVazio
import com.faggin.tactiplan.app.dados.treino.hojeBrasilia
import com.faggin.tactiplan.app.dados.treino.rotuloDiaCurto
import com.faggin.tactiplan.app.dados.treino.rotuloDiaMinusculo
import com.faggin.tactiplan.app.design.TactiPlan
import com.faggin.tactiplan.app.ui.casca.AmbienteClube
import com.faggin.tactiplan.app.ui.casca.FaixasDoTopo
import com.faggin.tactiplan.app.ui.comum.Botao
import com.faggin.tactiplan.app.ui.comum.Campo
import com.faggin.tactiplan.app.ui.comum.Cartao
import com.faggin.tactiplan.app.ui.comum.CartaoHeroi
import com.faggin.tactiplan.app.ui.comum.EstadoVazio
import com.faggin.tactiplan.app.ui.comum.FaixaTom
import com.faggin.tactiplan.app.ui.comum.Icones
import com.faggin.tactiplan.app.ui.comum.RotuloSecao
import com.faggin.tactiplan.app.ui.comum.TelaRaiz
import com.faggin.tactiplan.app.ui.comum.Tom
import com.faggin.tactiplan.app.ui.semana.InicioExportar
import com.faggin.tactiplan.app.ui.semana.gerarECompartilhar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

// Aba JOGOS (T2): próximo jogo em destaque, resultados com V/E/D, filtro por período e campeonato,
// criar jogo (um dia do tipo jogo) e o Jogo. Paridade: TactiPlan/Jogos (iOS).

const val TAG_JOGO = "jogos:jogo:"
const val TAG_NOVO_JOGO = "jogos:novo"

@Composable
fun JogosAba(amb: AmbienteClube, treino: ServicoTreino, api: ApiJogo) {
    var aberto by rememberSaveable { mutableStateOf<String?>(null) }
    var versao by remember { mutableIntStateOf(0) }
    val id = aberto
    if (id != null) {
        JogoTela(amb, treino, api, id, voltar = { aberto = null; versao++ })
    } else {
        ListaJogosTela(amb, treino, api, versao, abrir = { aberto = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaJogosTela(amb: AmbienteClube, treino: ServicoTreino, api: ApiJogo, versaoExterna: Int, abrir: (String) -> Unit) {
    val ctx = amb.contexto
    val c = TactiPlan.cores
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val clubeId = ctx.clube?.id
    val hoje = hojeBrasilia()
    var periodo by rememberSaveable { mutableStateOf(PeriodoJogos.TRES_MESES) }
    var campeonatoId by rememberSaveable { mutableStateOf<String?>(null) }
    var jogos by remember { mutableStateOf<List<JogoDaLista>?>(null) }
    var campeonatos by remember { mutableStateOf<List<Campeonato>>(emptyList()) }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var semRedeAgora by remember { mutableStateOf(false) }
    var versao by remember { mutableIntStateOf(0) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var exportando by remember { mutableStateOf(false) }
    var novo by remember { mutableStateOf(false) }
    val fila = remember(amb.usuarioId) { filaJogosDoAparelho(context, amb.usuarioId) }
    var pendentes by remember { mutableIntStateOf(fila.todas().size) }

    LaunchedEffect(clubeId, periodo, versao, versaoExterna) {
        if (clubeId == null) return@LaunchedEffect
        carregando = true
        // Jogos guardados sem sinal: tenta enviar ao abrir a aba.
        if (fila.todas().isNotEmpty()) {
            val r = SincronizadorJogos(ServicoJogo(api, clubeId, ctx.clube?.modalidade), fila).enviarTodas()
            r.values.firstOrNull { it is ResultadoEnvio.SessaoEncerrada }?.let { amb.tratarErro((it as ResultadoEnvio.SessaoEncerrada).erro) }
            if (r.values.any { it is ResultadoEnvio.Enviado && it.conflito }) aviso = com.faggin.tactiplan.app.dados.jogo.MSG_CONFLITO
            pendentes = fila.todas().size
        }
        val (ini, fim) = periodo.intervalo(hoje)
        try {
            jogos = api.listarJogos(clubeId, ini, fim)
            erro = null
            semRedeAgora = false
        } catch (e: Exception) {
            if (!amb.tratarErro(e)) {
                semRedeAgora = semRede(e)
                if (!(semRedeAgora && jogos != null)) erro = mensagemErroJogo(e)
            }
        }
        campeonatos = runCatching { api.campeonatos(clubeId) }.getOrDefault(campeonatos)
        carregando = false
    }

    val lista = remember(jogos, campeonatoId, hoje) { jogos?.let { organizarJogos(it, hoje, campeonatoId) } }
    val nomeCamp: (String?) -> String? = { id -> campeonatos.firstOrNull { it.id == id }?.nome }
    val podeCriar = ctx.podeEditar("games:edit") && ctx.podeEditar("training:edit")
    val podeExportar = ctx.pode("stats:view") && ctx.conta.somenteLeitura != true

    fun exportar() {
        if (clubeId == null || exportando) return
        exportando = true
        aviso = null
        val (ini, _) = periodo.intervalo(hoje)
        escopo.launch {
            val r = gerarECompartilhar(context, treino.api, "jogos", corpoRelatorioJogos(clubeId, ini, hoje, periodo.rotulo),
                nomePdfJogos(ctx.nome, periodo.rotulo), amb.tratarErro)
            if (r is InicioExportar.Erro) aviso = r.mensagem
            exportando = false
        }
    }

    // Próximo jogo: horário/local/apresentação (GET do dia do jogo) e quantas seções da análise já têm algo
    // (GET da análise) — rotas que o app já usa; melhor esforço.
    val proximoId = lista?.proximo?.sessaoId
    var diaProximo by remember { mutableStateOf<DiaDoJogo?>(null) }
    var analiseProximo by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(proximoId, versao, versaoExterna) {
        diaProximo = null; analiseProximo = null
        if (proximoId == null) return@LaunchedEffect
        diaProximo = runCatching { api.dia(proximoId) }.getOrNull()
        analiseProximo = runCatching { secoesPreenchidas(api.analise(proximoId)) }.getOrNull()
    }
    val camp = remember(lista) { lista?.let { campanha(it.passados) } }

    fun convocacao(j: JogoDaLista) {
        if (exportando) return
        if (pendentes > 0) { aviso = MSG_ENVIE_ANTES; return }
        exportando = true
        aviso = null
        escopo.launch {
            val r = gerarECompartilhar(context, treino.api, "convocacao", corpoConvocacao(j.sessaoId),
                nomePdfConvocacao(j.adversario, j.data), amb.tratarErro)
            if (r is InicioExportar.Erro) aviso = r.mensagem
            exportando = false
        }
    }

    PullToRefreshBox(isRefreshing = carregando && jogos != null, onRefresh = { versao++ }, modifier = Modifier.fillMaxSize()) {
        val abrirStats = com.faggin.tactiplan.app.ui.t3.LocalAbrirEstatisticas.current
        val temClube = clubeId != null
        TelaRaiz(
            "Jogos",
            subtitulo = if (temClube) "${ctx.nome} · ${periodo.rotulo}" else null,
            comFaixa = temClube,
            cabecalho = if (!temClube || (jogos == null && erro != null)) null else ({
                val p = lista?.proximo
                FaixaCampanha(camp, carregando = jogos == null, sobre = p?.let { pj -> {
                    CartaoProximoJogo(amb, pj, diaProximo, nomeCamp(pj.campeonatoId), hoje, analiseProximo,
                        abrir = { abrir(pj.sessaoId) },
                        convocacao = if (ctx.conta.somenteLeitura != true) ({ convocacao(pj) }) else null,
                        exportando = exportando)
                } })
            }),
        ) {
            FaixasDoTopo(amb)
            if (semRedeAgora) FaixaTom("Sem conexão — mostrando os jogos que já estavam carregados.", Tom.AVISO, Icones.nuvemSemRede)
            if (pendentes > 0) FaixaTom(if (pendentes == 1) "1 jogo com alterações para enviar" else "$pendentes jogos com alterações para enviar",
                Tom.AVISO, Icones.nuvemSemRede)
            aviso?.let { FaixaTom(it, Tom.AVISO) }
            if (temClube) {
                val acoes = buildList {
                    if (abrirStats != null) add(com.faggin.tactiplan.app.ui.semana.AcaoNomeada("Estatísticas", Icones.grafico,
                        "Estatísticas de jogos", "jogos:estatisticas") { abrirStats(false) })
                    if (podeExportar) add(com.faggin.tactiplan.app.ui.semana.AcaoNomeada("Exportar", Icones.compartilhar,
                        "Exportar jogos do período em PDF", "jogos:exportar", ocupado = exportando) { exportar() })
                    if (podeCriar) add(com.faggin.tactiplan.app.ui.semana.AcaoNomeada("Novo jogo", Icones.adicionar, "Novo jogo", TAG_NOVO_JOGO) { novo = true })
                }
                com.faggin.tactiplan.app.ui.semana.AcoesComNome(acoes)
            }
            Filtros(periodo, { periodo = it }, campeonatos, campeonatoId, { campeonatoId = it })
            when {
                clubeId == null -> EstadoVazio(Icones.trofeu, "Nenhum clube nesta conta", "Quando um clube for cadastrado, os jogos aparecem aqui.")
                jogos == null && erro != null -> EstadoVazio(Icones.nuvem, "Não foi possível carregar os jogos", erro!!, "Tentar de novo" to { versao++ })
                jogos == null -> EsqueletoJogos()
                lista != null -> {
                    if (lista.proximos.isNotEmpty()) {
                        CartaoSecao("Próximos", icone = Icones.calendario,
                            preenchimento = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)) {
                            lista.proximos.forEachIndexed { i, j ->
                                if (i > 0) HorizontalDivider(color = c.borda)
                                LinhaProximo(amb, j, nomeCamp(j.campeonatoId)) { abrir(j.sessaoId) }
                            }
                        }
                    }
                    if (lista.passados.isEmpty()) {
                        EstadoVazio(Icones.trofeu, "Nenhum jogo no período",
                            if (podeCriar) "Toque em Novo jogo para criar um, ou marque um dia da semana como jogo." else "Os jogos do período aparecem aqui.")
                    } else {
                        CartaoSecao("Resultados", icone = Icones.trofeu,
                            preenchimento = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)) {
                            lista.passados.forEachIndexed { i, j ->
                                if (i > 0) HorizontalDivider(color = c.borda)
                                LinhaResultado(amb, j, nomeCamp(j.campeonatoId)) { abrir(j.sessaoId) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (novo && clubeId != null) {
        NovoJogoDialogo(
            fechar = { novo = false },
            criar = { data, adversario, pronto ->
                escopo.launch {
                    try {
                        val semana = SemanaISO.de(data)
                        val real = treino.diaReal(diaVazio(data), semana, clubeId)
                        val id = real.id ?: error("sem id")
                        if (real.tipo == TipoDia.JOGO) {
                            android.widget.Toast.makeText(context, "Já havia um jogo nesse dia", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            treino.api.mudarTipo(id, TipoDia.JOGO, adversario)
                        }
                        pronto(null)
                        novo = false
                        abrir(id)
                    } catch (e: Exception) {
                        if (amb.tratarErro(e)) { pronto(null); return@launch }
                        pronto(if (semRede(e)) MSG_CRIAR_SEM_REDE else mensagemErroJogo(e))
                    }
                }
            },
        )
    }
}

@Composable
private fun Filtros(periodo: PeriodoJogos, mudar: (PeriodoJogos) -> Unit, campeonatos: List<Campeonato>, campId: String?, mudarCamp: (String?) -> Unit) {
    val c = TactiPlan.cores
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PeriodoJogos.entries.forEach { p ->
            com.faggin.tactiplan.app.ui.comum.PilulaFiltro(p.rotulo, p == periodo, { mudar(p) }, Modifier.testTag("jogos:periodo:${p.name}"))
        }
        if (campeonatos.isNotEmpty()) {
            var aberto by remember { mutableStateOf(false) }
            Box {
                com.faggin.tactiplan.app.ui.comum.PilulaFiltro(
                    (campeonatos.firstOrNull { it.id == campId }?.nome ?: "Todos os campeonatos") + " ▾", campId != null,
                    { aberto = true }, Modifier.testTag("jogos:campeonato"))
                DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                    DropdownMenuItem(text = { Text("Todos os campeonatos") }, onClick = { mudarCamp(null); aberto = false })
                    campeonatos.forEach { k -> DropdownMenuItem(text = { Text(k.rotulo) }, onClick = { mudarCamp(k.id); aberto = false }) }
                }
            }
        }
    }
}

/** Novo jogo: data (padrão hoje) + adversário. No servidor é um dia do tipo jogo (como no web). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NovoJogoDialogo(fechar: () -> Unit, criar: (data: String, adversario: String, pronto: (String?) -> Unit) -> Unit) {
    val c = TactiPlan.cores
    var data by rememberSaveable { mutableStateOf(hojeBrasilia()) }
    var adversario by rememberSaveable { mutableStateOf("") }
    var escolherData by remember { mutableStateOf(false) }
    var criando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (!criando) fechar() },
        title = { Text("Novo jogo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { escolherData = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("jogos:novo:data")) {
                    Icon(Icones.calendario, null, Modifier.size(18.dp), tint = c.acaoTinta)
                    Text("  ${rotuloDiaCurto(data)}", color = c.tinta)
                }
                Campo(adversario, { adversario = it.take(120) }, "Adversário", Modifier.testTag("jogos:novo:adversario"))
                erro?.let { Text(it, style = TactiPlan.tipos.corpo13, color = c.erroTinta) }
            }
        },
        confirmButton = {
            TextButton(enabled = !criando, modifier = Modifier.testTag("jogos:novo:criar"), onClick = {
                criando = true
                erro = null
                criar(data, adversario.trim()) { e -> criando = false; erro = e }
            }) { Text(if (criando) "Criando…" else "Criar jogo") }
        },
        dismissButton = { TextButton(onClick = fechar, enabled = !criando) { Text("Cancelar") } },
    )
    if (escolherData) {
        val inicial = runCatching { LocalDate.parse(data).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()
        val estado = rememberDatePickerState(initialSelectedDateMillis = inicial)
        DatePickerDialog(
            onDismissRequest = { escolherData = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { data = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                    escolherData = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { escolherData = false }) { Text("Cancelar") } },
        ) { DatePicker(estado) }
    }
}
