import Foundation

// App 1.1 ("Prancheta de bolso"): o QUADRO DA SEMANA, os indicadores da semana, as atividades do dia
// (cartão "Hoje" e chips da Programação) — a versão de bolso da Início do web. Só regra pura: a tela
// desenha. Mesmas contas do web/PDF: sessão = período de TREINO com atividade (sem transição);
// goleiro é paralelo (fora do total e dos ímãs); avaliação e transição não somam minutos.
// Paridade: dados/treino/PainelSemana.kt (PainelTest).

/// Uma atividade do dia, na ordem dos períodos e dos blocos.
public struct AtividadeDoDia: Equatable, Sendable {
    public let titulo: String
    /// Pilar do 1º conteúdo (nil = sem conteúdo).
    public let pilar: String?
    public let minutos: Int
    public let bloco: String
    /// "Manhã"/"Tarde"/"Noite" só no dia com 2+ períodos.
    public let periodo: String?
    /// Bloco "Treino de goleiro" (paralelo).
    public let goleiro: Bool
    /// Período de treino de transição (fora do total).
    public let transicao: Bool
}

/// Atividade vazia (sem título, conteúdo, minutos e descrição) não conta — igual às Estatísticas.
func atividadeVazia(_ a: Atividade) -> Bool {
    (a.tituloNome ?? "").trimmingCharacters(in: .whitespaces).isEmpty && (a.conteudos ?? []).isEmpty
        && (a.minutos ?? 0) <= 0 && (a.descricao ?? "").trimmingCharacters(in: .whitespaces).isEmpty
}

/// Título curto da atividade: o título escolhido; sem ele, os conteúdos; sem nada, o nome do bloco.
public func tituloDaAtividade(_ a: Atividade, bloco: String) -> String {
    if let t = a.tituloNome?.trimmingCharacters(in: .whitespaces), !t.isEmpty { return t }
    let cs = (a.conteudos ?? []).compactMap { c -> String? in
        let n = (c.nome ?? c.abreviacao)?.trimmingCharacters(in: .whitespaces) ?? ""
        return n.isEmpty ? nil : n
    }
    if !cs.isEmpty { return cs.joined(separator: " · ") }
    return bloco
}

/// As atividades dos períodos de TREINO do dia (jogo, descanso e avaliação não têm).
public func atividadesDoDia(_ d: Dia) -> [AtividadeDoDia] {
    let varios = d.temPeriodos
    return d.listaPeriodos.filter { $0.tipo == .treino }.flatMap { p -> [AtividadeDoDia] in
        p.blocos.sorted { $0.ordem < $1.ordem }.compactMap { b -> AtividadeDoDia? in
            guard let a = b.atividade, !atividadeVazia(a) else { return nil }
            return AtividadeDoDia(
                titulo: tituloDaAtividade(a, bloco: b.nome), pilar: a.pilar, minutos: max(0, a.minutos ?? 0), bloco: b.nome,
                periodo: varios ? rotuloDoPeriodo(p.periodo) : nil,
                goleiro: ehBlocoGoleiro(b.nome), transicao: ehTransicao(p))
        }
    }
}

/// Chips da linha do dia: até `max` atividades do grupo (sem goleiro) + quantas ficaram de fora.
public struct ChipsDoDia: Equatable, Sendable {
    public let atividades: [AtividadeDoDia]
    public let mais: Int
}

public func chipsDoDia(_ d: Dia, max limite: Int = 3) -> ChipsDoDia {
    let l = atividadesDoDia(d).filter { !$0.goleiro }
    return ChipsDoDia(atividades: Array(l.prefix(limite)), mais: Swift.max(0, l.count - limite))
}

// MARK: quadro da semana (7 colunas)

/// Uma coluna do quadro: um ímã por atividade (cor do pilar), o total e o estado do dia.
public struct ColunaQuadro: Equatable, Sendable, Identifiable {
    public let data: String
    public let sigla: String
    public let numero: String
    public let tipo: TipoDia
    /// Pilar de cada ímã (nil = sem pilar → ímã neutro). Goleiro fica de fora.
    public let imas: [String?]
    /// Minutos do dia (sem goleiro, sem transição, sem avaliação).
    public let minutos: Int
    /// Período de jogo do dia (adversário, escudo, mando, horário); nil sem jogo.
    public let jogo: Dia?
    public let transicao: Bool
    public let avaliacao: Bool
    /// Treino sem nenhuma atividade planejada.
    public let vazio: Bool
    public var id: String { data }
}

public func quadroDaSemana(_ dias: [Dia]) -> [ColunaQuadro] {
    dias.map { d in
        let r = resumoDoDiaInteiro(d)
        let sd = siglaEDia(d.data)
        let jogo = periodoDeJogo(d)
        let ativs = atividadesDoDia(d).filter { !$0.goleiro }
        return ColunaQuadro(
            data: d.data, sigla: sd.sigla, numero: sd.dia,
            tipo: jogo != nil ? .jogo : r.tipo,
            imas: ativs.map(\.pilar), minutos: r.minutos, jogo: jogo,
            transicao: d.listaPeriodos.contains { ehTransicao($0) },
            avaliacao: r.avaliacao != nil,
            vazio: r.tipo == .treino && jogo == nil && ativs.isEmpty)
    }
}

/// Leitura do quadro para o leitor de tela: "Segunda, 30/11: 3 atividades, 100 min".
public func rotuloColunaQuadro(_ c: ColunaQuadro) -> String {
    var partes: [String] = []
    switch c.tipo {
    case .jogo:
        let adv = (c.jogo?.adversario ?? "").trimmingCharacters(in: .whitespaces)
        partes.append(adv.isEmpty ? "jogo" : "jogo contra \(adv)")
    case .descanso: partes.append("descanso")
    case .avaliacao: partes.append("avaliação")
    case .treino: partes.append(c.vazio ? "nada planejado" : contagem(c.imas.count, "atividade", "atividades"))
    }
    if c.tipo != .jogo && c.avaliacao && c.tipo != .avaliacao { partes.append("avaliação") }
    if c.transicao { partes.append("transição") }
    if c.minutos > 0 { partes.append("\(c.minutos) min") }
    return "\(rotuloDiaCurto(c.data)): \(partes.joined(separator: ", "))"
}

// MARK: indicadores da semana

public struct IndicadoresSemana: Equatable, Sendable {
    /// Períodos de treino com atividade (sem transição) — "Sessões" das Estatísticas.
    public let sessoes: Int
    /// Dias com ao menos uma sessão.
    public let dias: Int
    public let jogos: Int
    public let minutos: Int
    public let minutosGoleiro: Int
    /// Minutos por pilar na ordem dos PILARES (só os que têm).
    public let minutosPorPilar: [PilarMinutos]
    /// Pilar com mais minutos (empate: o 1º na ordem dos PILARES).
    public let pilarPrincipal: String?
    /// % do pilar principal sobre a soma dos pilares (0–100).
    public let percentualPrincipal: Int
}

public struct PilarMinutos: Equatable, Sendable {
    public let pilar: String
    public let minutos: Int
    public init(_ pilar: String, _ minutos: Int) { self.pilar = pilar; self.minutos = minutos }
}

public func indicadoresDaSemana(_ dias: [Dia]) -> IndicadoresSemana {
    var sessoes = 0, diasComSessao = 0, jogos = 0, minutos = 0, goleiro = 0
    var porPilar: [String: Int] = [:]
    for d in dias {
        let ps = d.listaPeriodos
        let s = ps.filter { p in
            p.tipo == .treino && !ehTransicao(p) && p.blocos.contains { b in b.atividade.map { !atividadeVazia($0) } ?? false }
        }.count
        sessoes += s
        if s > 0 { diasComSessao += 1 }
        if ps.contains(where: { $0.tipo == .jogo }) { jogos += 1 }
        let r = resumoDoDiaInteiro(d)
        minutos += r.minutos
        goleiro += r.minutosGoleiro
        for p in r.minutosPorPilar { porPilar[p.pilar, default: 0] += p.minutos }
    }
    let ordem = PILARES.map(\.id)
    let chaves = ordem + porPilar.keys.filter { !ordem.contains($0) }.sorted()
    let lista = chaves.compactMap { k in porPilar[k].map { PilarMinutos(k, $0) } }
    let soma = lista.reduce(0) { $0 + $1.minutos }
    // maior; empate fica com o 1º da ordem (max(by:) devolveria o último)
    var principal: PilarMinutos?
    for p in lista where p.minutos > 0 { if principal == nil || p.minutos > principal!.minutos { principal = p } }
    let pct = (principal == nil || soma <= 0) ? 0 : Int((Double(principal!.minutos) * 100 / Double(soma)).rounded())
    return IndicadoresSemana(sessoes: sessoes, dias: diasComSessao, jogos: jogos, minutos: minutos, minutosGoleiro: goleiro,
                             minutosPorPilar: lista, pilarPrincipal: principal?.pilar, percentualPrincipal: pct)
}

/// "6 sessões" + contexto "em 4 dias" (· "1 jogo").
public func textoSessoes(_ i: IndicadoresSemana) -> (valor: String, contexto: String) {
    var ctx = [i.dias == 0 ? "nenhum dia" : "em \(contagem(i.dias, "dia", "dias"))"]
    if i.jogos > 0 { ctx.append(contagem(i.jogos, "jogo", "jogos")) }
    return (contagem(i.sessoes, "sessão", "sessões"), ctx.joined(separator: " · "))
}

/// "540 min" + contexto "+60′ goleiros" (ou "no grupo").
public func textoMinutos(_ i: IndicadoresSemana) -> (valor: String, contexto: String) {
    ("\(i.minutos) min", i.minutosGoleiro > 0 ? "+\(i.minutosGoleiro)′ goleiros" : "no grupo")
}

/// "45 %" + "Tático" (sem pilar: "—" + "sem pilar").
public func textoPilar(_ i: IndicadoresSemana) -> (valor: String, contexto: String) {
    guard let p = i.pilarPrincipal else { return ("—", "sem pilar") }
    return ("\(i.percentualPrincipal) %", rotuloPilar(p))
}

// MARK: cabeçalho e dia de jogo

/// "Semana 49 · 30 nov – 6 dez".
public func tituloDaFaixaSemana(_ s: SemanaISO) -> String { "Semana \(s.numero) · \(rotuloPeriodo(s))" }

/// "em casa" / "fora" / "campo neutro" (nil sem mando).
public func rotuloMandoCurto(_ mando: String?) -> String? {
    switch mando {
    case "home": return "em casa"
    case "away": return "fora"
    case "neutral": return "campo neutro"
    default: return nil
    }
}

/// "Jogo contra Atlético Goiano" + "16h00 · em casa" (o período de jogo do dia).
public func fraseDoJogo(_ j: Dia) -> (titulo: String, detalhe: String?) {
    let adv = (j.adversario ?? "").trimmingCharacters(in: .whitespaces)
    let titulo = adv.isEmpty ? "Dia de jogo" : "Jogo contra \(adv)"
    let det = [horarioDoJogo(j.horario), rotuloMandoCurto(j.mando)].compactMap { $0 }.joined(separator: " · ")
    return (titulo, det.isEmpty ? nil : det)
}

/// Cabeçalho do cartão "Hoje" num dia de treino: "Manhã · Tático · 85 min".
public func cabecalhoHoje(_ d: Dia) -> String {
    let r = resumoDoDiaInteiro(d)
    var partes: [String] = []
    if r.tipo == .treino {
        partes.append(d.temPeriodos ? d.listaPeriodos.compactMap { rotuloDoPeriodo($0.periodo) }.joined(separator: " + ")
                      : (periodoEfetivo(d)?.rotulo ?? "Treino"))
        if r.transicao { partes.append("Transição") } else if !r.pilares.isEmpty { partes.append(r.rotuloPilares) }
        if r.minutos > 0 { partes.append("\(r.minutos) min") }
    } else {
        partes.append(tituloDaLinhaDoDia(d))
    }
    return partes.filter { !$0.isEmpty }.joined(separator: " · ")
}
