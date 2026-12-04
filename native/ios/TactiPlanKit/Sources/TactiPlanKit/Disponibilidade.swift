import Foundation

// App 1.1: a faixa de DISPONIBILIDADE do Elenco (igual à Início do web): DM = grupo DM, "Lesionado" ou lesão
// aberta; transição = grupo Transição (fora do DM); disponíveis = o resto. E o SETOR da posição (chip colorido
// GOL/DEF/MEI/ATA na lista). Paridade: dados/elenco/Disponibilidade.kt (DisponibilidadeTest).

public struct NoDm: Equatable, Sendable, Identifiable {
    public let atleta: Atleta
    public let lesao: Lesao?
    public var id: String { atleta.id }
}

public struct Disponibilidade: Equatable, Sendable {
    public let disponiveis: Int
    public let transicao: Int
    public let dm: [NoDm]
    public var total: Int { disponiveis + transicao + dm.count }
}

public func estaNoDm(_ a: Atleta, lesoesAtivas: [Lesao]) -> Bool {
    a.grupo == "DM" || a.status == "injured" || lesoesAtivas.contains { $0.ativa && $0.atletaId == a.id }
}

public func disponibilidade(_ atletas: [Atleta], lesoesAtivas: [Lesao]) -> Disponibilidade {
    let dm = atletas.filter { estaNoDm($0, lesoesAtivas: lesoesAtivas) }
    let tr = atletas.filter { !estaNoDm($0, lesoesAtivas: lesoesAtivas) && $0.grupo == "Transição" }.count
    let lista = ordenarAtletas(dm, porPosicao: false).map { a in
        NoDm(atleta: a, lesao: lesoesAtivas.first { $0.ativa && $0.atletaId == a.id })
    }
    return Disponibilidade(disponiveis: atletas.count - dm.count - tr, transicao: tr, dm: lista)
}

/// "18 disponíveis · 2 em transição · 1 no DM".
public func textoDisponibilidade(_ d: Disponibilidade) -> String {
    ["\(d.disponiveis) \(d.disponiveis == 1 ? "disponível" : "disponíveis")", "\(d.transicao) em transição", "\(d.dm.count) no DM"]
        .joined(separator: " · ")
}

/// "volta ~30/12" (nil sem previsão).
public func textoVolta(_ l: Lesao?) -> String? {
    guard let r = l?.retornoPrevisto?.prefix(10).split(separator: "-"), r.count == 3 else { return nil }
    return "volta ~\(r[2])/\(r[1])"
}

public enum Setor: String, Sendable, CaseIterable {
    case gol = "GOL", def = "DEF", mei = "MEI", ata = "ATA"
    public var sigla: String { rawValue }
}

/// Setor da posição (campo e futsal; códigos antigos = sinônimos). nil = sem posição conhecida.
public func setorDaPosicao(_ p: String?) -> Setor? {
    switch p {
    case "GOL", "GR": return .gol
    case "LD", "DD", "ZAG", "DC", "Z", "LE", "DE", "FIX": return .def
    case "VOL", "VOL2", "MC", "MEI", "MD", "ME", "MOF", "M", "ALA-D", "ALA-E": return .mei
    case "ED", "EE", "CA", "PL", "SA", "A", "PIV": return .ata
    default: return nil
    }
}
