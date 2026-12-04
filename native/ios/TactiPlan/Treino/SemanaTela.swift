import SwiftUI
import TactiPlanKit

// 1.1 ("Prancheta de bolso"): faixa do clube com o QUADRO DA SEMANA (ímãs por pilar) e os indicadores,
// cartão "Hoje" com uma linha por atividade, ações com nome e a Programação com chips (PainelSemanaIOS.swift).
// Aba Semana (T1): a grade 7 × 6 do web vira lista de 7 dias. Pílulas da semana (‹ 19–25 out ›,
// "Hoje"), herói do dia de hoje (tempo, pilar predominante POR TEMPO, tema do mês), uma linha por
// dia (tipo, pilar, barra dos pilares, minutos, distância ideal, 📎) e o PDF da semana.
// 27/11: clipe "Arquivos da semana" (com o número) na barra; dia de jogo com os dois escudos (mandante primeiro)
// e o horário; "+N′ gol" ao lado do total; treino de transição "Manhã · Transição".
// Puxar para atualizar. A regra toda vem do Kit (Semana.swift).
//
// Categoria: o planejamento do web é POR CLUBE (microciclo sem categoria — 0 de 22 em produção
// têm categoria, e o ensure nem grava). Um seletor de categoria aqui esconderia a semana inteira,
// então ele NÃO entra enquanto o web não separar treino por categoria.

@MainActor
final class SemanaModelo: ObservableObject {
    enum Estado: Equatable { case carregando, pronto, erro(String) }

    @Published private(set) var semana: SemanaISO
    @Published private(set) var dias: [Dia] = []
    @Published private(set) var estado: Estado = .carregando
    @Published private(set) var tema: TemaDoMes?
    /// Arquivos da semana (material da comissão; o número vai no clipe da barra).
    @Published private(set) var arquivosSemana: [ArquivoSemana] = []

    let servico: ServicoTreino
    let clubeId: String
    let aoSessaoAcabar: (Error) -> Bool
    private var cache: [String: Microciclo?] = [:]

    init(servico: ServicoTreino, clubeId: String, aoSessaoAcabar: @escaping (Error) -> Bool) {
        self.servico = servico
        self.clubeId = clubeId
        self.aoSessaoAcabar = aoSessaoAcabar
        semana = SemanaISO(data: hojeBrasilia())
        dias = diasDaSemana(nil, semana)
    }

    var hoje: String { hojeBrasilia() }
    var ehSemanaAtual: Bool { semana.contem(hoje) }

    func carregar(forcar: Bool = false) async {
        let s = semana
        if !forcar, let m = cache[s.identificador] {
            dias = diasDaSemana(m, s)
            estado = .pronto
            await carregarArquivos()
            return
        }
        if dias.allSatisfy({ $0.id == nil }) || !forcar { estado = .carregando }
        do {
            let m = try await servico.api.microciclo(semana: s.identificador, clubeId: clubeId)
            guard s == semana else { return }
            cache[s.identificador] = .some(m)
            dias = diasDaSemana(m, s)
            estado = .pronto
        } catch is CancellationError {
            return
        } catch {
            if aoSessaoAcabar(error) { return }
            guard s == semana else { return }
            estado = .erro(mensagemDeErro(error))
        }
        // Tema do mês e arquivos da semana: melhor esforço (somem se falhar).
        let mes = String(s.segunda.prefix(7))
        tema = try? await servico.api.temaDoMes(mes: mes, clubeId: clubeId)
        await carregarArquivos()
    }

    /// Arquivos da semana em uso (melhor esforço; a folha recarrega depois de enviar/apagar).
    func carregarArquivos() async {
        let s = semana
        guard let l = try? await servico.api.arquivosDaSemana(semana: s.identificador, clubeId: clubeId), s == semana else { return }
        arquivosSemana = l
    }

    func ir(_ n: Int) {
        semana = n == 0 ? SemanaISO(data: hoje) : semana.somando(semanas: n)
        arquivosSemana = []
        dias = diasDaSemana(cache[semana.identificador] ?? nil, semana)
        Task { await carregar() }
    }

    /// Depois de salvar no Dia: esquece a semana em cache e recarrega.
    func invalidar() async {
        cache.removeValue(forKey: semana.identificador)
        await carregar(forcar: true)
    }

    func dia(_ data: String) -> Dia? { dias.first { $0.data == data } }
}

struct SemanaTela: View {
    @EnvironmentObject private var app: AppEstado
    let sessao: Sessao
    let contexto: ContextoClube
    @StateObject private var modelo: SemanaModelo
    @StateObject private var exportar: ExportadorRelatorio
    @Environment(\.tema) private var tema
    @State private var verArquivos = false

    init(sessao: Sessao, contexto: ContextoClube, servico: ServicoTreino, aoSessaoAcabar: @escaping (Error) -> Bool) {
        self.sessao = sessao
        self.contexto = contexto
        _modelo = StateObject(wrappedValue: SemanaModelo(servico: servico, clubeId: contexto.clube?.id ?? "",
                                                         aoSessaoAcabar: aoSessaoAcabar))
        _exportar = StateObject(wrappedValue: ExportadorRelatorio(servico: servico, aoSessaoAcabar: aoSessaoAcabar))
    }

    /// Navegação programática (cartão "Hoje" e colunas do quadro).
    @State private var abrirData: String?
    @State private var abrirDiaAtivo = false
    @State private var abrirJogoId: String?
    @State private var abrirJogoAtivo = false

    private var temFaixa: Bool { contexto.clube != nil && contexto.pode("training:view") }

    var body: some View {
        TelaGrande(ABA_SEMANA.rotulo, subtitulo: contexto.clube?.nome, aoAtualizar: { await modelo.carregar(forcar: true) }) {
            FaixasDoTopo(contexto: contexto, sessao: sessao)
            if contexto.clube == nil {
                Cartao { EstadoVazio(icone: "sportscourt", titulo: "Nenhum clube ainda",
                                     texto: "Quando o clube for cadastrado, a semana de treinos aparece aqui.") }
            } else if !contexto.pode("training:view") {
                Cartao { EstadoVazio(icone: "lock", titulo: "Sem acesso aos treinos",
                                     texto: "Peça ao responsável pela equipe a permissão de ver treinos.") }
            } else {
                acoes
                conteudo
            }
        }
        .faixa(temFaixa) {
            FaixaSemana(clube: contexto.clube, semana: modelo.semana, colunas: quadroDaSemana(modelo.dias),
                        indicadores: carregandoSemana || erroSemana ? nil : indicadoresDaSemana(modelo.dias),
                        hoje: modelo.hoje, carregando: carregandoSemana, foraDeHoje: !modelo.ehSemanaAtual,
                        mudarSemana: { modelo.ir($0) },
                        abrirDia: { data in abrirData = data; abrirDiaAtivo = true })
        }
        .task { await modelo.carregar() }
        .modifier(ApresentacaoRelatorio(exportar: exportar))
        .sheet(isPresented: $verArquivos) {
            ArquivosSemanaFolha(modelo: modelo, podeEditar: contexto.podeEditar("training:edit"), base: app.base)
                .environment(\.tema, tema)
                .environmentObject(app)
        }
        .navigationDestination(isPresented: $abrirDiaAtivo) {
            if let data = abrirData, let d = modelo.dia(data) { destino(d) }
        }
        .navigationDestination(isPresented: $abrirJogoAtivo) {
            if let id = abrirJogoId {
                JogoTela(sessaoId: id, sessao: sessao, contexto: contexto,
                         servico: app.servicoJogo(sessao, contexto), treino: modelo.servico,
                         fila: app.filaJogos(sessao.me.usuario.id), aoSessaoAcabar: modelo.aoSessaoAcabar)
            }
        }
    }

    private var carregandoSemana: Bool {
        modelo.estado == .carregando && modelo.dias.allSatisfy { $0.id == nil }
    }

    private var erroSemana: Bool {
        if case .erro = modelo.estado { return true }
        return false
    }

    /// Ações do topo com NOME (antes: 3 ícones soltos na barra).
    private var acoes: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                if contexto.pode("stats:view") {
                    NavigationLink {
                        EstatisticasTela(sessao: sessao, contexto: contexto, api: app.apiEstatisticas(sessao, contexto),
                                         treino: app.servicoTreino(sessao, contexto), jogos: false,
                                         aoSessaoAcabar: { [token = sessao.token] e in app.controle.tratarErro(e, token: token) })
                    } label: { PilulaAcao(rotulo: "Estatísticas", icone: "chart.bar.xaxis") }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Estatísticas de treino")
                }
                Button { verArquivos = true } label: {
                    PilulaAcao(rotulo: "Arquivos", icone: "paperclip", contador: modelo.arquivosSemana.count)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(rotuloArquivosSemana(modelo.arquivosSemana.count))
                if podeExportarSemana {
                    Button { exportarSemana() } label: {
                        PilulaAcao(rotulo: "Exportar", icone: "doc.richtext", ocupado: exportar.ocupado)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(exportar.ocupado ? "Gerando o PDF" : "Exportar a semana em PDF")
                    .disabled(exportar.ocupado)
                }
            }
            .padding(.vertical, 2)
        }
    }

    private var podeExportarSemana: Bool {
        contexto.clube != nil && contexto.pode("stats:view") && !(contexto.conta.somenteLeitura ?? false)
    }

    private func exportarSemana() {
        guard let clube = contexto.clube else { return }
        exportar.iniciar(tipo: "semana", corpo: corpoRelatorioSemana(modelo.semana, clubeId: clube.id),
                         nome: nomePdfDaSemana(modelo.semana, clube: clube.nome), usuarioId: sessao.me.usuario.id)
    }

    @ViewBuilder
    private var conteudo: some View {
        switch modelo.estado {
        case .carregando where modelo.dias.allSatisfy({ $0.id == nil }):
            ForEach(0..<4, id: \.self) { _ in EsqueletoLinha() }
        case .erro(let msg):
            Cartao {
                EstadoVazio(icone: "exclamationmark.triangle", titulo: TITULO_ERRO_SEMANA, texto: msg,
                            acao: ("Tentar de novo", { Task { await modelo.carregar(forcar: true) } }))
            }
        default:
            if modelo.ehSemanaAtual, let d = modelo.dia(modelo.hoje) {
                CartaoHoje(dia: d, clube: contexto.clube, tema: modelo.tema,
                           abrirDia: { abrirData = d.data; abrirDiaAtivo = true },
                           abrirJogo: contexto.pode("games:view") ? { id in abrirJogoId = id; abrirJogoAtivo = true } : nil)
            } else if let frase = modelo.tema?.frase {
                FaixaTom(icone: "target", texto: frase, tom: .info)
            }
            CartaoSecao("Programação", icone: "calendar",
                        preenchimento: EdgeInsets(top: 12, leading: 14, bottom: 4, trailing: 14)) {
                ForEach(Array(modelo.dias.enumerated()), id: \.element.data) { i, d in
                    if i > 0 { Divisoria() }
                    NavigationLink { destino(d) } label: {
                        LinhaDiaProgramacao(dia: d, hoje: d.data == modelo.hoje, clube: contexto.clube)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private func destino(_ d: Dia) -> some View {
        DiaTela(data: d.data, modelo: modelo, sessao: sessao, contexto: contexto)
    }
}

/// Esqueleto de carregando (linha cinza).
struct EsqueletoLinha: View {
    @Environment(\.tema) private var tema
    var body: some View {
        RoundedRectangle(cornerRadius: CGFloat(Tokens.raioCard), style: .continuous)
            .fill(tema.cores.skeleton.color)
            .frame(height: 72)
            .redacted(reason: .placeholder)
            .accessibilityLabel("Carregando")
    }
}
