import Foundation

// App 1.1: a CAMPANHA do período na aba Jogos (aproveitamento, gols, sequência dos últimos 5) e a situação
// da análise do adversário no "Próximo jogo". Regras do web/PDF (statsData: pontos 3/1/0, forma = últimos 5).
// Paridade: dados/jogo/Campanha.kt (CampanhaTest).

public struct Campanha: Equatable, Sendable {
    public let jogos: Int
    public let vitorias: Int
    public let empates: Int
    public let derrotas: Int
    public let golsPro: Int
    public let golsContra: Int
    /// % dos pontos disputados (0–100); nil sem jogo.
    public let aproveitamento: Int?
    /// Últimos 5 resultados, do mais ANTIGO ao mais RECENTE (o mais novo fica à direita).
    public let sequencia: [Resultado]
    public var saldo: Int { golsPro - golsContra }
}

/// `passados` = os jogos realizados (qualquer ordem).
public func campanha(_ passados: [JogoDaLista]) -> Campanha {
    let ord = passados.enumerated().sorted { a, b in
        a.element.data == b.element.data ? a.offset < b.offset : a.element.data < b.element.data
    }.map(\.element)
    let rs = ord.map { resultadoDo(feitos: $0.golsFeitos, sofridos: $0.golsSofridos) }
    let v = rs.filter { $0 == .vitoria }.count
    let e = rs.filter { $0 == .empate }.count
    let d = rs.filter { $0 == .derrota }.count
    let aprov: Int? = rs.isEmpty ? nil : Int((Double(v * 3 + e) * 100 / Double(rs.count * 3)).rounded())
    return Campanha(jogos: rs.count, vitorias: v, empates: e, derrotas: d,
                    golsPro: ord.reduce(0) { $0 + $1.golsFeitos }, golsContra: ord.reduce(0) { $0 + $1.golsSofridos },
                    aproveitamento: aprov, sequencia: Array(rs.suffix(5)))
}

/// "8J · 5V 1E 2D".
public func resumoCampanha(_ c: Campanha) -> String { "\(c.jogos)J · \(c.vitorias)V \(c.empates)E \(c.derrotas)D" }

/// "+3" / "0" / "−2".
public func textoSaldo(_ s: Int) -> String { s > 0 ? "+\(s)" : (s < 0 ? "−\(-s)" : "0") }

public func rotuloResultadoLongo(_ r: Resultado) -> String {
    switch r {
    case .vitoria: return "vitória"
    case .empate: return "empate"
    case .derrota: return "derrota"
    }
}

/// Leitura da sequência: "Últimos 5: vitória, vitória, empate, derrota, vitória (o mais recente por último)".
public func rotuloSequencia(_ s: [Resultado]) -> String {
    if s.isEmpty { return "Sem jogos realizados" }
    return "Últimos \(s.count): " + s.map(rotuloResultadoLongo).joined(separator: ", ") + " (o mais recente por último)"
}

/// "faltam 3 dias" / "é hoje" / "é amanhã".
public func textoFaltam(_ data: String, hoje: String) -> String {
    let t = emQuantosDias(data, hoje: hoje)
    if t == "hoje" { return "é hoje" }
    if t == "amanhã" { return "é amanhã" }
    if t.hasPrefix("em ") { return "faltam " + String(t.dropFirst(3)) }
    return t
}

/// "Análise: 8 de 13 seções" (0 = "Análise do adversário não começou").
public func textoAnalise(_ preenchidas: Int, total: Int = SECOES_ANALISE.count) -> String {
    preenchidas <= 0 ? "Análise do adversário não começou" : "Análise: \(preenchidas) de \(total) seções"
}

/// Quantas das seções da análise têm algo preenchido (o "8 de 13" do Próximo jogo).
public func secoesPreenchidas(_ dados: Json?) -> Int {
    SECOES_ANALISE.filter { secaoPreenchida(dados, $0.chave) }.count
}
