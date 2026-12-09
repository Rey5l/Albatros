import Charts
import SharedLogic
import SwiftUI

struct AreaDetailView<Audit: View>: View {
    let row: AreaScore
    let history: [RatingPoint]
    @ViewBuilder let audit: () -> Audit

    @AppStorage("life_balance.goals") private var storedGoals = ""
    @State private var showingNewGoal = false

    var body: some View {
        let goals = GoalStore(stored: storedGoals).goalsIn(areaId: row.area.id)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                areaIcon(row.area.id)
                VStack(alignment: .leading, spacing: 4) {
                    Text(row.area.title).font(.largeTitle.weight(.semibold))
                    Text(row.area.prompt).foregroundStyle(LifeStyle.quiet)
                }
                VStack(alignment: .leading, spacing: 6) {
                    Text(history.isEmpty ? "Пример оценки" : "Текущая оценка")
                        .font(.subheadline).foregroundStyle(LifeStyle.quiet)
                    Text("\(row.score) из 10").font(.title.bold()).foregroundStyle(LifeStyle.teal)
                    if row.previous != nil {
                        Text("К прошлому аудиту  \(row.changeLabel)")
                            .font(.subheadline).foregroundStyle(LifeStyle.quiet)
                    }
                }
                .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                .background(.white, in: .rect(cornerRadius: 20))
                VStack(alignment: .leading, spacing: 10) {
                    Text("История оценок").font(.headline).accessibilityAddTraits(.isHeader)
                    if let first = history.first, let last = history.last {
                        RatingChart(history: history, first: first.atMillis, last: last.atMillis)
                    } else {
                        Text("После первого аудита здесь появится ваша оценка.")
                            .font(.subheadline).foregroundStyle(LifeStyle.quiet)
                    }
                }
                .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                .background(.white, in: .rect(cornerRadius: 20))
                HStack {
                    Text("Цели в этой сфере").font(.headline).accessibilityAddTraits(.isHeader)
                    Spacer()
                    Button("Создать цель") { showingNewGoal = true }
                        .font(.subheadline.weight(.semibold)).foregroundStyle(LifeStyle.teal)
                        .padding(.vertical, 10).contentShape(Rectangle())
                }
                if goals.isEmpty {
                    Text("В этой сфере пока нет целей.").font(.subheadline).foregroundStyle(LifeStyle.quiet)
                }
                ForEach(goals, id: \.id) { goal in
                    NavigationLink {
                        GoalDetailView(goal: goal, area: row.area)
                    } label: {
                        HStack(spacing: 12) {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(goal.title).font(.headline)
                                Text("Нет действий").font(.caption).foregroundStyle(LifeStyle.quiet)
                            }
                            Spacer()
                            Image(systemName: "chevron.right").font(.caption).foregroundStyle(LifeStyle.quiet)
                        }
                        .padding(16).background(.white, in: .rect(cornerRadius: 20)).contentShape(Rectangle())
                    }
                }
                NavigationLink(destination: audit, label: { primaryLabel("Пройти аудит") })
            }
            .frame(maxWidth: .infinity, alignment: .leading).padding(22)
        }
        .background(LifeStyle.paper).navigationTitle("Сфера жизни").navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showingNewGoal) {
            GoalFormView(area: row.area) { title, description in
                guard showingNewGoal else { return }
                storedGoals = GoalStore(stored: storedGoals)
                    .add(area: row.area, title: title, description: description).encode()
                showingNewGoal = false
            }
            .presentationDragIndicator(.visible)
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
                        .font(.caption2).foregroundStyle(LifeStyle.quiet)
                }
            }
        }
        .chartYScale(domain: 1...10, range: .plotDimension(startPadding: 8, endPadding: 8))
        .chartYAxis {
            AxisMarks(position: .leading, values: [1, 5, 10]) {
                AxisGridLine().foregroundStyle(LifeStyle.mint)
                AxisValueLabel().foregroundStyle(LifeStyle.quiet)
            }
        }
        .frame(height: 152)
    }

    private func date(_ millis: Int64) -> Date {
        Date(timeIntervalSince1970: Double(millis) / 1000)
    }
}

private struct GoalFormView: View {
    let area: LifeArea
    let onCreate: (String, String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var title = ""
    @State private var description = ""

    var body: some View {
        let canCreate = GoalStoreKt.isValidGoalTitle(title: title)
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("Новая цель").font(.largeTitle.weight(.semibold))
                    Text("Название цели").font(.subheadline)
                    TextField("Название цели", text: $title, prompt: Text("Например, пробежать 10 км"))
                        .padding(14).background(.white, in: .rect(cornerRadius: 15))
                        .accessibilityLabel("Название цели")
                    Text("Сфера жизни").font(.subheadline)
                    HStack(spacing: 10) {
                        areaIcon(area.id)
                        Text(area.title).font(.headline)
                    }
                    .padding(10).frame(maxWidth: .infinity, alignment: .leading)
                    .background(.white, in: .rect(cornerRadius: 15))
                    Text("Описание (необязательно)").font(.subheadline)
                    TextField("Описание (необязательно)", text: $description, prompt: Text("Что вы хотите изменить?"), axis: .vertical)
                        .lineLimit(3...6).padding(14).background(.white, in: .rect(cornerRadius: 15))
                        .accessibilityLabel("Описание (необязательно)")
                    Button {
                        onCreate(title, description)
                    } label: {
                        primaryLabel("Создать цель")
                    }
                    .disabled(!canCreate).opacity(canCreate ? 1 : 0.45)
                }
                .padding(22)
            }
            .background(LifeStyle.paper)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Отмена") { dismiss() }.foregroundStyle(LifeStyle.teal)
                }
            }
        }
        .foregroundStyle(LifeStyle.ink).tint(LifeStyle.teal)
    }
}

private struct GoalDetailView: View {
    let goal: Goal
    let area: LifeArea

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text(area.title).font(.caption.weight(.semibold)).foregroundStyle(LifeStyle.teal)
                    .padding(.horizontal, 12).padding(.vertical, 5).background(LifeStyle.mint, in: .capsule)
                Text(goal.title).font(.largeTitle.weight(.semibold))
                if !goal.descriptionText.isEmpty {
                    Text(goal.descriptionText).foregroundStyle(LifeStyle.quiet)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading).padding(22)
        }
        .background(LifeStyle.paper).navigationTitle("Цель").navigationBarTitleDisplayMode(.inline)
    }
}
