import SwiftUI
import TactiPlanKit

// Aba Jogos (T2): herói do próximo jogo, V/E/D do período, próximos e resultados com placar e selo,
// filtro por período e por campeonato, "+" para criar um jogo (no servidor continua sendo um dia
// do tipo jogo, como no web) e o PDF "Exportar jogos" do período. Tocar abre o Jogo.
// Ao abrir (e ao voltar a rede) envia o que ficou guardado sem sinal na tela do Jogo.

@MainActor
final class JogosModelo: ObservableObject {
    enum Estado: Equatable { case carregando, pronto, erro(String) }

    @Published var periodo: PeriodoJogos = .tresMeses { didSet { Task { await carregar() } } }
    @Published var campeonatoId: String?
    @Published private(set) var jogos: [JogoDaLista] = []
    @Published private(set) var campeonatos: [Campeonato] = []
    @Published private(set) var estado: Estado = .carregando
    @Published private(set) var pendencias = 0
    @Published var aviso: String?
    @Published var alerta: String?
    /// 1.1: o próximo jogo em detalhe (horário/local/apresentação) e quantas seções da análise têm algo —
    /// rotas que o app já usa (GET do dia do jogo e GET da análise); melhor esforço.
    @Published private(set) var diaProximo: DiaDoJogo?
    @Published private(set) var analiseProximo: Int?

    let servico: ServicoJogo
    let fila: FilaJogos
    let aoSessaoAcabar: (Error) -> Bool

    init(servico: ServicoJogo, fila: FilaJogos, aoSessaoAcabar: @escaping (Error) -> Bool) {
        self.servico = servico
        self.fila = fila
        self.aoSessaoAcabar = aoSessaoAcabar
    }

    var hoje: String { hojeBrasilia() }
    var lista: ListaDeJogos { organizarJogos(jogos, hoje: hoje, campeonatoId: campeonatoId) }
    var intervalo: (inicio: String, fim: String) { periodo.intervalo(hoje: hoje) }

    func nomeCampeonato(_ id: String?) -> String? { campeonatos.first { $0.id == id }?.nome }

    func carregar(silencioso: Bool = false) async {
        await enviarPendencias()
        if jogos.isEmpty && !silencioso { estado = .carregando }
        let p = periodo
        let iv = intervalo
        do {
            async let c: [Campeonato] = (try? await servico.api.campeonatos(clubeId: servico.clubeId)) ?? []
            let l = try await servico.api.listarJogos(clubeId: servico.clubeId, inicio: iv.inicio, fim: iv.fim)
            guard p == periodo else { return }
            jogos = l
            campeonatos = await c
            estado = .pronto
            await carregarProximo()
        } catch is CancellationError {
            return
        } catch {
            if aoSessaoAcabar(error) { return }
            if jogos.isEmpty { estado = .erro(mensagemDeErro(error)) } else { aviso = mensagemDeErro(error) }
        }
    }

    func carregarProximo() async {
        guard let id = lista.proximo?.sessaoId else { diaProximo = nil; analiseProximo = nil; return }
        let d = try? await servico.api.dia(id)
        let a = try? await servico.api.analise(id)
        guard lista.proximo?.sessaoId == id else { return }
        diaProximo = d
        analiseProximo = a.map { secoesPreenchidas($0) }
    }

    func enviarPendencias() async {
        let sinc = SincronizadorJogos(servico: servico, fila: fila)
        if !fila.todas().isEmpty {
            let r = await sinc.enviarTodas()
            if r.values.contains(where: { if case .enviado(conflito: true) = $0 { return true }; return false }) { alerta = MSG_CONFLITO }
            for v in r.values { if case .sessaoEncerrada(let e) = v { _ = aoSessaoAcabar(e) } }
        }
        pendencias = fila.todas().count
    }
}

struct JogosTela: View {
    @EnvironmentObject private var app: AppEstado
    let sessao: Sessao
    let contexto: ContextoClube
    @StateObject private var modelo: JogosModelo
    @StateObject private var exportar: ExportadorRelatorio
    @StateObject private var rede = MonitorRede()
    @Environment(\.tema) private var tema
    @State var novoJogo = false
    @State var abrir: String?
    @State var abrirAtivo = false

    init(sessao: Sessao, contexto: ContextoClube, servico: ServicoJogo, treino: ServicoTreino, fila: FilaJogos,
         aoSessaoAcabar: @escaping (Error) -> Bool) {
        self.sessao = sessao
        self.contexto = contexto
        _modelo = StateObject(wrappedValue: JogosModelo(servico: servico, fila: fila, aoSessaoAcabar: aoSessaoAcabar))
        _exportar = StateObject(wrappedValue: ExportadorRelatorio(servico: treino, aoSessaoAcabar: aoSessaoAcabar))
    }

    private var podeCriar: Bool {
        contexto.clube != nil && contexto.podeEditar("games:edit") && contexto.podeEditar("training:edit")
    }
    private var podeExportar: Bool {
        contexto.clube != nil && contexto.pode("stats:view") && !(contexto.conta.somenteLeitura ?? false)
    }

    var body: some View {
        TelaGrande(ABA_JOGOS.rotulo, subtitulo: contexto.clube.map { "\($0.nome) · \(modelo.periodo.rotulo)" },
                   aoAtualizar: { await modelo.carregar() }) {
            FaixasDoTopo(contexto: contexto, sessao: sessao)
            if contexto.clube == nil {
                Cartao { EstadoVazio(icone: "sportscourt", titulo: "Nenhum clube ainda",
                                     texto: "Quando o clube for cadastrado, os jogos aparecem aqui.") }
            } else if !contexto.pode("games:view") {
                Cartao { EstadoVazio(icone: "lock", titulo: "Sem acesso aos jogos",
                                     texto: "Peça ao responsável pela equipe a permissão de ver jogos.") }
            } else {
                if modelo.pendencias > 0 {
                    FaixaTom(icone: "icloud.and.arrow.up",
                             texto: modelo.pendencias == 1 ? "1 jogo com alterações para enviar"
                                 : "\(modelo.pendencias) jogos com alterações para enviar",
                             tom: .aviso)
                }
                acoes
                filtros
                conteudo
            }
        }
        .faixa(temFaixa) { faixaCampanha }
        .task { await modelo.carregar() }
        .onAppear { if modelo.estado == .pronto { Task { await modelo.carregar(silencioso: true) } } }
        .onChange(of: rede.online) { on in if on { Task { await modelo.carregar(silencioso: true) } } }
        .sheet(isPresented: $novoJogo) {
            NovoJogoFolha(servicoTreino: app.servicoTreino(sessao, contexto), clubeId: contexto.clube?.id ?? "",
                          online: rede.online, aoSessaoAcabar: modelo.aoSessaoAcabar) { id, msg in
                novoJogo = false
                modelo.aviso = msg
                abrir = id
                Task {
                    try? await Task.sleep(nanoseconds: 450_000_000)
                    abrirAtivo = true
                }
            }
            .environment(\.tema, tema)
        }
        .navigationDestination(isPresented: $abrirAtivo) {
            if let id = abrir { destino(id) }
        }
        .alert("Jogo alterado no servidor", isPresented: Binding(get: { modelo.alerta != nil }, set: { if !$0 { modelo.alerta = nil } })) {
            Button("Entendi", role: .cancel) {}
        } message: { Text(modelo.alerta ?? "") }
        .avisoTemporario($modelo.aviso)
        .modifier(ApresentacaoRelatorio(exportar: exportar))
    }

    private var temFaixa: Bool {
        guard contexto.clube != nil, contexto.pode("games:view") else { return false }
        if case .erro = modelo.estado { return false }
        return true
    }

    /// Faixa da campanha com o "Próximo jogo" subindo sobre ela.
    private var faixaCampanha: some View {
        let l = modelo.lista
        let carregando = modelo.estado == .carregando && modelo.jogos.isEmpty
        var sobre: AnyView?
        if let p = l.proximo {
            sobre = AnyView(CartaoProximoJogo(
                jogo: p, clube: contexto.clube, dia: modelo.diaProximo, campeonato: modelo.nomeCampeonato(p.campeonatoId),
                hoje: modelo.hoje, analise: modelo.analiseProximo,
                abrir: { abrirJogo(p.sessaoId) },
                convocacao: (contexto.conta.somenteLeitura ?? false) ? nil : { exportarConvocacao(p) },
                exportando: exportar.ocupado))
        }
        return FaixaCampanha(campanha: carregando ? nil : campanha(l.passados), carregando: carregando, sobre: sobre)
    }

    private func abrirJogo(_ id: String) {
        abrir = id
        abrirAtivo = true
    }

    private func exportarConvocacao(_ j: JogoDaLista) {
        if modelo.pendencias > 0 { modelo.aviso = MSG_ENVIE_ANTES; return }
        exportar.iniciar(tipo: "convocacao", corpo: corpoConvocacao(j.sessaoId),
                         nome: nomePdfConvocacao(adversario: j.adversario, data: j.data), usuarioId: sessao.me.usuario.id)
    }

    /// Ações com NOME (pílulas): Estatísticas · Exportar · Novo jogo.
    private var acoes: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                if contexto.pode("stats:view") {
                    NavigationLink {
                        EstatisticasTela(sessao: sessao, contexto: contexto, api: app.apiEstatisticas(sessao, contexto),
                                         treino: app.servicoTreino(sessao, contexto), jogos: true,
                                         aoSessaoAcabar: { [token = sessao.token] e in app.controle.tratarErro(e, token: token) })
                    } label: { PilulaAcao(rotulo: "Estatísticas", icone: "chart.bar.xaxis") }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Estatísticas dos jogos")
                }
                if podeExportar {
                    Button { exportarJogos() } label: { PilulaAcao(rotulo: "Exportar", icone: "square.and.arrow.up", ocupado: exportar.ocupado) }
                        .buttonStyle(.plain)
                        .accessibilityLabel("Exportar jogos do período em PDF")
                        .disabled(exportar.ocupado)
                }
                if podeCriar {
                    Button { novoJogo = true } label: { PilulaAcao(rotulo: "Novo jogo", icone: "plus") }
                        .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 2)
        }
    }

    private func destino(_ id: String) -> some View {
        JogoTela(sessaoId: id, sessao: sessao, contexto: contexto,
                 servico: app.servicoJogo(sessao, contexto), treino: app.servicoTreino(sessao, contexto),
                 fila: app.filaJogos(sessao.me.usuario.id),
                 aoSessaoAcabar: { [token = sessao.token] e in app.controle.tratarErro(e, token: token) })
    }

    private func exportarJogos() {
        guard let clube = contexto.clube else { return }
        let iv = modelo.intervalo
        // O PDF de desempenho é do período até hoje (os jogos por jogar não têm resultado).
        let fim = min(iv.fim, modelo.hoje)
        exportar.iniciar(tipo: "jogos", corpo: corpoRelatorioJogos(clubeId: clube.id, inicio: iv.inicio, fim: fim,
                                                                   rotulo: modelo.periodo.rotulo),
                         nome: nomePdfJogos(clube: clube.nome, rotulo: modelo.periodo.rotulo), usuarioId: sessao.me.usuario.id)
    }

    // MARK: filtros

    private var filtros: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(PeriodoJogos.allCases) { p in
                    PilulaFiltro(texto: p.rotulo, selecionada: modelo.periodo == p) { modelo.periodo = p }
                }
                if !modelo.campeonatos.isEmpty {
                    Menu {
                        Button("Todos os campeonatos") { modelo.campeonatoId = nil }
                        ForEach(modelo.campeonatos) { cp in Button(cp.rotulo) { modelo.campeonatoId = cp.id } }
                    } label: {
                        PilulaFiltro(texto: (modelo.nomeCampeonato(modelo.campeonatoId) ?? "Todos os campeonatos") + " ▾",
                                     selecionada: modelo.campeonatoId != nil) {}
                            .allowsHitTesting(false)
                    }
                    .accessibilityLabel("Campeonato: \(modelo.nomeCampeonato(modelo.campeonatoId) ?? "todos")")
                }
            }
            .padding(.vertical, 2)
        }
    }

    // MARK: conteúdo

    @ViewBuilder
    private var conteudo: some View {
        switch modelo.estado {
        case .carregando where modelo.jogos.isEmpty:
            ForEach(0..<4, id: \.self) { _ in EsqueletoLinha() }
        case .erro(let msg):
            Cartao {
                EstadoVazio(icone: "exclamationmark.triangle", titulo: "Não foi possível carregar os jogos", texto: msg,
                            acao: ("Tentar de novo", { Task { await modelo.carregar() } }))
            }
        default:
            let l = modelo.lista
            if l.proximo == nil && l.passados.isEmpty {
                Cartao {
                    EstadoVazio(icone: "trophy", titulo: "Nenhum jogo no período",
                                texto: podeCriar ? "Toque em + para marcar um jogo, ou escolha um período maior."
                                    : "Escolha um período maior para ver mais jogos.",
                                acao: podeCriar ? ("Novo jogo", { novoJogo = true }) : nil)
                }
            } else {
                if !l.proximos.isEmpty {
                    CartaoSecao("Próximos", icone: "calendar", preenchimento: EdgeInsets(top: 12, leading: 14, bottom: 4, trailing: 14)) {
                        ForEach(Array(l.proximos.enumerated()), id: \.element.id) { i, j in
                            if i > 0 { Divisoria() }
                            NavigationLink { destino(j.sessaoId) } label: { linhaProximo(j) }.buttonStyle(.plain)
                        }
                    }
                }
                if l.passados.isEmpty {
                    Cartao { Text("Nenhum jogo realizado no período.").tipo(Tipos.corpo15).foregroundColor(tema.cores.tinta2.color) }
                } else {
                    CartaoSecao("Resultados", icone: "trophy", preenchimento: EdgeInsets(top: 12, leading: 14, bottom: 4, trailing: 14)) {
                        ForEach(Array(l.passados.enumerated()), id: \.element.id) { i, j in
                            if i > 0 { Divisoria() }
                            NavigationLink { destino(j.sessaoId) } label: {
                                LinhaResultadoPlacar(jogo: j, clube: contexto.clube, campeonato: modelo.nomeCampeonato(j.campeonatoId))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
    }

    private func linhaProximo(_ j: JogoDaLista) -> some View {
        let c = tema.cores
        let sd = siglaEDia(j.data)
        return HStack(spacing: 12) {
            VStack(spacing: 0) {
                Text(sd.sigla).font(Tipos.legenda11.comPeso(.seminegrito).font)
                Text(sd.dia).font(Tipos.titulo20.font)
            }
            .foregroundColor(c.tinta.color)
            .frame(width: 48, height: 52)
            .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(c.neutroFundo.color))
            VStack(alignment: .leading, spacing: 2) {
                Text("vs \((j.adversario ?? "").isEmpty ? "Adversário" : j.adversario!)")
                    .font(Tipos.corpo15.comPeso(.seminegrito).font).foregroundColor(c.tinta.color).linhasAcessiveis(2)
                Text([emQuantosDias(j.data, hoje: modelo.hoje), detalheDaLinha(j, campeonato: modelo.nomeCampeonato(j.campeonatoId))]
                        .filter { !$0.isEmpty }.joined(separator: " · "))
                    .tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).linhasAcessiveis(2)
            }
            Spacer(minLength: 0)
            Seta()
        }
        .padding(.vertical, 10)
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }
}

// MARK: novo jogo

/// Criar jogo = escolher o dia e o adversário: o dia vira "Jogo" (PUT /sessions/:id/type, como o
/// "Tipo de sessão" do web), criando a semana antes se preciso.
struct NovoJogoFolha: View {
    let servicoTreino: ServicoTreino
    let clubeId: String
    let online: Bool
    let aoSessaoAcabar: (Error) -> Bool
    let aoCriar: (String, String?) -> Void

    @Environment(\.dismiss) private var fechar
    @Environment(\.tema) private var tema
    @State var data = Date()
    @State var adversario = ""
    @State var ocupado = false
    @State var erro: String?

    var body: some View {
        let c = tema.cores
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Cartao {
                        DatePicker("Dia do jogo", selection: $data, displayedComponents: .date)
                            .environment(\.locale, Locale(identifier: "pt_BR"))
                            .font(Tipos.corpo15.comPeso(.seminegrito).font)
                            .tint(c.acao.color)
                    }
                    VStack(alignment: .leading, spacing: 6) {
                        RotuloSecao("Adversário").padding(.horizontal, 4)
                        Campo(dica: "Nome do adversário", valor: $adversario, envio: .done)
                            .textInputAutocapitalization(.words)
                    }
                    Text("O jogo fica no dia escolhido da programação (o dia vira \"Jogo\"). Escalação, eventos e convocação ficam na tela do jogo.")
                        .tipo(Tipos.corpo13).foregroundColor(c.tinta2.color)
                    if let erro { FaixaTom(icone: "exclamationmark.triangle", texto: erro, tom: .erro) }
                    Botao(texto: ocupado ? "Criando…" : "Criar jogo", habilitado: !ocupado) { criar() }
                }
                .padding(16)
            }
            .background(c.fundo.color.ignoresSafeArea())
            .navigationTitle("Novo jogo")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { fechar() } } }
        }
        .presentationDetents([.medium, .large])
    }

    private func textoData(_ d: Date) -> String {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(identifier: "America/Sao_Paulo") ?? .current
        let k = cal.dateComponents([.year, .month, .day], from: d)
        return String(format: "%04d-%02d-%02d", k.year ?? 0, k.month ?? 0, k.day ?? 0)
    }

    private func criar() {
        guard online else { erro = MSG_CRIAR_SEM_REDE; return }
        let dia = textoData(data)
        ocupado = true
        erro = nil
        Task {
            defer { ocupado = false }
            do {
                let semana = SemanaISO(data: dia)
                let real = try await servicoTreino.diaReal(diaVazio(dia), semana: semana, clubeId: clubeId)
                guard let id = real.id else { throw ErroApi(status: 0, codigo: nil, mensagem: ErroApi.MSG_FALHA) }
                if real.tipo == .jogo {
                    aoCriar(id, "Já havia um jogo nesse dia")
                    return
                }
                try await servicoTreino.api.mudarTipo(id, tipo: .jogo, adversario: adversario)
                vibrarSucesso()
                aoCriar(id, nil)
            } catch {
                if aoSessaoAcabar(error) { return }
                erro = semRede(error) ? MSG_CRIAR_SEM_REDE : mensagemErroJogo(error)
            }
        }
    }
}
