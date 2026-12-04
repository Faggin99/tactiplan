package com.faggin.tactiplan.app.dados

import com.faggin.tactiplan.app.dados.elenco.Atleta
import com.faggin.tactiplan.app.dados.elenco.Lesao
import com.faggin.tactiplan.app.dados.elenco.Setor
import com.faggin.tactiplan.app.dados.elenco.disponibilidade
import com.faggin.tactiplan.app.dados.elenco.setorDaPosicao
import com.faggin.tactiplan.app.dados.elenco.textoDisponibilidade
import com.faggin.tactiplan.app.dados.elenco.textoVolta
import com.faggin.tactiplan.app.dados.jogo.JogoDaLista
import com.faggin.tactiplan.app.dados.jogo.Resultado
import com.faggin.tactiplan.app.dados.jogo.SECOES_ANALISE
import com.faggin.tactiplan.app.dados.jogo.campanha
import com.faggin.tactiplan.app.dados.jogo.resumoCampanha
import com.faggin.tactiplan.app.dados.jogo.secoesPreenchidas
import com.faggin.tactiplan.app.dados.jogo.textoAnalise
import com.faggin.tactiplan.app.dados.jogo.textoFaltam
import com.faggin.tactiplan.app.dados.jogo.textoSaldo
import com.faggin.tactiplan.app.dados.treino.Atividade
import com.faggin.tactiplan.app.dados.treino.Bloco
import com.faggin.tactiplan.app.dados.treino.ConteudoDaAtividade
import com.faggin.tactiplan.app.dados.treino.Dia
import com.faggin.tactiplan.app.dados.treino.SemanaISO
import com.faggin.tactiplan.app.dados.treino.TipoDia
import com.faggin.tactiplan.app.dados.treino.atividadesDoDia
import com.faggin.tactiplan.app.dados.treino.cabecalhoHoje
import com.faggin.tactiplan.app.dados.treino.chipsDoDia
import com.faggin.tactiplan.app.dados.treino.fraseDoJogo
import com.faggin.tactiplan.app.dados.treino.indicadoresDaSemana
import com.faggin.tactiplan.app.dados.treino.quadroDaSemana
import com.faggin.tactiplan.app.dados.treino.rotuloColunaQuadro
import com.faggin.tactiplan.app.dados.treino.textoMinutos
import com.faggin.tactiplan.app.dados.treino.textoPilar
import com.faggin.tactiplan.app.dados.treino.textoSessoes
import com.faggin.tactiplan.app.dados.treino.tituloDaFaixaSemana
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// App 1.1: quadro/indicadores da semana, campanha dos jogos e disponibilidade do elenco.
// Os MESMOS casos de TactiPlanKitTests/PainelTests.swift (paridade).

private fun at(id: String, titulo: String?, pilar: String?, min: Int, conteudo: String? = null) =
    Atividade(id, tituloNome = titulo, minutos = min,
        conteudos = if (pilar == null && conteudo == null) null else listOf(ConteudoDaAtividade(nome = conteudo, dimensao = pilar)))

private fun b(nome: String, ordem: Int, a: Atividade? = null) = Bloco.de("b$ordem", nome, ordem, a)

private val SEG = Dia(id = "d1", data = "2026-11-30", tipoBruto = "training", periodo = "manha", blocos = listOf(
    b("Academia", 1), b("Ativação", 2, at("a1", "Ativação com bola", "fisico", 15)),
    b("Atividade 1", 3, at("a2", "Rondo 5x2", "tatico", 20)), b("Atividade 2", 4, at("a3", null, "tatico", 30, "Saída de bola")),
    b("Atividade 3", 5, at("a4", "Finalização", "tecnico", 20)), b("Treino de goleiro", 6, at("a5", "Reflexo", "tecnico", 30)),
))
private val TER = Dia(id = "d2", data = "2026-12-01", tipoBruto = "training", periodo = "manha", blocos = listOf(b("Academia", 1, at("c1", "Força", "fisico", 40))),
    periodos = listOf(
        Dia(id = "d2", data = "2026-12-01", tipoBruto = "training", periodo = "manha", blocos = listOf(b("Academia", 1, at("c1", "Força", "fisico", 40)))),
        Dia(id = "d2t", data = "2026-12-01", tipoBruto = "training", periodo = "tarde", blocos = listOf(b("Atividade 1", 3, at("c2", "Pressão", "tatico", 30)))),
    ))
private val QUA = Dia(id = "d3", data = "2026-12-02", tipoBruto = "training", periodo = "manha", transicaoBruta = true,
    blocos = listOf(b("Atividade 1", 3, at("t1", "Retorno", "fisico", 30))))
private val QUI = Dia(id = null, data = "2026-12-03", blocos = listOf(b("Atividade 1", 3, Atividade("vazia"))))
private val SAB = Dia(id = "d5", data = "2026-12-05", tipoBruto = "match", adversario = "Atlético Goiano", mando = "away", horarioJogo = "16:00")
private val DOM = Dia(id = "d6", data = "2026-12-06", tipoBruto = "rest")
private val SEMANA = listOf(SEG, TER, QUA, QUI, Dia(data = "2026-12-04"), SAB, DOM)

class PainelSemanaTest {
    @Test fun `atividades do dia - titulo, conteudo, goleiro, vazia fora`() {
        val l = atividadesDoDia(SEG)
        assertEquals(listOf("Ativação com bola", "Rondo 5x2", "Saída de bola", "Finalização", "Reflexo"), l.map { it.titulo })
        assertEquals(listOf(false, false, false, false, true), l.map { it.goleiro })
        assertEquals("tatico", l[2].pilar)
        assertTrue(atividadesDoDia(QUI).isEmpty())
        assertEquals(listOf("Manhã", "Tarde"), atividadesDoDia(TER).map { it.periodo })
        assertTrue(atividadesDoDia(QUA).single().transicao)
    }

    @Test fun `chips - ate 3 sem goleiro e quantos sobram`() {
        val c = chipsDoDia(SEG)
        assertEquals(listOf("Ativação com bola", "Rondo 5x2", "Saída de bola"), c.atividades.map { it.titulo })
        assertEquals(1, c.mais)
    }

    @Test fun `quadro da semana - imas, jogo, folga, vazio e transicao`() {
        val q = quadroDaSemana(SEMANA)
        assertEquals(listOf("fisico", "tatico", "tatico", "tecnico"), q[0].imas)
        assertEquals(85, q[0].minutos)
        assertEquals(listOf("SEG", "30"), listOf(q[0].sigla, q[0].numero))
        assertEquals(listOf("fisico", "tatico"), q[1].imas)
        assertEquals(70, q[1].minutos)
        assertTrue(q[2].transicao)
        assertEquals(0, q[2].minutos)
        assertTrue(q[3].vazio)
        assertEquals(TipoDia.JOGO, q[5].tipo)
        assertEquals("Atlético Goiano", q[5].jogo?.adversario)
        assertEquals(TipoDia.DESCANSO, q[6].tipo)
        assertEquals("Segunda, 30/11: 4 atividades, 85 min", rotuloColunaQuadro(q[0]))
        assertEquals("Sábado, 05/12: jogo contra Atlético Goiano", rotuloColunaQuadro(q[5]))
        assertEquals("Quinta, 03/12: nada planejado", rotuloColunaQuadro(q[3]))
    }

    @Test fun `indicadores - sessoes por periodo, sem transicao, goleiro a parte, pilar principal`() {
        val i = indicadoresDaSemana(SEMANA)
        assertEquals(3, i.sessoes)
        assertEquals(2, i.dias)
        assertEquals(1, i.jogos)
        assertEquals(155, i.minutos)
        assertEquals(30, i.minutosGoleiro)
        assertEquals(listOf("tatico" to 80, "fisico" to 55, "tecnico" to 20), i.minutosPorPilar)
        assertEquals("tatico", i.pilarPrincipal)
        assertEquals(52, i.percentualPrincipal)
        assertEquals("3 sessões" to "em 2 dias · 1 jogo", textoSessoes(i))
        assertEquals("155 min" to "+30′ goleiros", textoMinutos(i))
        assertEquals("52 %" to "Tático", textoPilar(i))
        val vazia = indicadoresDaSemana(listOf(DOM))
        assertEquals("0 sessões" to "nenhum dia", textoSessoes(vazia))
        assertEquals("—" to "sem pilar", textoPilar(vazia))
        assertEquals("0 min" to "no grupo", textoMinutos(vazia))
    }

    @Test fun `faixa, jogo e cabecalho do hoje`() {
        assertEquals("Semana 49 · 30 nov – 6 dez", tituloDaFaixaSemana(SemanaISO.de("2026-12-03")))
        assertEquals("Jogo contra Atlético Goiano" to "16h00 · fora", fraseDoJogo(SAB))
        assertEquals("Dia de jogo" to null, fraseDoJogo(Dia(data = "2026-12-05", tipoBruto = "match")))
        assertEquals("Manhã · Tático · 85 min", cabecalhoHoje(SEG))
        assertEquals("Manhã + Tarde · Físico · 70 min", cabecalhoHoje(TER))
        assertEquals("Manhã · Transição", cabecalhoHoje(QUA))
        assertEquals("Descanso", cabecalhoHoje(DOM))
    }
}

class CampanhaTest {
    private fun j(id: String, data: String, f: Int, s: Int) = JogoDaLista.de(id, data, "X", f, s)

    @Test fun `aproveitamento, gols, saldo e sequencia dos ultimos 5 em ordem`() {
        val c = campanha(listOf(j("6", "2026-11-28", 2, 1), j("1", "2026-10-01", 0, 3), j("2", "2026-10-10", 1, 1),
            j("3", "2026-10-20", 3, 0), j("4", "2026-11-01", 1, 2), j("5", "2026-11-15", 2, 2)))
        assertEquals(6, c.jogos)
        assertEquals(listOf(2, 2, 2), listOf(c.vitorias, c.empates, c.derrotas))
        assertEquals(9, c.golsPro)
        assertEquals(9, c.golsContra)
        assertEquals(0, c.saldo)
        assertEquals(44, c.aproveitamento) // 8 de 18
        assertEquals(listOf(Resultado.EMPATE, Resultado.VITORIA, Resultado.DERROTA, Resultado.EMPATE, Resultado.VITORIA), c.sequencia)
        assertEquals("6J · 2V 2E 2D", resumoCampanha(c))
        assertNull(campanha(emptyList()).aproveitamento)
        assertEquals(listOf("+3", "0", "−2"), listOf(textoSaldo(3), textoSaldo(0), textoSaldo(-2)))
    }

    @Test fun `faltam e analise`() {
        assertEquals("faltam 3 dias", textoFaltam("2026-12-06", "2026-12-03"))
        assertEquals("é amanhã", textoFaltam("2026-12-04", "2026-12-03"))
        assertEquals("é hoje", textoFaltam("2026-12-03", "2026-12-03"))
        assertEquals("Análise: 8 de 13 seções", textoAnalise(8, 13))
        assertEquals("Análise do adversário não começou", textoAnalise(0, 13))
        val dados = JsonObject(mapOf(SECOES_ANALISE[0].chave to JsonPrimitive("ok"), SECOES_ANALISE[1].chave to JsonArray(emptyList()),
            "fontes" to JsonObject(mapOf(SECOES_ANALISE[2].chave to JsonPrimitive("vídeo")))))
        assertEquals(2, secoesPreenchidas(dados))
        assertEquals(0, secoesPreenchidas(null))
    }
}

class DisponibilidadeTest {
    @Test fun `DM por grupo, status ou lesao aberta, transicao e disponiveis`() {
        val atletas = listOf(Atleta("a", "Bruno"), Atleta("b", "Ana", grupo = "DM"), Atleta("c", "Caio", status = "injured"),
            Atleta("d", "Davi", grupo = "Transição"), Atleta("e", "Enzo", grupo = "1"), Atleta("f", "Fábio", grupo = "Transição"))
        val lesoes = listOf(Lesao("l1", "f", "Entorse", retorno = "2026-12-30"), Lesao("l2", "e", "Antiga", resolvida = "2026-10-01"))
        val d = disponibilidade(atletas, lesoes)
        assertEquals(listOf("Ana", "Caio", "Fábio"), d.dm.map { it.atleta.nome })
        assertEquals(1, d.transicao)
        assertEquals(2, d.disponiveis)
        assertEquals("2 disponíveis · 1 em transição · 3 no DM", textoDisponibilidade(d))
        assertEquals("volta ~30/12", textoVolta(d.dm[2].lesao))
        assertNull(textoVolta(null))
    }

    @Test fun `setor da posicao`() {
        assertEquals(Setor.GOL, setorDaPosicao("GOL"))
        assertEquals(Setor.DEF, setorDaPosicao("ZAG"))
        assertEquals(Setor.DEF, setorDaPosicao("FIX"))
        assertEquals(Setor.MEI, setorDaPosicao("VOL2"))
        assertEquals(Setor.MEI, setorDaPosicao("ALA-D"))
        assertEquals(Setor.ATA, setorDaPosicao("PIV"))
        assertNull(setorDaPosicao(null))
    }
}

class MiniaturaJogadaTest {
    @Test fun `sigla do formato do campo`() {
        assertEquals("F11", com.faggin.tactiplan.app.dados.quadro.siglaDoCampo("football_11"))
        assertEquals("F7", com.faggin.tactiplan.app.dados.quadro.siglaDoCampo("football_7"))
        assertEquals("Futsal", com.faggin.tactiplan.app.dados.quadro.siglaDoCampo("futsal"))
        assertEquals("F11", com.faggin.tactiplan.app.dados.quadro.siglaDoCampo(null))
    }
}
