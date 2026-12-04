package com.faggin.tactiplan.app.dados.elenco

// App 1.1: a faixa de DISPONIBILIDADE do Elenco (igual à Início do web): DM = grupo DM, "Lesionado" ou lesão
// aberta; transição = grupo Transição (fora do DM); disponíveis = o resto. E o SETOR da posição (chip colorido
// GOL/DEF/MEI/ATA na lista). Paridade: TactiPlanKit/Disponibilidade.swift (DisponibilidadeTests).

data class NoDm(val atleta: Atleta, val lesao: Lesao?)

data class Disponibilidade(val disponiveis: Int, val transicao: Int, val dm: List<NoDm>) {
    val total: Int get() = disponiveis + transicao + dm.size
}

fun estaNoDm(a: Atleta, lesoesAtivas: List<Lesao>): Boolean =
    a.grupo == "DM" || a.status == "injured" || lesoesAtivas.any { it.ativa && it.atletaId == a.id }

fun disponibilidade(atletas: List<Atleta>, lesoesAtivas: List<Lesao>): Disponibilidade {
    val dm = atletas.filter { estaNoDm(it, lesoesAtivas) }
    val tr = atletas.count { !estaNoDm(it, lesoesAtivas) && it.grupo == "Transição" }
    val lista = ordenarAtletas(dm, porPosicao = false).map { a -> NoDm(a, lesoesAtivas.firstOrNull { it.ativa && it.atletaId == a.id }) }
    return Disponibilidade(atletas.size - dm.size - tr, tr, lista)
}

/** "18 disponíveis · 2 em transição · 1 no DM". */
fun textoDisponibilidade(d: Disponibilidade): String = listOf(
    "${d.disponiveis} ${if (d.disponiveis == 1) "disponível" else "disponíveis"}",
    "${d.transicao} em transição",
    "${d.dm.size} no DM",
).joinToString(" · ")

/** "volta ~30/12" (null sem previsão). */
fun textoVolta(l: Lesao?): String? {
    val r = l?.retorno?.take(10)?.split('-')?.takeIf { it.size == 3 } ?: return null
    return "volta ~${r[2]}/${r[1]}"
}

enum class Setor(val sigla: String) { GOL("GOL"), DEF("DEF"), MEI("MEI"), ATA("ATA") }

/** Setor da posição (campo e futsal; códigos antigos = sinônimos). null = sem posição conhecida. */
fun setorDaPosicao(p: String?): Setor? = when (p) {
    "GOL", "GR" -> Setor.GOL
    "LD", "DD", "ZAG", "DC", "Z", "LE", "DE", "FIX" -> Setor.DEF
    "VOL", "VOL2", "MC", "MEI", "MD", "ME", "MOF", "M", "ALA-D", "ALA-E" -> Setor.MEI
    "ED", "EE", "CA", "PL", "SA", "A", "PIV" -> Setor.ATA
    else -> null
}
