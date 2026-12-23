import Charts
import SharedLogic
import SwiftUI

struct AreaDetailView: View {
    let row: AreaScore
    let history: [RatingPoint]
    @Binding var storedGoals: String
    let startAudit: () -> Void
    @State private var showingNewGoal = false

    var body: some View {
        let goals = GoalStore(stored: storedGoals).goalsIn(areaId: row.area.id)
        List {
            Section {
                HStack(spacing: 12) {
                    areaIcon(row.area.id)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(row.area.title).font(.title2.bold()).accessibilityAddTraits(.isHeader)
                        Text(row.area.prompt).font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                .padding(.vertical, 4)
                VStack(alignment: .leading, spacing: 8) {
                    Text(history.isEmpty ? "Пример оценки" : "Текущая оценка")
                        .font(.subheadline).foregroundStyle(.secondary)
                    Text("\(row.score) из 10").font(.title.bold()).foregroundStyle(LifeStyle.teal)
                    if row.previous != nil {
                        Text("К прошлому аудиту: \(row.changeLabel)").foregroundStyle(.secondary)
                    }
                }
                .padding(.vertical, 4)
            }
            Section("История оценок") {
                if let first = history.first, let last = history.last {
                    RatingChart(history: history, first: first.atMillis, last: last.atMillis)
                } else {
                    Text("После первого аудита здесь появится ваша оценка.").foregroundStyle(.secondary)
                }
                Button("Пройти аудит", action: startAudit)
            }
            Section("Цели в этой сфере") {
                if goals.isEmpty {
                    Text("В этой сфере пока нет целей.").foregroundStyle(.secondary)
                }
                ForEach(goals, id: \.id) { goal in
                    NavigationLink(value: LifeRoute.goal(goal.id)) {
                        VStack(alignment: .leading, spacing: 6) {
                            Text(goal.title).font(.headline)
                            let progress = goal.progress
                            Text(progress.total == 0 ? "Нет действий" : "Выполнено \(progress.completed) из \(progress.total)")
                                .font(.subheadline).foregroundStyle(.secondary)
                            if goal.isAchieved {
                                Label("Цель достигнута", systemImage: "checkmark.seal.fill")
                                    .font(.subheadline).foregroundStyle(LifeStyle.teal)
                            }
                            if progress.total > 0 { ProgressView(value: progress.fraction).accessibilityHidden(true) }
                        }.padding(.vertical, 4)
                    }
                }
                Button("Создать цель", systemImage: "plus") { showingNewGoal = true }
            }
        }
        .lifeList()
        .navigationTitle("Сфера жизни").navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showingNewGoal) {
            ItemEditor(kind: .goal(row.area), title: "", description: "") { title, description in
                guard showingNewGoal else { return }
                storedGoals = GoalStore(stored: storedGoals)
                    .add(area: row.area, title: title, description: description).encode()
                showingNewGoal = false
            }
        }
    }
}

private struct RatingChart: View {
    let history: [RatingPoint]
    let first: Int64
    let last: Int64

    var body: some View {
        let firstDate = date(first)
        let lastDate = date(last)
        let domain = first == last
            ? firstDate.addingTimeInterval(-43200)...lastDate.addingTimeInterval(43200)
            : firstDate...lastDate
        let sameDay = auditDate(first) == auditDate(last)
        let ticks = sameDay ? [date(first + (last - first) / 2)] : [firstDate, lastDate]
        Chart(history.indices, id: \.self) { index in
            let point = history[index]
            let time = date(point.atMillis)
            LineMark(x: .value("Дата аудита", time), y: .value("Оценка", Int(point.score)))
                .foregroundStyle(LifeStyle.teal)
                .accessibilityHidden(true)
            PointMark(x: .value("Дата аудита", time), y: .value("Оценка", Int(point.score)))
                .foregroundStyle(LifeStyle.teal)
                .accessibilityLabel(auditDate(point.atMillis))
                .accessibilityValue("\(point.score) из 10")
        }
        .chartXScale(domain: domain, range: .plotDimension(startPadding: 8, endPadding: 8))
        .chartXAxis {
            AxisMarks(values: ticks) { value in
                AxisValueLabel(anchor: sameDay ? .top : (value.index == 0 ? .topLeading : .topTrailing)) {
                    Text(auditDate(value.index == 0 ? first : last))
                        .font(.caption).foregroundStyle(.secondary)
                }
            }
        }
        .chartYScale(domain: 1...10, range: .plotDimension(startPadding: 8, endPadding: 8))
        .chartYAxis {
            AxisMarks(position: .leading, values: [1, 5, 10]) {
                AxisGridLine().foregroundStyle(Color.secondary.opacity(0.2))
                AxisValueLabel().foregroundStyle(.secondary)
            }
        }
        .frame(height: 152)
    }

    private func date(_ millis: Int64) -> Date {
        Date(timeIntervalSince1970: Double(millis) / 1000)
    }
}
