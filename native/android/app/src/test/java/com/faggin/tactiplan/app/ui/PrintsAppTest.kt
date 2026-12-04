package com.faggin.tactiplan.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.faggin.tactiplan.app.dados.ApiFalsa
import com.faggin.tactiplan.app.dados.Aparelho
import com.faggin.tactiplan.app.dados.CofreSessaoMemoria
import com.faggin.tactiplan.app.dados.ControleSessao
import com.faggin.tactiplan.app.dados.ModoTema
import com.faggin.tactiplan.app.dados.RespostaLogin
import com.faggin.tactiplan.app.dados.clube
import com.faggin.tactiplan.app.dados.conta
import com.faggin.tactiplan.app.dados.elenco.Atleta
import com.faggin.tactiplan.app.dados.jogo.ApiJogo
import com.faggin.tactiplan.app.dados.jogo.AtletaResumo
import com.faggin.tactiplan.app.dados.jogo.Campeonato
import com.faggin.tactiplan.app.dados.jogo.DadosDoJogo
import com.faggin.tactiplan.app.dados.jogo.DiaDoJogo
import com.faggin.tactiplan.app.dados.jogo.JogoDaLista
import com.faggin.tactiplan.app.dados.jogo.SECOES_ANALISE
import com.faggin.tactiplan.app.dados.me
import com.faggin.tactiplan.app.dados.treino.ApiTreinoFalsa
import com.faggin.tactiplan.app.dados.treino.Atividade
import com.faggin.tactiplan.app.dados.treino.Bloco
import com.faggin.tactiplan.app.dados.treino.ConteudoDaAtividade
import com.faggin.tactiplan.app.dados.treino.Dia
import com.faggin.tactiplan.app.dados.treino.Microciclo
import com.faggin.tactiplan.app.dados.treino.NOMES_BLOCOS
import com.faggin.tactiplan.app.dados.treino.SemanaISO
import com.faggin.tactiplan.app.dados.treino.hojeBrasilia
import com.faggin.tactiplan.app.dados.treino.somarDias
import java.io.File
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Prints das abas (1.1, "Prancheta de bolso") para conferência humana, claro e escuro. Só grava com
// PRINTS_DIR definido (PRINTS_DIR=/caminho ./gradlew :app:testDebugUnitTest --tests '*PrintsAppTest*');
// sem a variável os testes são pulados (não contam como falha).
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h1500dp-xxhdpi")
@RunWith(RobolectricTestRunner::class)
class PrintsAppTest {
    @get:Rule val regra = createAndroidComposeRule<ComponentActivity>()
    private val pasta = System.getenv("PRINTS_DIR")
    private val api = ApiFalsa()
    private val controle = ControleSessao(api, CofreSessaoMemoria())

    private fun gravar(nome: String) {
        regra.waitForIdle()
        Thread.sleep(300)
        regra.waitForIdle()
        val raiz = regra.activity.window.decorView
        val img = Bitmap.createBitmap(raiz.width, raiz.height, Bitmap.Config.ARGB_8888)
        raiz.draw(Canvas(img))
        File(pasta!!).mkdirs()
        File(pasta, "$nome.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun esperar(tag: String) =
        regra.waitUntil(8_000) { regra.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    // ---------- dados de exemplo ----------

    private fun at(id: String, titulo: String?, pilar: String?, min: Int, conteudo: String? = null) =
        Atividade(id, tituloNome = titulo, minutos = min,
            conteudos = pilar?.let { listOf(ConteudoDaAtividade(nome = conteudo ?: titulo, dimensao = it)) })

    private fun blocos(vararg ativs: Pair<Int, Atividade>): List<Bloco> = NOMES_BLOCOS.mapIndexed { i, n ->
        Bloco.de("b$i-${ativs.hashCode()}", n, i + 1, ativs.firstOrNull { it.first == i }?.second)
    }

    private fun semana(): Microciclo {
        val s = SemanaISO.de(hojeBrasilia())
        val d = { n: Int -> somarDias(s.segunda, n) }
        val treino = { n: Int, b: List<Bloco> -> Dia(id = "d$n", data = d(n), diaDaSemanaBruto = n + 1, tipoBruto = "training",
            distanciaKm = 5.4, blocos = b, periodo = "manha") }
        val dias = listOf(
            treino(0, blocos(1 to at("a1", "Ativação com bola", "fisico", 15), 2 to at("a2", "Rondo 5x2", "tatico", 20),
                3 to at("a3", "Saída de bola 7x7", "tatico", 35), 4 to at("a4", "Finalização", "tecnico", 20),
                5 to at("a5", "Reflexo e saída", "tecnico", 30))),
            Dia(id = "d1", data = d(1), diaDaSemanaBruto = 2, tipoBruto = "training", periodo = "manha",
                blocos = blocos(0 to at("b1", "Força", "fisico", 40)),
                periodos = listOf(
                    Dia(id = "d1", data = d(1), tipoBruto = "training", periodo = "manha", blocos = blocos(0 to at("b1", "Força", "fisico", 40))),
                    Dia(id = "d1t", data = d(1), tipoBruto = "training", periodo = "tarde",
                        blocos = blocos(2 to at("b2", "Pressão pós-perda", "tatico", 30), 3 to at("b3", "Jogo reduzido 4x4", "tatico", 25),
                            4 to at("b4", "Conversa de grupo", "mental", 15))),
                )),
            treino(2, blocos(1 to at("c1", "Coordenação", "fisico", 15), 2 to at("c2", "Transição 6x4", "tatico", 30),
                3 to at("c3", "Bolas paradas", "tatico", 25))),
            Dia(id = "d3", data = d(3), diaDaSemanaBruto = 4, tipoBruto = "training", periodo = "manha", transicaoBruta = true,
                blocos = blocos(2 to at("t1", "Retorno progressivo", "fisico", 30))),
            treino(4, blocos(1 to at("e1", "Ativação", "fisico", 10), 2 to at("e2", "Ajustes do modelo de jogo", "tatico", 35),
                3 to at("e3", "Bola parada ofensiva", "tatico", 20), 5 to at("e5", "Saídas do gol", "tecnico", 25))),
            Dia(id = "d5", data = d(5), diaDaSemanaBruto = 6, tipoBruto = "match", adversario = "Atlético Goiano",
                mando = "home", horarioJogo = "16:00", blocos = blocos()),
            Dia(id = "d6", data = d(6), diaDaSemanaBruto = 7, tipoBruto = "rest", blocos = blocos()),
        )
        return Microciclo("m1", s.identificador, s.segunda, s.domingo, dias)
    }

    private inner class JogosExemplo : ApiJogo {
        val hoje = hojeBrasilia()
        override suspend fun listarJogos(clubeId: String, inicio: String, fim: String) = listOf(
            JogoDaLista.de("p1", somarDias(hoje, 3), "Atlético Goiano", local = "home", campeonatoId = "k1", rodada = "9"),
            JogoDaLista.de("p2", somarDias(hoje, 10), "Vila Nova", local = "away", campeonatoId = "k1", rodada = "10"),
            JogoDaLista.de("r1", somarDias(hoje, -4), "Goiânia EC", 2, 1, local = "home", campeonatoId = "k1"),
            JogoDaLista.de("r2", somarDias(hoje, -11), "Anápolis FC", 0, 0, local = "away", campeonatoId = "k1"),
            JogoDaLista.de("r3", somarDias(hoje, -18), "Itumbiara", 3, 1, local = "home", campeonatoId = "k1"),
            JogoDaLista.de("r4", somarDias(hoje, -25), "Rio Verde", 1, 2, local = "away", campeonatoId = "k2"),
            JogoDaLista.de("r5", somarDias(hoje, -32), "Aparecidense", 2, 0, local = "home", campeonatoId = "k1"),
            JogoDaLista.de("r6", somarDias(hoje, -39), "Crac", 1, 1, local = "neutral", campeonatoId = "k2"),
        )
        override suspend fun dia(sessaoId: String) = DiaDoJogo(sessaoId, somarDias(hoje, 3), adversario = "Atlético Goiano",
            local = "home", horario = "16:00", localDoJogo = "Estádio Parque do Sabiá", apresentacao = "14:30")
        override suspend fun jogo(sessaoId: String): DadosDoJogo = throw UnsupportedOperationException()
        override suspend fun atletas(clubeId: String) = emptyList<AtletaResumo>()
        override suspend fun campeonatos(clubeId: String) = listOf(Campeonato("k1", "Goiano Sub-20", "2026"), Campeonato("k2", "Copa Centro-Oeste"))
        override suspend fun salvar(sessaoId: String, corpo: JsonObject) {}
        override suspend fun analise(sessaoId: String): JsonObject =
            JsonObject(SECOES_ANALISE.take(8).associate { it.chave to (JsonPrimitive("ok") as JsonElement) })
    }

    private val falsas = FalsasT3().apply {
        atletasLista = mutableListOf(
            Atleta("a1", "Gabriel Rocha", "GOL", 1, grupo = "1", nascimento = "2007-03-01"),
            Atleta("a2", "Lucas Martins", "VOL", 5, grupo = "1", nascimento = "2006-08-12"),
            Atleta("a3", "Kauã Lima", "ZAG", 3, grupo = "DM", lado = "direita"),
            Atleta("a4", "Pedro Henrique", "ZAG", 4, grupo = "1", lado = "esquerda"),
            Atleta("a5", "Matheus Alves", "LD", 2, grupo = "1"),
            Atleta("a6", "João Vitor", "LE", 6, grupo = "1"),
            Atleta("a7", "Enzo Ribeiro", "MEI", 10, grupo = "1"),
            Atleta("a8", "Davi Souza", "VOL2", 8, grupo = "2"),
            Atleta("a9", "Arthur Nunes", "ED", 7, grupo = "1"),
            Atleta("a10", "Bernardo Lopes", "EE", 11, grupo = "Transição"),
            Atleta("a11", "Caio Mendes", "CA", 9, grupo = "1"),
            Atleta("a12", "Samuel Costa", "CA", 19, grupo = "2"),
            Atleta("a13", "Heitor Gomes", "GOL", 12, grupo = "2"),
        )
    }

    private fun abrir(escuro: Boolean, cor: String? = "#166534") {
        assumeTrue(pasta != null)
        regra.activity.getSharedPreferences("tactiplan_prefs", android.content.Context.MODE_PRIVATE).edit()
            .putString(ModoTema.CHAVE_PREFERENCIA, if (escuro) ModoTema.ESCURO.chave else ModoTema.CLARO.chave).commit()
        controle.entrou(RespostaLogin("tpa_1", null, me(conta("w1", "Uberlândia EC",
            clubes = listOf(clube("c1", "Uberlândia EC", cats = listOf("Sub-20"), cor = cor)),
            permissoes = listOf("training:view", "training:edit", "games:view", "games:edit", "stats:view", "athletes:view",
                "athletes:edit", "tactical:view")))))
        val treino = ApiTreinoFalsa().apply { microcicloResposta = semana() }
        val jogos = JogosExemplo()
        val quadro = QuadroFalso().apply {
            val b = lista.first().bruto
            lista.add(com.faggin.tactiplan.app.dados.quadro.Jogada(JsonObject(b + mapOf("id" to JsonPrimitive("p2"),
                "name" to JsonPrimitive("Escanteio curto"), "field_type" to JsonPrimitive("football_7")))))
            lista.add(com.faggin.tactiplan.app.dados.quadro.Jogada(JsonObject(b + mapOf("id" to JsonPrimitive("p3"),
                "name" to JsonPrimitive("Pressão alta no tiro de meta"), "field_type" to JsonPrimitive("futsal")))))
        }
        regra.setContent {
            App(controle, api, Aparelho("android"), google = null, trava = null, versaoInstalada = "1.1.0",
                fabricaTreino = { _, _ -> treino }, fabricaJogo = { _, _ -> jogos }, fabricaT3 = { _, _ -> falsas.servicos() },
                fabricaQuadro = { _, _ -> quadro })
        }
    }

    private fun sufixo(escuro: Boolean) = if (escuro) "escuro" else "claro"

    private fun semanaPrint(escuro: Boolean, cor: String? = "#166534", nome: String = "android-1-semana-${sufixo(escuro)}") {
        abrir(escuro, cor)
        esperar("semana:indicadores")
        gravar(nome)
    }

    private fun jogosPrint(escuro: Boolean) {
        abrir(escuro)
        regra.onNodeWithTag("aba:jogos").performClick()
        esperar("jogos:campanha")
        esperar("jogos:proximo:analise")
        gravar("android-2-jogos-${sufixo(escuro)}")
    }

    private fun elencoPrint(escuro: Boolean, lista: Boolean) {
        abrir(escuro)
        regra.onNodeWithTag("aba:elenco").performClick()
        esperar("elenco:disponibilidade")
        if (lista) { regra.onNodeWithTag("elenco:vista:lista").performClick(); esperar("elenco:atleta:a1") }
        gravar("android-3-elenco-${if (lista) "lista" else "campograma"}-${sufixo(escuro)}")
    }

    private fun maisPrint(escuro: Boolean) {
        abrir(escuro)
        regra.onNodeWithTag("aba:mais").performClick()
        regra.waitForIdle()
        gravar("android-5-mais-${sufixo(escuro)}")
    }

    private fun quadroPrint(escuro: Boolean) {
        abrir(escuro)
        regra.onNodeWithTag("aba:quadro").performClick()
        esperar("quadro:jogada:p3")
        gravar("android-4-quadro-${sufixo(escuro)}")
    }

    @Test fun `quadro claro`() = quadroPrint(false)
    @Test fun `quadro escuro`() = quadroPrint(true)
    @Test fun `semana claro`() = semanaPrint(false)
    @Test fun `semana escuro`() = semanaPrint(true)
    @Test fun `semana sem cor do clube`() = semanaPrint(false, null, "android-1-semana-marinho")
    @Test fun `jogos claro`() = jogosPrint(false)
    @Test fun `jogos escuro`() = jogosPrint(true)
    @Test fun `elenco campograma claro`() = elencoPrint(false, false)
    @Test fun `elenco lista claro`() = elencoPrint(false, true)
    @Test fun `elenco lista escuro`() = elencoPrint(true, true)
    @Test fun `mais claro`() = maisPrint(false)
    @Test fun `mais escuro`() = maisPrint(true)
}
