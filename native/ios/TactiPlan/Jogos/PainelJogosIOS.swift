import SwiftUI
import TactiPlanKit

// Jogos 1.1: FAIXA da campanha na cor do clube (aproveitamento, V/E/D, gols, sequência dos últimos 5),
// cartão "Próximo jogo" (escudos, horário, local, apresentação, análise, convocação) e resultados como
// PLACAR (os dois escudos, mandante em cima, placar tabular e o fio na cor do resultado). Regras no Kit
// (Campanha.swift). Paridade: ui/jogos/PainelJogosUi.kt (Android).

extension CoresTema {
    func doResultado(_ r: Resultado) -> CorTema {
        switch r {
        case .vitoria: return sinalVerde
        case .empate: return sinalNeutro
        case .derrota: return sinalVermelho
        }
    }
}

/// Bolinha da sequência (V/E/D na cor do resultado, com a letra).
struct BolinhaResultado: View {
    let r: Resultado
    var tamanho: CGFloat = 22
    @Environment(\.tema) private var tema
    var body: some View {
        Circle().fill(tema.cores.doResultado(r).color)
            .frame(width: tamanho, height: tamanho)
            .overlay(Text(r.rawValue).font(.system(size: tamanho * 0.48, weight: .bold)).foregroundColor(.white))
            .accessibilityHidden(true)
    }
}

/// Faixa da campanha; `sobre` = o cartão que sobe sobre ela (Próximo jogo).
struct FaixaCampanha: View {
    let campanha: Campanha?
    let carregando: Bool
    private let sobre: AnyView?
    @Environment(\.tema) private var tema

    init(campanha: Campanha?, carregando: Bool, sobre: AnyView?) {
        self.campanha = campanha
        self.carregando = carregando
        self.sobre = sobre
    }

    var body: some View {
        let c = tema.cores
        VStack(spacing: 14) {
            if carregando || campanha == nil {
                RoundedRectangle(cornerRadius: 14, style: .continuous).fill(c.faixaControle.color).frame(height: 88)
            } else if let k = campanha, k.jogos == 0 {
                Text("Nenhum jogo realizado no período").tipo(Tipos.corpo15).foregroundColor(c.sobreFaixa2.color)
                    .frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 8)
            } else if let k = campanha {
                HStack(alignment: .bottom, spacing: 12) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text("Aproveitamento").tipo(Tipos.legenda11).foregroundColor(c.sobreFaixa2.color)
                        HStack(alignment: .lastTextBaseline, spacing: 2) {
                            Text("\(k.aproveitamento ?? 0)").font(Tipos.titulo32.comTamanho(40).tabulares().font)
                                .foregroundColor(c.sobreFaixa.color)
                            Text("%").font(Tipos.titulo20.font).foregroundColor(c.sobreFaixa2.color)
                        }
                        Text(resumoCampanha(k)).font(Tipos.corpo13.comPeso(.seminegrito).tabulares().font)
                            .foregroundColor(c.sobreFaixa.color)
                    }
                    Spacer(minLength: 0)
                    VStack(alignment: .trailing, spacing: 8) {
                        HStack(spacing: 14) {
                            numero("Pró", "\(k.golsPro)")
                            numero("Contra", "\(k.golsContra)")
                            numero("Saldo", textoSaldo(k.saldo))
                        }
                        HStack(spacing: 5) {
                            ForEach(Array(k.sequencia.enumerated()), id: \.offset) { _, r in BolinhaResultado(r: r) }
                        }
                    }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("Aproveitamento \(k.aproveitamento ?? 0) por cento. \(k.jogos) jogos: \(k.vitorias) vitórias, "
                    + "\(k.empates) empates, \(k.derrotas) derrotas. \(k.golsPro) gols pró, \(k.golsContra) contra, saldo \(k.saldo). "
                    + rotuloSequencia(k.sequencia))
            }
            if let sobre { sobre }
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
        .padding(.bottom, sobre == nil ? 18 : 0)
        .modifier(FundoFaixa(sobra: sobre == nil ? 0 : 56))
    }

    private func numero(_ rotulo: String, _ valor: String) -> some View {
        let c = tema.cores
        return VStack(alignment: .trailing, spacing: 0) {
            Text(valor).font(Tipos.cabecalho17.tabulares().font).foregroundColor(c.sobreFaixa.color)
            Text(rotulo).tipo(Tipos.legenda11).foregroundColor(c.sobreFaixa2.color)
        }
    }
}

/// Escudo de um time da lista de jogos: o nosso (logo ou sigla na cor do clube) ou o adversário (sigla).
struct EscudoDoTime: View {
    let clube: Clube?
    let nosso: Bool
    let adversario: String
    var tamanho: CGFloat = 28
    @EnvironmentObject private var app: AppEstado
    @Environment(\.colorScheme) private var esquema

    var body: some View {
        if nosso {
            PlacaEscudo(nome: clube?.nome ?? "Nosso clube",
                        url: urlDoServidor(logoDoClube(clube?.personalizacao, escuro: esquema == .dark), base: app.base),
                        nosso: true, tamanho: tamanho)
        } else {
            PlacaEscudo(nome: adversario, url: nil, nosso: false, tamanho: tamanho)
        }
    }
}

/// Cartão do próximo jogo (sobe sobre a faixa da campanha).
struct CartaoProximoJogo: View {
    let jogo: JogoDaLista
    let clube: Clube?
    let dia: DiaDoJogo?
    let campeonato: String?
    let hoje: String
    let analise: Int?
    let abrir: () -> Void
    let convocacao: (() -> Void)?
    let exportando: Bool
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let adv = (jogo.adversario ?? "").isEmpty ? "Adversário" : (jogo.adversario ?? "")
        let fora = jogo.local == "away"
        let linha1 = [rotuloDiaCurto(jogo.data), rotuloLocal(jogo.local), campeonato].compactMap { $0 }.joined(separator: " · ")
        let linha2 = [dia?.localDoJogo.flatMap { $0.isEmpty ? nil : $0 },
                      dia?.apresentacao.flatMap { $0.isEmpty ? nil : "apresentação \(horarioDoJogo($0) ?? $0)" }]
            .compactMap { $0 }.joined(separator: " · ")
        return CartaoSecao("Próximo jogo", icone: "trophy", acao: ("Abrir", abrir)) {
            Button(action: abrir) {
                HStack(alignment: .top, spacing: 8) {
                    time(nosso: !fora, adv)
                    VStack(spacing: 2) {
                        Text("×").font(Tipos.titulo20.font).foregroundColor(c.tinta3.color)
                        if let h = horarioDoJogo(dia?.horario) {
                            Text(h).font(Tipos.corpo15.comPeso(.seminegrito).tabulares().font).foregroundColor(c.tinta.color)
                        }
                    }
                    .padding(.top, 12)
                    time(nosso: fora, adv)
                }
                .padding(.top, 10)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(fora ? adv : (clube?.nome ?? "")) contra \(fora ? (clube?.nome ?? "") : adv)"
                                + (horarioDoJogo(dia?.horario).map { ", às \($0)" } ?? ""))
            Text(linha1).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color)
                .multilineTextAlignment(.center).frame(maxWidth: .infinity).padding(.top, 10)
            if !linha2.isEmpty {
                Text(linha2).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color)
                    .multilineTextAlignment(.center).frame(maxWidth: .infinity)
            }
            HStack { Spacer(); Pastilha(texto: textoFaltam(jogo.data, hoje: hoje), tom: .info); Spacer() }
                .padding(.top, 10)
            if analise != nil || convocacao != nil {
                HStack(spacing: 6) {
                    if let n = analise {
                        Image(systemName: "list.bullet.clipboard").font(.system(size: 14, weight: .semibold))
                            .foregroundColor(n > 0 ? c.acaoTinta.color : c.tinta3.color)
                            .accessibilityHidden(true)
                        Text(textoAnalise(n)).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).linhasAcessiveis(2)
                    }
                    Spacer(minLength: 4)
                    if let convocacao {
                        Button(action: convocacao) {
                            HStack(spacing: 6) {
                                if exportando { ProgressView().scaleEffect(0.7) } else {
                                    Image(systemName: "doc.richtext").font(.system(size: 14, weight: .semibold))
                                }
                                Text("Convocação (PDF)").font(Tipos.corpo13.comPeso(.seminegrito).font)
                            }
                            .foregroundColor(c.acaoTinta.color)
                            .frame(minHeight: ALVO_TOQUE)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .disabled(exportando)
                    }
                }
                .padding(.top, 10)
            }
        }
    }

    private func time(nosso: Bool, _ adv: String) -> some View {
        let c = tema.cores
        return VStack(spacing: 6) {
            EscudoDoTime(clube: clube, nosso: nosso, adversario: adv, tamanho: 48)
            Text(nosso ? (clube?.nome ?? "Nós") : adv)
                .font(Tipos.corpo13.comPeso(.seminegrito).font).foregroundColor(c.tinta.color)
                .multilineTextAlignment(.center).linhasAcessiveis(2)
        }
        .frame(maxWidth: .infinity)
    }
}

/// Resultado como placar: fio na cor do resultado, mandante em cima, placar tabular, chips embaixo.
struct LinhaResultadoPlacar: View {
    let jogo: JogoDaLista
    let clube: Clube?
    let campeonato: String?
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let r = resultadoDo(feitos: jogo.golsFeitos, sofridos: jogo.golsSofridos)
        let adv = (jogo.adversario ?? "").isEmpty ? "Adversário" : (jogo.adversario ?? "")
        let nome = clube?.nome ?? "Nós"
        let nos = (nosso: true, nome: nome, gols: jogo.golsFeitos, outro: jogo.golsSofridos)
        let eles = (nosso: false, nome: adv, gols: jogo.golsSofridos, outro: jogo.golsFeitos)
        let linhas = jogo.local == "away" ? [eles, nos] : [nos, eles]
        let meta = [rotuloDiaCurto(jogo.data), rotuloLocal(jogo.local)].compactMap { $0 }.joined(separator: " · ")
        return HStack(spacing: 12) {
            Capsule().fill(c.doResultado(r).color).frame(width: 4)
            VStack(alignment: .leading, spacing: 4) {
                ForEach(Array(linhas.enumerated()), id: \.offset) { _, l in
                    HStack(spacing: 8) {
                        EscudoDoTime(clube: clube, nosso: l.nosso, adversario: adv, tamanho: 22)
                        Text(l.nome).font(Tipos.corpo15.comPeso(l.nosso ? .seminegrito : .regular).font)
                            .foregroundColor(c.tinta.color).lineLimit(1)
                        Spacer(minLength: 8)
                        Text("\(l.gols)").font(Tipos.placar.font)
                            .foregroundColor(l.gols >= l.outro ? c.tinta.color : c.tinta3.color)
                    }
                }
                HStack(spacing: 6) {
                    Text(meta).font(Tipos.corpo13.comTamanho(12).font).foregroundColor(c.tinta2.color).lineLimit(1)
                    if let campeonato { Pastilha(texto: campeonato, tom: .neutro) }
                }
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .padding(.vertical, 10)
        .frame(minHeight: 76)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(rotuloResultado(r)). \(linhas[0].nome) \(linhas[0].gols), \(linhas[1].nome) \(linhas[1].gols). "
                            + [meta, campeonato].compactMap { $0 }.joined(separator: ", "))
        .accessibilityAddTraits(.isButton)
    }
}
