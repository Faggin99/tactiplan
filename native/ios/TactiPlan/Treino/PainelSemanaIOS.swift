import SwiftUI
import TactiPlanKit

// Semana 1.1 ("Prancheta de bolso"): a FAIXA do clube no topo com a navegação da semana e o QUADRO DA
// SEMANA (ímãs por pilar, um por atividade — a Início do web no bolso); o cartão de INDICADORES sobe
// sobre a faixa; o "Hoje" lista as atividades; a Programação mostra chips coloridos. A regra está no
// Kit (PainelSemana.swift). Paridade: ui/semana/PainelSemanaUi.kt (Android).

/// Quanto do fim do cabeçalho fica FORA da faixa (o cartão de baixo "sobe" sobre ela).
let SOBRA_FAIXA: CGFloat = 52

/// Fundo da faixa do topo: a cor do clube até `sobra` pt antes do fim (o cartão de baixo sobe sobre ela).
struct FundoFaixa: ViewModifier {
    var sobra: CGFloat
    @Environment(\.tema) private var tema
    func body(content: Content) -> some View {
        content.background(alignment: .top) {
            Rectangle().fill(tema.cores.faixa.color).padding(.bottom, sobra)
        }
    }
}

/// Ímã do quadro (círculo com brilho discreto, como o ímã da prancheta).
struct Ima: View {
    let cor: Color
    var tamanho: CGFloat = 14
    var body: some View {
        Circle().fill(cor)
            .frame(width: tamanho, height: tamanho)
            .overlay(alignment: .topLeading) {
                Circle().fill(Color.white.opacity(0.45))
                    .frame(width: tamanho * 0.3, height: tamanho * 0.3)
                    .offset(x: tamanho * 0.22, y: tamanho * 0.18)
            }
            .accessibilityHidden(true)
    }
}

/// O cabeçalho da Semana: faixa com escudo, "Semana 49 · 30 nov – 6 dez", setas; o quadro numa placa
/// (superfície) e o cartão de indicadores meio sobre a faixa.
struct FaixaSemana: View {
    let clube: Clube?
    let semana: SemanaISO
    let colunas: [ColunaQuadro]
    let indicadores: IndicadoresSemana?
    let hoje: String
    let carregando: Bool
    let foraDeHoje: Bool
    let mudarSemana: (Int) -> Void
    let abrirDia: (String) -> Void
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        VStack(spacing: 12) {
            HStack(spacing: 10) {
                LogoClube(personalizacao: clube?.personalizacao, tamanho: 36)
                VStack(alignment: .leading, spacing: 0) {
                    Text("Semana \(semana.numero)").font(Tipos.secao15.font).foregroundColor(c.sobreFaixa.color).lineLimit(1)
                    Text(rotuloPeriodo(semana)).tipo(Tipos.corpo13).foregroundColor(c.sobreFaixa2.color).lineLimit(1)
                }
                .accessibilityElement(children: .combine)
                .accessibilityLabel("Semana \(semana.numero), de \(rotuloPeriodo(semana))")
                Spacer(minLength: 0)
                if foraDeHoje {
                    Button { mudarSemana(0) } label: {
                        Text("Hoje").font(Tipos.corpo13.comPeso(.seminegrito).font)
                            .foregroundColor(c.sobreFaixa.color)
                            .padding(.horizontal, 12).padding(.vertical, 6)
                            .background(Capsule().fill(c.faixaControle.color))
                            .frame(minHeight: ALVO_TOQUE)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
                botao("chevron.left", "Semana anterior") { mudarSemana(-1) }
                botao("chevron.right", "Próxima semana") { mudarSemana(1) }
            }
            QuadroSemana(colunas: colunas, hoje: hoje, carregando: carregando, abrirDia: abrirDia)
            if let indicadores { CartaoIndicadores(i: indicadores) }
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
        .padding(.bottom, indicadores == nil ? 16 : 0)
        .modifier(FundoFaixa(sobra: indicadores == nil ? 0 : SOBRA_FAIXA))
        .gesture(DragGesture(minimumDistance: 30).onEnded { g in
            if g.translation.width < -60 { mudarSemana(1) } else if g.translation.width > 60 { mudarSemana(-1) }
        })
    }

    private func botao(_ icone: String, _ rotulo: String, _ acao: @escaping () -> Void) -> some View {
        let c = tema.cores
        return Button(action: acao) {
            Image(systemName: icone)
                .font(.system(size: 15, weight: .semibold))
                .foregroundColor(c.sobreFaixa.color)
                .frame(width: 36, height: 36)
                .background(Circle().fill(c.faixaControle.color))
                .frame(width: ALVO_TOQUE, height: ALVO_TOQUE)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(rotulo)
    }
}

private let MAX_IMAS = 5

/// A placa do quadro: 7 colunas (SEG–DOM) com os ímãs; toque na coluna abre o dia.
struct QuadroSemana: View {
    let colunas: [ColunaQuadro]
    let hoje: String
    let carregando: Bool
    let abrirDia: (String) -> Void
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        HStack(alignment: .top, spacing: 4) {
            ForEach(colunas) { col in
                Button { abrirDia(col.data) } label: { coluna(col, hoje: col.data == hoje) }
                    .buttonStyle(.plain)
                    .accessibilityLabel(rotuloColunaQuadro(col) + (col.data == hoje ? ", hoje" : ""))
                    .accessibilityHint("Abre o dia")
            }
        }
        .padding(6)
        .background(RoundedRectangle(cornerRadius: CGFloat(Tokens.raioCard), style: .continuous).fill(c.superficie.color))
    }

    private func coluna(_ col: ColunaQuadro, hoje: Bool) -> some View {
        let c = tema.cores
        let forma = RoundedRectangle(cornerRadius: 10, style: .continuous)
        let pequeno = Tipos.legenda11.comTamanho(10)
        return VStack(spacing: 0) {
            Text(col.sigla).font(pequeno.comPeso(.seminegrito).font)
                .foregroundColor(hoje ? c.acaoTinta.color : c.tinta2.color).lineLimit(1)
            Text(col.numero).font(Tipos.secao15.tabulares().font)
                .foregroundColor(hoje ? c.acaoTinta.color : c.tinta.color).lineLimit(1)
            VStack(spacing: 4) {
                if carregando {
                    ForEach(0..<2, id: \.self) { _ in Circle().fill(c.skeleton.color).frame(width: 14, height: 14) }
                } else if col.tipo == .jogo {
                    Text("JOGO!").font(pequeno.comPeso(.negrito).font).foregroundColor(c.erro.color).lineLimit(1)
                        .minimumScaleFactor(0.7)
                    if let j = col.jogo { EscudoAdversario(jogo: j, tamanho: 24) }
                } else if col.tipo == .descanso {
                    Image(systemName: "moon").font(.system(size: 14, weight: .semibold)).foregroundColor(c.tinta3.color)
                    Text("Folga").font(pequeno.font).foregroundColor(c.tinta2.color).lineLimit(1).minimumScaleFactor(0.7)
                } else if col.tipo == .avaliacao && col.imas.isEmpty {
                    Image(systemName: "checklist").font(.system(size: 14, weight: .semibold)).foregroundColor(c.acaoTinta.color)
                    Text("Aval.").font(pequeno.font).foregroundColor(c.tinta2.color).lineLimit(1)
                } else if col.vazio {
                    Text("—").tipo(Tipos.corpo13).foregroundColor(c.tinta3.color)
                } else {
                    ForEach(Array(col.imas.prefix(MAX_IMAS).enumerated()), id: \.offset) { _, p in Ima(cor: corDoPilar(p)) }
                    if col.imas.count > MAX_IMAS {
                        Text("+\(col.imas.count - MAX_IMAS)").font(pequeno.comPeso(.seminegrito).font).foregroundColor(c.tinta2.color)
                    }
                    if col.avaliacao {
                        Image(systemName: "checklist").font(.system(size: 10, weight: .semibold)).foregroundColor(c.acaoTinta.color)
                    }
                }
            }
            .frame(minHeight: 70, alignment: .top)
            .padding(.top, 6)
            Spacer(minLength: 0)
            if col.transicao {
                Capsule().fill(c.sinalAmbar.color).frame(width: 22, height: 3).padding(.top, 4)
            }
            Text(col.minutos > 0 ? "\(col.minutos)′" : " ")
                .font(Tipos.legenda11.comPeso(.seminegrito).tabulares().font)
                .foregroundColor(c.tinta2.color).lineLimit(1).minimumScaleFactor(0.7)
                .padding(.top, 4)
        }
        .padding(.horizontal, 2)
        .padding(.vertical, 6)
        .frame(maxWidth: .infinity, minHeight: 148)
        .background(forma.fill(col.tipo == .descanso ? c.neutroFundo.color.opacity(0.6) : c.fundo.color))
        .overlay(forma.stroke(hoje ? c.acaoTinta.color : Color.clear, lineWidth: 1.5))
        .contentShape(forma)
    }
}

/// Só o escudo do ADVERSÁRIO (a coluna do quadro é estreita). Sem imagem: a sigla numa placa.
struct EscudoAdversario: View {
    let jogo: Dia
    var tamanho: CGFloat = 24
    @EnvironmentObject private var app: AppEstado
    @Environment(\.tema) private var tema

    var body: some View {
        let nome = (jogo.adversario ?? "").trimmingCharacters(in: .whitespaces)
        PlacaEscudo(nome: nome.isEmpty ? "Adversário" : nome, url: urlDoServidor(jogo.adversarioLogo, base: app.base),
                    nosso: false, tamanho: tamanho)
    }
}

/// Escudo de um time: a imagem (quando há) ou a sigla numa placa (o nosso na cor do clube, o deles em cinza).
struct PlacaEscudo: View {
    let nome: String
    var url: String?
    var nosso = false
    var tamanho: CGFloat = 28
    @Environment(\.tema) private var tema

    var body: some View {
        Group {
            if let s = url, let u = URL(string: s) {
                AsyncImage(url: u) { fase in
                    if let img = fase.image { img.resizable().scaledToFit() } else { placa }
                }
            } else {
                placa
            }
        }
        .frame(width: tamanho, height: tamanho)
        .accessibilityHidden(true)
    }

    private var placa: some View {
        let c = tema.cores
        let sigla = siglaDoEscudo(nome)
        return RoundedRectangle(cornerRadius: tamanho * 0.22, style: .continuous)
            .fill(nosso ? c.acao.color : c.sinalNeutro.color)
            .overlay(Text(sigla).font(.system(size: tamanho * (sigla.count > 2 ? 0.3 : 0.38), weight: .heavy))
                .foregroundColor(nosso ? c.sobreAcao.color : .white)
                .minimumScaleFactor(0.5).lineLimit(1))
    }
}

/// Os 3 indicadores da semana + a barra dos pilares.
struct CartaoIndicadores: View {
    let i: IndicadoresSemana
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let s = textoSessoes(i), m = textoMinutos(i), p = textoPilar(i)
        Cartao(preenchimento: EdgeInsets(top: 14, leading: 14, bottom: 14, trailing: 14)) {
            HStack(alignment: .top, spacing: 10) {
                Indicador(rotulo: "Sessões", valor: "\(i.sessoes)", contexto: s.contexto)
                Rectangle().fill(c.borda.color).frame(width: 1)
                Indicador(rotulo: "Minutos", valor: "\(i.minutos)", contexto: m.contexto)
                Rectangle().fill(c.borda.color).frame(width: 1)
                Indicador(rotulo: "Pilar", valor: p.valor, contexto: p.contexto)
            }
            .fixedSize(horizontal: false, vertical: true)
            if i.minutosPorPilar.contains(where: { $0.minutos > 0 }) {
                BarraDePilares(partes: i.minutosPorPilar).padding(.top, 12)
                LayoutFluxo(espaco: 12) {
                    ForEach(i.minutosPorPilar.filter { $0.minutos > 0 }, id: \.pilar) { p in
                        HStack(spacing: 4) {
                            Circle().fill(corDoPilar(p.pilar)).frame(width: 8, height: 8)
                            Text(rotuloPilar(p.pilar)).tipo(Tipos.legenda11).foregroundColor(c.tinta2.color)
                        }
                    }
                }
                .padding(.top, 6)
                .accessibilityHidden(true)
            }
        }
        .accessibilityElement(children: .contain)
    }
}

/// Barra empilhada dos pilares (por minutos).
struct BarraDePilares: View {
    let partes: [PilarMinutos]
    var altura: CGFloat = 6

    var body: some View {
        let vivas = partes.filter { $0.minutos > 0 }
        let total = max(1, vivas.reduce(0) { $0 + $1.minutos })
        GeometryReader { g in
            HStack(spacing: 2) {
                ForEach(vivas, id: \.pilar) { p in
                    Rectangle().fill(corDoPilar(p.pilar))
                        .frame(width: max(2, (g.size.width - CGFloat(max(0, vivas.count - 1)) * 2) * CGFloat(p.minutos) / CGFloat(total)))
                }
            }
        }
        .frame(height: altura)
        .clipShape(Capsule())
        .accessibilityHidden(true)
    }
}

/// Ação do topo com NOME (pílula): Estatísticas · Arquivos (3) · Exportar.
struct PilulaAcao: View {
    let rotulo: String
    let icone: String
    var contador: Int?
    var ocupado = false
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        HStack(spacing: 6) {
            if ocupado { ProgressView().scaleEffect(0.7) } else {
                Image(systemName: icone).font(.system(size: 14, weight: .semibold)).foregroundColor(c.acaoTinta.color)
            }
            Text(rotulo).font(Tipos.corpo13.comPeso(.seminegrito).font).foregroundColor(c.tinta.color).lineLimit(1)
            if let contador, contador > 0 {
                Text("\(contador)").font(Tipos.legenda11.comPeso(.seminegrito).tabulares().font)
                    .foregroundColor(c.sobreAcao.color)
                    .padding(.horizontal, 6).padding(.vertical, 1)
                    .background(Capsule().fill(c.acao.color))
            }
        }
        .padding(.horizontal, 12)
        .frame(minHeight: 36)
        .background(Capsule().fill(c.superficie.color))
        .overlay(Capsule().stroke(c.borda.color, lineWidth: 1))
        .frame(minHeight: ALVO_TOQUE)
        .contentShape(Rectangle())
    }
}

/// Cartão "Hoje": treino = uma linha por atividade; jogo = os escudos e "Abrir o jogo".
struct CartaoHoje: View {
    let dia: Dia
    let clube: Clube?
    let tema: TemaDoMes?
    let abrirDia: () -> Void
    let abrirJogo: ((String) -> Void)?
    @Environment(\.tema) private var temaApp

    var body: some View {
        let c = temaApp.cores
        let jogo = periodoDeJogo(dia)
        let r = resumoDoDiaInteiro(dia)
        let ativs = atividadesDoDia(dia)
        let acao: (rotulo: String, aoTocar: () -> Void)
        if let id = jogo?.id, let abrirJogo { acao = ("Abrir o jogo", { abrirJogo(id) }) } else { acao = ("Abrir o dia", abrirDia) }
        return CartaoSecao("Hoje · \(rotuloDiaMinusculo(dia.data))", icone: "clock", acao: acao) {
            if let jogo {
                let f = fraseDoJogo(jogo)
                HStack(spacing: 12) {
                    EscudosDoJogo(clube: clube, jogo: jogo, tamanho: 36)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(f.titulo).font(Tipos.corpo15.comPeso(.seminegrito).font).foregroundColor(c.tinta.color).linhasAcessiveis(2)
                        if let d = f.detalhe { Text(d).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color) }
                    }
                    Spacer(minLength: 0)
                }
                .padding(.top, 8)
            } else {
                Text(cabecalhoHoje(dia)).font(Tipos.corpo15.comPeso(.seminegrito).font).foregroundColor(c.tinta.color)
                    .linhasAcessiveis(2).padding(.top, 6)
                if let av = r.avaliacao, r.tipo != .avaliacao { Pastilha(texto: "Avaliação: \(av)", tom: .info).padding(.top, 4) }
            }
            if !ativs.isEmpty {
                VStack(spacing: 0) {
                    ForEach(Array(ativs.enumerated()), id: \.offset) { i, a in
                        if i > 0 { Divisoria() }
                        LinhaAtividadeHoje(a: a)
                    }
                }
                .padding(.top, 6)
            } else if jogo == nil && r.tipo == .treino {
                Text("Nenhuma atividade planejada").tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).padding(.top, 4)
            } else if r.tipo == .descanso {
                Text("Dia de descanso").tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).padding(.top, 4)
            }
            if let frase = tema?.frase {
                Text(frase).tipo(Tipos.corpo13).foregroundColor(c.tinta2.color).padding(.top, 8)
            }
        }
    }
}

private struct LinhaAtividadeHoje: View {
    let a: AtividadeDoDia
    @Environment(\.tema) private var tema

    var body: some View {
        let c = tema.cores
        let meta = [a.periodo, a.bloco == a.titulo ? nil : a.bloco].compactMap { $0 }.joined(separator: " · ")
        HStack(spacing: 10) {
            Circle().fill(corDoPilar(a.pilar)).frame(width: 10, height: 10)
            VStack(alignment: .leading, spacing: 1) {
                Text(a.titulo).tipo(Tipos.corpo15).foregroundColor(c.tinta.color).linhasAcessiveis()
                if !meta.isEmpty || a.goleiro || a.transicao {
                    HStack(spacing: 6) {
                        if !meta.isEmpty { Text(meta).font(Tipos.corpo13.comTamanho(12).font).foregroundColor(c.tinta2.color).lineLimit(1) }
                        if a.goleiro { Text("paralelo").tipo(Tipos.legenda11).foregroundColor(c.tinta2.color) }
                        if a.transicao { Text("transição").tipo(Tipos.legenda11).foregroundColor(c.avisoTinta.color) }
                    }
                }
            }
            Spacer(minLength: 8)
            if a.minutos > 0 {
                Text("\(a.minutos)′").font(Tipos.corpo15.comPeso(.seminegrito).tabulares().font)
                    .foregroundColor(a.goleiro || a.transicao ? c.tinta2.color : c.tinta.color)
            }
        }
        .padding(.vertical, 6)
        .frame(minHeight: 44)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel([a.periodo, a.titulo, a.pilar.map { rotuloPilar($0) }, a.minutos > 0 ? "\(a.minutos) minutos" : nil,
                             a.goleiro ? "treino de goleiro, paralelo" : nil, a.transicao ? "transição" : nil]
            .compactMap { $0 }.joined(separator: ", "))
    }
}

/// Linha do dia na Programação (1.1): data, título, chips de atividade na cor do pilar e o detalhe.
struct LinhaDiaProgramacao: View {
    let dia: Dia
    let hoje: Bool
    var clube: Clube?
    @Environment(\.tema) private var tema
    @Environment(\.colorScheme) private var esquema

    var body: some View {
        let c = tema.cores
        let r = resumoDoDiaInteiro(dia)
        var semExtras = r
        semExtras.minutosGoleiro = 0
        semExtras.transicao = false
        let det = detalheDaLinha(semExtras)
        let chips = chipsDoDia(dia)
        let jogo = periodoDeJogo(dia)
        let sd = siglaEDia(dia.data)
        return HStack(alignment: .top, spacing: 12) {
            VStack(spacing: 0) {
                Text(sd.sigla).font(Tipos.legenda11.comPeso(.seminegrito).font)
                Text(sd.dia).font(Tipos.cabecalho17.tabulares().font)
            }
            .foregroundColor(hoje ? c.sobreAcao.color : c.tinta.color)
            .frame(width: 44)
            .padding(.vertical, 6)
            .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(hoje ? c.acao.color : c.fundo.color))
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    if r.tipo == .descanso { Image(systemName: "moon").foregroundColor(c.tinta2.color) }
                    if r.tipo == .avaliacao { Image(systemName: "checklist").foregroundColor(c.acaoTinta.color) }
                    Text(tituloDaLinhaDoDia(dia))
                        .font(Tipos.corpo15.comPeso(.seminegrito).font)
                        .foregroundColor(c.tinta.color)
                        .linhasAcessiveis()
                    if let selo = seloPeriodos(dia) { Pastilha(texto: selo, tom: .neutro) }
                }
                if let jogo { EscudosDoJogo(clube: clube, jogo: jogo, tamanho: 24) }
                if r.transicao { Capsule().fill(c.sinalAmbar.color).frame(width: 40, height: 3) }
                if !chips.atividades.isEmpty || r.minutosGoleiro > 0 {
                    LayoutFluxo(espaco: 6) {
                        ForEach(Array(chipsTexto(chips, goleiro: r.minutosGoleiro).enumerated()), id: \.offset) { _, item in
                            chip(item)
                        }
                    }
                }
                if !det.isEmpty || r.anexos > 0 {
                    HStack(spacing: 6) {
                        if !det.isEmpty { Text(det) }
                        if r.anexos > 0 {
                            Label("\(r.anexos)", systemImage: "paperclip")
                                .accessibilityLabel(contagem(r.anexos, "anexo", "anexos"))
                        }
                    }
                    .tipo(Tipos.corpo13)
                    .foregroundColor(c.tinta2.color)
                }
            }
            Spacer(minLength: 0)
            Seta().padding(.top, 4)
        }
        .padding(.vertical, 10)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(rotuloAcessivel(r, chips))
        .accessibilityAddTraits(.isButton)
    }

    /// Itens dos chips: "pilar|título" para atividade, "|+1" e "|+30′ gol" para os neutros.
    private func chipsTexto(_ ch: ChipsDoDia, goleiro: Int) -> [String] {
        var l = ch.atividades.map { "\($0.pilar ?? "")|\($0.titulo)" }
        if ch.mais > 0 { l.append("|+\(ch.mais)") }
        if goleiro > 0 { l.append("|+\(goleiro)′ gol") }
        return l
    }

    @ViewBuilder
    private func chip(_ item: String) -> some View {
        let c = tema.cores
        let partes = item.split(separator: "|", maxSplits: 1, omittingEmptySubsequences: false).map(String.init)
        let pilar = partes.first ?? ""
        let texto = partes.count > 1 ? partes[1] : item
        if texto.hasPrefix("+") && pilar.isEmpty {
            Text(texto).font(Tipos.corpo13.comTamanho(12).comPeso(.medio).tabulares().font)
                .foregroundColor(c.tinta2.color)
                .padding(.horizontal, 8).padding(.vertical, 3)
                .background(Capsule().fill(c.neutroFundo.color))
        } else {
            let cor = pilar.isEmpty ? c.tinta3.color : corDoPilar(pilar)
            HStack(spacing: 5) {
                Circle().fill(cor).frame(width: 7, height: 7)
                Text(texto).font(Tipos.corpo13.comTamanho(12).comPeso(.medio).font).foregroundColor(c.tinta.color).lineLimit(1)
            }
            .padding(.horizontal, 8).padding(.vertical, 3)
            .frame(maxWidth: 200, alignment: .leading)
            .background(Capsule().fill(cor.opacity(esquema == .dark ? 0.22 : 0.12)))
        }
    }

    private func rotuloAcessivel(_ r: ResumoDia, _ ch: ChipsDoDia) -> String {
        var p = [rotuloDiaCurto(dia.data) + (hoje ? ", hoje" : ""), tituloDaLinhaDoDia(dia)]
        if let h = periodoDeJogo(dia).flatMap({ horarioDoJogo($0.horario) }) { p.append("às \(h)") }
        if let selo = seloPeriodos(dia) { p.append(divisaoMinutos(dia).map { "\(selo): \($0) minutos" } ?? selo) }
        if !ch.atividades.isEmpty {
            p.append(ch.atividades.map(\.titulo).joined(separator: ", ") + (ch.mais > 0 ? " e mais \(ch.mais)" : ""))
        }
        let d = detalheDaLinha(r)
        if !d.isEmpty { p.append(d) }
        if r.anexos > 0 { p.append(contagem(r.anexos, "anexo", "anexos")) }
        return p.joined(separator: ". ")
    }
}
