import Testing
@testable import TactiPlanKit

// App 1.1: quadro/indicadores da semana, campanha dos jogos e disponibilidade do elenco.
// Os MESMOS casos de dados/PainelTest.kt (Android).

private func at(_ id: String, _ titulo: String?, _ pilar: String?, _ min: Int, conteudo: String? = nil) -> Atividade {
    Atividade(id: id, tituloNome: titulo, minutos: min,
              conteudos: (pilar == nil && conteudo == nil) ? nil : [ConteudoDaAtividade(id: nil, nome: conteudo, dimensao: pilar)])
}

private func b(_ nome: String, _ ordem: Int, _ a: Atividade? = nil) -> Bloco { Bloco(id: "b\(ordem)", nome: nome, ordem: ordem, atividade: a) }

private let SEG = Dia(id: "d1", data: "2026-11-30", diaDaSemana: 1, tipoBruto: "training", blocos: [
    b("Academia", 1), b("Ativação", 2, at("a1", "Ativação com bola", "fisico", 15)),
    b("Atividade 1", 3, at("a2", "Rondo 5x2", "tatico", 20)), b("Atividade 2", 4, at("a3", nil, "tatico", 30, conteudo: "Saída de bola")),
    b("Atividade 3", 5, at("a4", "Finalização", "tecnico", 20)), b("Treino de goleiro", 6, at("a5", "Reflexo", "tecnico", 30)),
], periodo: "manha")
private let TER = Dia(id: "d2", data: "2026-12-01", diaDaSemana: 2, tipoBruto: "training", blocos: [b("Academia", 1, at("c1", "Força", "fisico", 40))],
                      periodo: "manha", periodos: [
    Dia(id: "d2", data: "2026-12-01", diaDaSemana: 2, tipoBruto: "training", blocos: [b("Academia", 1, at("c1", "Força", "fisico", 40))], periodo: "manha"),
    Dia(id: "d2t", data: "2026-12-01", diaDaSemana: 2, tipoBruto: "training", blocos: [b("Atividade 1", 3, at("c2", "Pressão", "tatico", 30))], periodo: "tarde"),
])
private let QUA = Dia(id: "d3", data: "2026-12-02", diaDaSemana: 3, tipoBruto: "training",
                      blocos: [b("Atividade 1", 3, at("t1", "Retorno", "fisico", 30))], periodo: "manha", treinoTransicao: true)
private let QUI = Dia(id: nil, data: "2026-12-03", diaDaSemana: 4, blocos: [b("Atividade 1", 3, Atividade(id: "vazia"))])
private let SAB = Dia(id: "d5", data: "2026-12-05", diaDaSemana: 6, tipoBruto: "match", adversario: "Atlético Goiano", mando: "away", horario: "16:00")
private let DOM = Dia(id: "d6", data: "2026-12-06", diaDaSemana: 7, tipoBruto: "rest")
private let SEMANA = [SEG, TER, QUA, QUI, Dia(data: "2026-12-04", diaDaSemana: 5), SAB, DOM]

@Suite struct PainelSemanaTests {
    @Test func `atividades do dia - titulo, conteudo, goleiro, vazia fora`() {
        let l = atividadesDoDia(SEG)
        #expect(l.map(\.titulo) == ["Ativação com bola", "Rondo 5x2", "Saída de bola", "Finalização", "Reflexo"])
        #expect(l.map(\.goleiro) == [false, false, false, false, true])
        #expect(l[2].pilar == "tatico")
        #expect(atividadesDoDia(QUI).isEmpty)
        #expect(atividadesDoDia(TER).map(\.periodo) == ["Manhã", "Tarde"])
        #expect(atividadesDoDia(QUA).first?.transicao == true)
    }

    @Test func `chips - ate 3 sem goleiro e quantos sobram`() {
        let c = chipsDoDia(SEG)
        #expect(c.atividades.map(\.titulo) == ["Ativação com bola", "Rondo 5x2", "Saída de bola"])
        #expect(c.mais == 1)
    }

    @Test func `quadro da semana - imas, jogo, folga, vazio e transicao`() {
        let q = quadroDaSemana(SEMANA)
        #expect(q[0].imas == ["fisico", "tatico", "tatico", "tecnico"])
        #expect(q[0].minutos == 85)
        #expect([q[0].sigla, q[0].numero] == ["SEG", "30"])
        #expect(q[1].imas == ["fisico", "tatico"])
        #expect(q[1].minutos == 70)
        #expect(q[2].transicao)
        #expect(q[2].minutos == 0)
        #expect(q[3].vazio)
        #expect(q[5].tipo == .jogo)
        #expect(q[5].jogo?.adversario == "Atlético Goiano")
        #expect(q[6].tipo == .descanso)
        #expect(rotuloColunaQuadro(q[0]) == "Segunda, 30/11: 4 atividades, 85 min")
        #expect(rotuloColunaQuadro(q[5]) == "Sábado, 05/12: jogo contra Atlético Goiano")
        #expect(rotuloColunaQuadro(q[3]) == "Quinta, 03/12: nada planejado")
    }

    @Test func `indicadores - sessoes por periodo, sem transicao, goleiro a parte, pilar principal`() {
        let i = indicadoresDaSemana(SEMANA)
        #expect(i.sessoes == 3)
        #expect(i.dias == 2)
        #expect(i.jogos == 1)
        #expect(i.minutos == 155)
        #expect(i.minutosGoleiro == 30)
        #expect(i.minutosPorPilar == [PilarMinutos("tatico", 80), PilarMinutos("fisico", 55), PilarMinutos("tecnico", 20)])
        #expect(i.pilarPrincipal == "tatico")
        #expect(i.percentualPrincipal == 52)
        #expect(textoSessoes(i) == ("3 sessões", "em 2 dias · 1 jogo"))
        #expect(textoMinutos(i) == ("155 min", "+30′ goleiros"))
        #expect(textoPilar(i) == ("52 %", "Tático"))
        let vazia = indicadoresDaSemana([DOM])
        #expect(textoSessoes(vazia) == ("0 sessões", "nenhum dia"))
        #expect(textoPilar(vazia) == ("—", "sem pilar"))
        #expect(textoMinutos(vazia) == ("0 min", "no grupo"))
    }

    @Test func `faixa, jogo e cabecalho do hoje`() {
        #expect(tituloDaFaixaSemana(SemanaISO(data: "2026-12-03")) == "Semana 49 · 30 nov – 6 dez")
        #expect(fraseDoJogo(SAB) == ("Jogo contra Atlético Goiano", "16h00 · fora"))
        let semNome = fraseDoJogo(Dia(data: "2026-12-05", diaDaSemana: 6, tipoBruto: "match"))
        #expect(semNome.titulo == "Dia de jogo")
        #expect(semNome.detalhe == nil)
        #expect(cabecalhoHoje(SEG) == "Manhã · Tático · 85 min")
        #expect(cabecalhoHoje(TER) == "Manhã + Tarde · Físico · 70 min")
        #expect(cabecalhoHoje(QUA) == "Manhã · Transição")
        #expect(cabecalhoHoje(DOM) == "Descanso")
    }
}

@Suite struct CampanhaTests {
    private func j(_ id: String, _ data: String, _ f: Int, _ s: Int) -> JogoDaLista {
        JogoDaLista(sessaoId: id, data: data, adversario: "X", golsFeitos: f, golsSofridos: s)
    }

    @Test func `aproveitamento, gols, saldo e sequencia dos ultimos 5 em ordem`() {
        let c = campanha([j("6", "2026-11-28", 2, 1), j("1", "2026-10-01", 0, 3), j("2", "2026-10-10", 1, 1),
                          j("3", "2026-10-20", 3, 0), j("4", "2026-11-01", 1, 2), j("5", "2026-11-15", 2, 2)])
        #expect(c.jogos == 6)
        #expect([c.vitorias, c.empates, c.derrotas] == [2, 2, 2])
        #expect(c.golsPro == 9)
        #expect(c.golsContra == 9)
        #expect(c.saldo == 0)
        #expect(c.aproveitamento == 44)
        #expect(c.sequencia == [.empate, .vitoria, .derrota, .empate, .vitoria])
        #expect(resumoCampanha(c) == "6J · 2V 2E 2D")
        #expect(campanha([]).aproveitamento == nil)
        #expect([textoSaldo(3), textoSaldo(0), textoSaldo(-2)] == ["+3", "0", "−2"])
    }

    @Test func `faltam e analise`() {
        #expect(textoFaltam("2026-12-06", hoje: "2026-12-03") == "faltam 3 dias")
        #expect(textoFaltam("2026-12-04", hoje: "2026-12-03") == "é amanhã")
        #expect(textoFaltam("2026-12-03", hoje: "2026-12-03") == "é hoje")
        #expect(textoAnalise(8, total: 13) == "Análise: 8 de 13 seções")
        #expect(textoAnalise(0, total: 13) == "Análise do adversário não começou")
        let dados = Json.objeto([SECOES_ANALISE[0].chave: .texto("ok"), SECOES_ANALISE[1].chave: .lista([]),
                                 "fontes": .objeto([SECOES_ANALISE[2].chave: .texto("vídeo")])])
        #expect(secoesPreenchidas(dados) == 2)
        #expect(secoesPreenchidas(nil) == 0)
    }
}

@Suite struct DisponibilidadeTests {
    @Test func `DM por grupo, status ou lesao aberta, transicao e disponiveis`() {
        let atletas = [Atleta(id: "a", nome: "Bruno"), Atleta(id: "b", nome: "Ana", grupo: "DM"), Atleta(id: "c", nome: "Caio", status: "injured"),
                       Atleta(id: "d", nome: "Davi", grupo: "Transição"), Atleta(id: "e", nome: "Enzo", grupo: "1"),
                       Atleta(id: "f", nome: "Fábio", grupo: "Transição")]
        let lesoes = [Lesao(id: "l1", atletaId: "f", tipo: "Entorse", retornoPrevisto: "2026-12-30"),
                      Lesao(id: "l2", atletaId: "e", tipo: "Antiga", resolvidaEm: "2026-10-01")]
        let d = disponibilidade(atletas, lesoesAtivas: lesoes)
        #expect(d.dm.map(\.atleta.nome) == ["Ana", "Caio", "Fábio"])
        #expect(d.transicao == 1)
        #expect(d.disponiveis == 2)
        #expect(textoDisponibilidade(d) == "2 disponíveis · 1 em transição · 3 no DM")
        #expect(textoVolta(d.dm[2].lesao) == "volta ~30/12")
        #expect(textoVolta(nil) == nil)
    }

    @Test func `setor da posicao`() {
        #expect(setorDaPosicao("GOL") == .gol)
        #expect(setorDaPosicao("ZAG") == .def)
        #expect(setorDaPosicao("FIX") == .def)
        #expect(setorDaPosicao("VOL2") == .mei)
        #expect(setorDaPosicao("ALA-D") == .mei)
        #expect(setorDaPosicao("PIV") == .ata)
        #expect(setorDaPosicao(nil) == nil)
    }
}

@Suite struct MiniaturaJogadaTests {
    @Test func `sigla do formato do campo`() {
        #expect(siglaDoCampo("football_11") == "F11")
        #expect(siglaDoCampo("football_7") == "F7")
        #expect(siglaDoCampo("futsal") == "Futsal")
        #expect(siglaDoCampo(nil) == "F11")
    }
}
