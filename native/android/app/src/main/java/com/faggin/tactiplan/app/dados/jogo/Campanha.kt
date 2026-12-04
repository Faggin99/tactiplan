package com.faggin.tactiplan.app.dados.jogo

import kotlin.math.roundToInt

// App 1.1: a CAMPANHA do período na aba Jogos (aproveitamento, gols, sequência dos últimos 5) e a situação
// da análise do adversário no "Próximo jogo". Regras do web/PDF (statsData: pontos 3/1/0, forma = últimos 5).
// Paridade: TactiPlanKit/Campanha.swift (CampanhaTests).

data class Campanha(
    val jogos: Int,
    val vitorias: Int,
    val empates: Int,
    val derrotas: Int,
    val golsPro: Int,
    val golsContra: Int,
    /** % dos pontos disputados (0–100); null sem jogo. */
    val aproveitamento: Int?,
    /** Últimos 5 resultados, do mais ANTIGO ao mais RECENTE (o mais novo fica à direita). */
    val sequencia: List<Resultado>,
) {
    val saldo: Int get() = golsPro - golsContra
}

/** `passados` = os jogos realizados (qualquer ordem). */
fun campanha(passados: List<JogoDaLista>): Campanha {
    val ord = passados.sortedBy { it.data }
    val rs = ord.map { resultadoDo(it.golsFeitos, it.golsSofridos) }
    val v = rs.count { it == Resultado.VITORIA }
    val e = rs.count { it == Resultado.EMPATE }
    val d = rs.count { it == Resultado.DERROTA }
    val aprov = if (rs.isEmpty()) null else ((v * 3 + e) * 100.0 / (rs.size * 3)).roundToInt()
    return Campanha(rs.size, v, e, d, ord.sumOf { it.golsFeitos }, ord.sumOf { it.golsSofridos }, aprov, rs.takeLast(5))
}

/** "8J · 5V 1E 2D". */
fun resumoCampanha(c: Campanha): String = "${c.jogos}J · ${c.vitorias}V ${c.empates}E ${c.derrotas}D"

/** "+3" / "0" / "−2". */
fun textoSaldo(s: Int): String = if (s > 0) "+$s" else if (s < 0) "−${-s}" else "0"

fun rotuloResultadoLongo(r: Resultado): String = when (r) {
    Resultado.VITORIA -> "vitória"
    Resultado.EMPATE -> "empate"
    Resultado.DERROTA -> "derrota"
}

/** Leitura da sequência: "Últimos 5: vitória, vitória, empate, derrota, vitória (o mais recente por último)". */
fun rotuloSequencia(s: List<Resultado>): String =
    if (s.isEmpty()) "Sem jogos realizados"
    else "Últimos ${s.size}: " + s.joinToString(", ") { rotuloResultadoLongo(it) } + " (o mais recente por último)"

/** "faltam 3 dias" / "é hoje" / "é amanhã". */
fun textoFaltam(data: String, hoje: String): String = when (val t = emQuantosDias(data, hoje)) {
    "hoje" -> "é hoje"
    "amanhã" -> "é amanhã"
    else -> if (t.startsWith("em ")) "faltam " + t.removePrefix("em ") else t
}

/** "Análise: 8 de 13 seções" (0 = "Análise do adversário não começou"). */
fun textoAnalise(preenchidas: Int, total: Int = SECOES_ANALISE.size): String =
    if (preenchidas <= 0) "Análise do adversário não começou" else "Análise: $preenchidas de $total seções"

/** Quantas das seções da análise têm algo preenchido (o "8 de 13" do Próximo jogo). */
fun secoesPreenchidas(dados: kotlinx.serialization.json.JsonElement?): Int =
    SECOES_ANALISE.count { secaoPreenchida(dados, it.chave) }
