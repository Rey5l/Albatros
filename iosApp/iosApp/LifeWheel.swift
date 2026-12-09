import SwiftUI
import Darwin
import SharedLogic

enum LifeStyle {
    static let paper = Color(red: 0.977, green: 0.973, blue: 0.957)
    static let ink = Color(red: 0.14, green: 0.18, blue: 0.16)
    static let quiet = Color(red: 0.36, green: 0.42, blue: 0.40)
    static let teal = Color(red: 0.015, green: 0.30, blue: 0.27)
    static let mint = Color(red: 0.90, green: 0.95, blue: 0.92)
    static let coral = Color(red: 0.77, green: 0.45, blue: 0.40)
}

struct LifeWheel: View {
    let journal: LifeJournal
    private let washes: [UInt32] = [
        0xF4E4C9, 0xEDEDD1, 0xDCECD8, 0xD5E9E1, 0xD9EBEE, 0xDFE5F0,
        0xEAE3EF, 0xF1DFE8, 0xF3DFDA, 0xF1E2D2, 0xF0E6D8, 0xE8E8CF
    ]

    var body: some View {
        Canvas { context, size in
            let rows = journal.rows
            let c = CGPoint(x: size.width / 2, y: size.height / 2)
            let radius = min(size.width * 0.295, size.height * 0.397)
            let step = 360 / Double(rows.count)
            func point(_ i: Int, _ r: CGFloat) -> CGPoint {
                let angle = (Double(i) * step - 90) * .pi / 180
                return CGPoint(x: c.x + CGFloat(Darwin.cos(angle)) * r,
                               y: c.y + CGFloat(Darwin.sin(angle)) * r)
            }
            func ring(_ r: CGFloat) -> Path {
                Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))
            }
            for i in rows.indices {
                let start = (Double(i) - 0.5) * step - 90
                var sector = Path()
                sector.move(to: c)
                sector.addArc(center: c, radius: radius, startAngle: .degrees(start),
                              endAngle: .degrees(start + step), clockwise: false)
                sector.closeSubpath()
                let rgb = washes[i % washes.count]
                let color = Color(red: Double(rgb >> 16) / 255, green: Double((rgb >> 8) & 255) / 255,
                                  blue: Double(rgb & 255) / 255)
                context.fill(sector, with: .color(color))
            }
            for level in 1...10 {
                context.stroke(ring(radius * CGFloat(level) / 10),
                               with: .color(LifeStyle.teal.opacity(level == 10 ? 0.24 : 0.10)), lineWidth: 0.7)
            }
            for i in rows.indices {
                var spoke = Path()
                spoke.move(to: c)
                spoke.addLine(to: point(i, radius))
                context.stroke(spoke, with: .color(LifeStyle.teal.opacity(0.14)), lineWidth: 0.7)
            }
            func trace(_ scores: [Int32], previous: Bool) {
                guard scores.count == rows.count else { return }
                let dots = scores.enumerated().map { point($0.offset, radius * CGFloat($0.element) / 10) }
                var path = Path()
                path.addLines(dots)
                path.closeSubpath()
                if !previous { context.fill(path, with: .color(LifeStyle.teal.opacity(0.13))) }
                context.stroke(path, with: .color(previous ? LifeStyle.coral : LifeStyle.teal),
                               style: StrokeStyle(lineWidth: previous ? 1.6 : 2, lineJoin: .round, dash: previous ? [4, 3] : []))
                if !previous {
                    for dot in dots {
                        context.fill(Path(ellipseIn: CGRect(x: dot.x - 2.4, y: dot.y - 2.4, width: 4.8, height: 4.8)),
                                     with: .color(LifeStyle.teal))
                    }
                }
            }
            trace(rows.compactMap { $0.previous?.int32Value }, previous: true)
            trace(rows.map { $0.score }, previous: false)
            let number = context.resolve(Text(journal.balanceLabel).font(.system(size: 23, weight: .semibold)).foregroundStyle(LifeStyle.ink))
            let bounds = number.measure(in: size)
            let badge = CGRect(x: c.x - bounds.width / 2 - 3, y: c.y - bounds.height / 2,
                               width: bounds.width + 6, height: bounds.height)
            context.fill(Path(roundedRect: badge, cornerRadius: 8), with: .color(LifeStyle.paper.opacity(0.95)))
            context.draw(number, at: c)
            for (i, row) in rows.enumerated() {
                let p = point(i, radius + 10)
                let label = context.resolve(Text(row.area.title).font(.system(size: 10)).foregroundStyle(LifeStyle.quiet))
                let width = label.measure(in: size).width
                let dx = (p.x - c.x) / radius
                let left = dx > 0.2 ? p.x : dx < -0.2 ? p.x - width : p.x - width / 2
                context.draw(label, at: CGPoint(x: max(0, min(left, size.width - width)), y: p.y), anchor: .leading)
            }
        }
        .frame(height: 220)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Колесо баланса, \(journal.rows.count) сфер. Средняя оценка \(journal.balanceLabel) из 10")
    }
}
