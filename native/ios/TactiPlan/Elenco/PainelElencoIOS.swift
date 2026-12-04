import SwiftUI
import TactiPlanKit

// Elenco 1.1: FAIXA de disponibilidade na cor do clube (ímãs verde/âmbar/vermelho, como a Início do web),
// o cartão do DM (motivo e "volta ~30/12") subindo sobre ela, a CAMISA com o número na cor do clube e o
// chip do setor (GOL/DEF/MEI/ATA). Regras no Kit (Disponibilidade.swift). Paridade: ui/elenco/PainelElencoUi.kt.

struct FaixaDisponibilidade<Destino: View>: View {
    let d: Disponibilidade
    let destino: (Atleta) -> Destino
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let temDm = !d.dm.isEmpty
        VStack(spacing: 14) {
            HStack(spacing: 8) {
                numero(d.disponiveis, d.disponiveis == 1 ? "disponível" : "disponíveis", c.sinalVerde.color)
                numero(d.transicao, "em transição", c.sinalAmbar.color)
                numero(d.dm.count, "no DM", c.sinalVermelho.color)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(textoDisponibilidade(d))
            if temDm {
                Cartao(preenchimento: EdgeInsets(top: 12, leading: 14, bottom: 6, trailing: 14)) {
                    HStack(spacing: 10) {
                        Text("DM").font(Tipos.legenda11.comPeso(.negrito).font).foregroundColor(c.erroTinta.color)
                            .frame(width: 28, height: 28)
                            .background(RoundedRectangle(cornerRadius: 8, style: .continuous).fill(c.erroFundo.color))
                            .accessibilityHidden(true)
                        RotuloSecao("Departamento médico")
                    }
                    ForEach(Array(d.dm.enumerated()), id: \.element.id) { i, n in
                        if i > 0 { Divisoria() }
                        NavigationLink { destino(n.atleta) } label: { linhaDm(n) }.buttonStyle(.plain)
                    }
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
        .padding(.bottom, temDm ? 0 : 18)
        .modifier(FundoFaixa(sobra: temDm ? 48 : 0))
    }

    private func numero(_ n: Int, _ rotulo: String, _ cor: Color) -> some View {
        let c = tema.cores
        return VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 8) {
                Ima(cor: cor, tamanho: 12)
                Text("\(n)").font(Tipos.indicador.font).foregroundColor(c.sobreFaixa.color)
            }
            Text(rotulo).tipo(Tipos.legenda11).foregroundColor(c.sobreFaixa2.color).linhasAcessiveis()
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(c.faixaControle.color))
    }

    private func linhaDm(_ n: NoDm) -> some View {
        let c = tema.cores
        let volta = textoVolta(n.lesao)
        let motivo = (n.lesao?.tipo).flatMap { $0.isEmpty ? nil : $0 } ?? "Lesionado"
        return HStack(spacing: 10) {
            VStack(alignment: .leading, spacing: 1) {
                Text(n.atleta.nome).font(Tipos.corpo15.comPeso(.seminegrito).font).foregroundColor(c.tinta.color).linhasAcessiveis()
                Text(motivo).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).linhasAcessiveis()
            }
            Spacer(minLength: 8)
            if let volta {
                Text(volta).font(Tipos.corpo13.comPeso(.seminegrito).tabulares().font)
                    .foregroundColor(c.erroTinta.color)
                    .padding(.horizontal, 10).padding(.vertical, 4)
                    .background(Capsule().fill(c.erroFundo.color))
            }
        }
        .padding(.vertical, 8)
        .frame(minHeight: 52)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel([n.atleta.nome, motivo, volta].compactMap { $0 }.joined(separator: ", "))
        .accessibilityAddTraits(.isButton)
    }
}

/// Camisa com o número, na cor do clube (avatar do atleta sem foto).
struct FormaCamisa: Shape {
    func path(in r: CGRect) -> Path {
        let w = r.width, h = r.height
        var p = Path()
        p.move(to: CGPoint(x: r.minX + w * 0.32, y: r.minY + h * 0.06))
        p.addQuadCurve(to: CGPoint(x: r.minX + w * 0.68, y: r.minY + h * 0.06), control: CGPoint(x: r.minX + w * 0.5, y: r.minY + h * 0.20))
        p.addLine(to: CGPoint(x: r.minX + w * 0.98, y: r.minY + h * 0.22))
        p.addLine(to: CGPoint(x: r.minX + w * 0.88, y: r.minY + h * 0.44))
        p.addLine(to: CGPoint(x: r.minX + w * 0.78, y: r.minY + h * 0.40))
        p.addLine(to: CGPoint(x: r.minX + w * 0.78, y: r.minY + h * 0.96))
        p.addLine(to: CGPoint(x: r.minX + w * 0.22, y: r.minY + h * 0.96))
        p.addLine(to: CGPoint(x: r.minX + w * 0.22, y: r.minY + h * 0.40))
        p.addLine(to: CGPoint(x: r.minX + w * 0.12, y: r.minY + h * 0.44))
        p.addLine(to: CGPoint(x: r.minX + w * 0.02, y: r.minY + h * 0.22))
        p.closeSubpath()
        return p
    }
}

struct CamisaNumero: View {
    let numero: Int
    var tamanho: CGFloat = 40
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        FormaCamisa().fill(c.acao.color)
            .frame(width: tamanho, height: tamanho)
            .overlay(Text("\(numero)").font(.system(size: tamanho * 0.32, weight: .bold)).foregroundColor(c.sobreAcao.color)
                .padding(.top, tamanho * 0.12))
            .accessibilityHidden(true)
    }
}

extension CoresTema {
    /// Chip da posição pelo setor: GOL âmbar, DEF azul, MEI verde, ATA vermelho.
    func doSetor(_ s: Setor?) -> Tom {
        switch s {
        case .gol: return .aviso
        case .def: return .info
        case .mei: return .ok
        case .ata: return .erro
        case nil: return .neutro
        }
    }
}

/// Chip da posição colorido pelo setor ("ZAG · D").
struct ChipPosicao: View {
    let texto: String
    let setor: Setor?
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let tom = c.doSetor(setor)
        Text(texto)
            .font(Tipos.legenda11.comPeso(.seminegrito).font)
            .foregroundColor(c.tinta(tom).color)
            .lineLimit(1)
            .padding(.horizontal, 6).padding(.vertical, 2)
            .background(RoundedRectangle(cornerRadius: 6, style: .continuous).fill(c.fundo(tom).color))
    }
}

/// Ponto da situação: verde disponível, âmbar transição, vermelho DM.
struct PontoSituacao: View {
    let dm: Bool
    let transicao: Bool
    @Environment(\.tema) private var tema
    var body: some View {
        let c = tema.cores
        Circle().fill(dm ? c.sinalVermelho.color : (transicao ? c.sinalAmbar.color : c.sinalVerde.color))
            .frame(width: 10, height: 10)
            .accessibilityHidden(true)
    }
}
