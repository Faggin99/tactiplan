package com.faggin.tactiplan.app.dados.treino

import com.faggin.tactiplan.app.dados.contagem
import kotlin.math.roundToInt

// App 1.1 ("Prancheta de bolso"): o QUADRO DA SEMANA, os indicadores da semana, as atividades do dia
// (cartão "Hoje" e chips da Programação) — a versão de bolso da Início do web. Só regra pura: a tela
// desenha. Mesmas contas do web/PDF: sessão = período de TREINO com atividade (sem transição);
// goleiro é paralelo (fora do total e dos ímãs); avaliação e transição não somam minutos.
// Paridade: TactiPlanKit/PainelSemana.swift (PainelSemanaTests).

/** Uma atividade do dia, na ordem dos períodos e dos blocos. */
data class AtividadeDoDia(
    val titulo: String,
    /** Pilar do 1º conteúdo (null = sem conteúdo). */
    val pilar: String?,
    val minutos: Int,
    val bloco: String,
    /** "Manhã"/"Tarde"/"Noite" só no dia com 2+ períodos. */
    val periodo: String?,
    /** Bloco "Treino de goleiro" (paralelo). */
    val goleiro: Boolean,
    /** Período de treino de transição (fora do total). */
    val transicao: Boolean,
)

/** Atividade vazia (sem título, conteúdo, minutos e descrição) não conta — igual às Estatísticas. */
private fun vazia(a: Atividade): Boolean =
    a.tituloNome.isNullOrBlank() && a.conteudos.orEmpty().isEmpty() && (a.minutos ?: 0) <= 0 && a.descricao.isNullOrBlank()

/** Título curto da atividade: o título escolhido; sem ele, os conteúdos; sem nada, o nome do bloco. */
fun tituloDaAtividade(a: Atividade, bloco: String): String {
    a.tituloNome?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    val cs = a.conteudos.orEmpty().mapNotNull { (it.nome ?: it.abreviacao)?.trim()?.takeIf { n -> n.isNotEmpty() } }
    if (cs.isNotEmpty()) return cs.joinToString(" · ")
    return bloco
}

/** As atividades dos períodos de TREINO do dia (jogo, descanso e avaliação não têm). */
fun atividadesDoDia(d: Dia): List<AtividadeDoDia> {
    val varios = d.temPeriodos
    return d.listaPeriodos.filter { it.tipo == TipoDia.TREINO }.flatMap { p ->
        p.blocos.sortedBy { it.ordem }.mapNotNull { b ->
            val a = b.atividade ?: return@mapNotNull null
            if (vazia(a)) return@mapNotNull null
            AtividadeDoDia(
                titulo = tituloDaAtividade(a, b.nome), pilar = a.pilar, minutos = maxOf(0, a.minutos ?: 0), bloco = b.nome,
                periodo = if (varios) Periodo.de(p.periodo)?.rotulo else null,
                goleiro = ehBlocoGoleiro(b.nome), transicao = p.transicao,
            )
        }
    }
}

/** Chips da linha do dia: até `max` atividades do grupo (sem goleiro) + quantas ficaram de fora. */
data class ChipsDoDia(val atividades: List<AtividadeDoDia>, val mais: Int)

fun chipsDoDia(d: Dia, max: Int = 3): ChipsDoDia {
    val l = atividadesDoDia(d).filter { !it.goleiro }
    return ChipsDoDia(l.take(max), maxOf(0, l.size - max))
}

// ---------- quadro da semana (7 colunas) ----------

/** Uma coluna do quadro: um ímã por atividade (cor do pilar), o total e o estado do dia. */
data class ColunaQuadro(
    val data: String,
    val sigla: String,
    val numero: String,
    val tipo: TipoDia,
    /** Pilar de cada ímã (null = sem pilar → ímã neutro). Goleiro fica de fora. */
    val imas: List<String?>,
    /** Minutos do dia (sem goleiro, sem transição, sem avaliação). */
    val minutos: Int,
    /** Período de jogo do dia (adversário, escudo, mando, horário); null sem jogo. */
    val jogo: Dia?,
    val transicao: Boolean,
    val avaliacao: Boolean,
    /** Treino sem nenhuma atividade planejada. */
    val vazio: Boolean,
)

fun quadroDaSemana(dias: List<Dia>): List<ColunaQuadro> = dias.map { d ->
    val r = resumoDoDiaInteiro(d)
    val (sigla, num) = siglaEDia(d.data)
    val jogo = d.listaPeriodos.firstOrNull { it.tipo == TipoDia.JOGO }
    val ativs = atividadesDoDia(d).filter { !it.goleiro }
    ColunaQuadro(
        data = d.data, sigla = sigla, numero = num,
        tipo = if (jogo != null) TipoDia.JOGO else r.tipo,
        imas = ativs.map { it.pilar }, minutos = r.minutos, jogo = jogo,
        transicao = d.listaPeriodos.any { it.transicao },
        avaliacao = r.avaliacao != null,
        vazio = r.tipo == TipoDia.TREINO && jogo == null && ativs.isEmpty(),
    )
}

/** Leitura do quadro para o leitor de tela: "Segunda, 30/11: 3 atividades, 100 min". */
fun rotuloColunaQuadro(c: ColunaQuadro): String {
    val dia = rotuloDiaCurto(c.data)
    val partes = mutableListOf<String>()
    when (c.tipo) {
        TipoDia.JOGO -> partes += c.jogo?.adversario?.trim()?.takeIf { it.isNotEmpty() }?.let { "jogo contra $it" } ?: "jogo"
        TipoDia.DESCANSO -> partes += "descanso"
        TipoDia.AVALIACAO -> partes += "avaliação"
        TipoDia.TREINO -> partes += if (c.vazio) "nada planejado" else contagem(c.imas.size, "atividade", "atividades")
    }
    if (c.tipo != TipoDia.JOGO && c.avaliacao && c.tipo != TipoDia.AVALIACAO) partes += "avaliação"
    if (c.transicao) partes += "transição"
    if (c.minutos > 0) partes += "${c.minutos} min"
    return "$dia: ${partes.joinToString(", ")}"
}

// ---------- indicadores da semana ----------

data class IndicadoresSemana(
    /** Períodos de treino com atividade (sem transição) — "Sessões" das Estatísticas. */
    val sessoes: Int,
    /** Dias com ao menos uma sessão. */
    val dias: Int,
    val jogos: Int,
    val minutos: Int,
    val minutosGoleiro: Int,
    /** Minutos por pilar na ordem dos PILARES (só os que têm). */
    val minutosPorPilar: List<Pair<String, Int>>,
    /** Pilar com mais minutos (empate: o 1º na ordem dos PILARES). */
    val pilarPrincipal: String?,
    /** % do pilar principal sobre a soma dos pilares (0–100). */
    val percentualPrincipal: Int,
)

fun indicadoresDaSemana(dias: List<Dia>): IndicadoresSemana {
    var sessoes = 0
    var diasComSessao = 0
    var jogos = 0
    var minutos = 0
    var goleiro = 0
    val porPilar = mutableMapOf<String, Int>()
    for (d in dias) {
        val ps = d.listaPeriodos
        val s = ps.count { p -> p.tipo == TipoDia.TREINO && !p.transicao && p.blocos.any { b -> b.atividade?.let { !vazia(it) } == true } }
        sessoes += s
        if (s > 0) diasComSessao++
        if (ps.any { it.tipo == TipoDia.JOGO }) jogos++
        val r = resumoDoDiaInteiro(d)
        minutos += r.minutos
        goleiro += r.minutosGoleiro
        for ((p, m) in r.minutosPorPilar) porPilar[p] = (porPilar[p] ?: 0) + m
    }
    val ordem = PILARES.map { it.id }
    val lista = (ordem + porPilar.keys.filter { it !in ordem }.sorted()).mapNotNull { k -> porPilar[k]?.let { k to it } }
    val soma = lista.sumOf { it.second }
    val principal = lista.filter { it.second > 0 }.maxByOrNull { it.second }
    val pct = if (principal == null || soma <= 0) 0 else (principal.second * 100.0 / soma).roundToInt()
    return IndicadoresSemana(sessoes, diasComSessao, jogos, minutos, goleiro, lista, principal?.first, pct)
}

/** "6 sessões" + contexto "em 4 dias" (· "1 jogo"). */
fun textoSessoes(i: IndicadoresSemana): Pair<String, String> {
    val ctx = mutableListOf(if (i.dias == 0) "nenhum dia" else "em ${contagem(i.dias, "dia", "dias")}")
    if (i.jogos > 0) ctx += contagem(i.jogos, "jogo", "jogos")
    return contagem(i.sessoes, "sessão", "sessões") to ctx.joinToString(" · ")
}

/** "540 min" + contexto "+60′ goleiros" (ou "no grupo"). */
fun textoMinutos(i: IndicadoresSemana): Pair<String, String> =
    "${i.minutos} min" to (if (i.minutosGoleiro > 0) "+${i.minutosGoleiro}′ goleiros" else "no grupo")

/** "45 %" + "Tático" (sem pilar: "—" + "sem pilar"). */
fun textoPilar(i: IndicadoresSemana): Pair<String, String> =
    if (i.pilarPrincipal == null) "—" to "sem pilar" else "${i.percentualPrincipal} %" to rotuloPilar(i.pilarPrincipal)

// ---------- cabeçalho e dia de jogo ----------

/** "Semana 49 · 30 nov – 6 dez". */
fun tituloDaFaixaSemana(s: SemanaISO): String = "Semana ${s.numero} · ${rotuloPeriodo(s)}"

/** "em casa" / "fora" / "campo neutro" (null sem mando). */
fun rotuloMandoCurto(mando: String?): String? = when (mando) {
    "home" -> "em casa"
    "away" -> "fora"
    "neutral" -> "campo neutro"
    else -> null
}

/** "Jogo contra Atlético Goiano" + "16h00 · em casa" (o período de jogo do dia). */
fun fraseDoJogo(j: Dia): Pair<String, String?> {
    val adv = j.adversario?.trim()?.takeIf { it.isNotEmpty() }
    val titulo = adv?.let { "Jogo contra $it" } ?: "Dia de jogo"
    val det = listOfNotNull(horarioDoJogo(j), rotuloMandoCurto(j.mando)).joinToString(" · ").ifEmpty { null }
    return titulo to det
}

/** Cabeçalho do cartão "Hoje" num dia de treino: "Manhã · Tático · 85 min". */
fun cabecalhoHoje(d: Dia): String {
    val r = resumoDoDiaInteiro(d)
    val partes = mutableListOf<String>()
    if (r.tipo == TipoDia.TREINO) {
        partes += if (d.temPeriodos) d.listaPeriodos.mapNotNull { Periodo.de(it.periodo)?.rotulo }.joinToString(" + ")
        else (periodoEfetivo(d)?.rotulo ?: "Treino")
        if (r.transicao) partes += "Transição" else if (r.pilares.isNotEmpty()) partes += r.rotuloPilares
        if (r.minutos > 0) partes += "${r.minutos} min"
    } else partes += tituloDaLinhaDoDia(d)
    return partes.filter { it.isNotEmpty() }.joinToString(" · ")
}
