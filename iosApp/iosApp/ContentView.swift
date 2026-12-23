import SwiftUI
import SharedLogic

private let dateFormat: DateFormatter = {
    let format = DateFormatter()
    format.locale = Locale(identifier: "ru_RU")
    format.dateFormat = "d MMM yyyy"
    return format
}()

func auditDate(_ millis: Int64) -> String {
    dateFormat.string(from: Date(timeIntervalSince1970: Double(millis) / 1000))
}

private enum LifeSheet: Identifiable {
    case all, audit, area(String), goal(String)
    var id: String {
        switch self {
        case .all: "all"
        case .audit: "audit"
        case .area(let id): "area-" + id
        case .goal(let id): "goal-" + id
        }
    }
}

struct ContentView: View {
    @AppStorage("life_balance.audits") private var stored = ""
    @AppStorage("life_balance.goals") private var storedGoals = ""
    @State private var lifeTab = true
    @State private var showCompletedActions = false
    @State private var sheet: LifeSheet?

    var body: some View {
        let journal = LifeJournal(stored: stored)
        VStack(spacing: 0) {
            if lifeTab {
                ScrollView {
                    VStack(alignment: .leading, spacing: 15) {
                        VStack(alignment: .leading, spacing: 5) {
                            Text("ТВОЯ ТОЧКА ОПОРЫ").font(.caption2.weight(.semibold)).foregroundStyle(LifeStyle.quiet)
                            Text("Жизнь в балансе").font(.system(size: 30, weight: .semibold))
                        }
                        VStack(spacing: 8) {
                            HStack {
                                chip("\(journal.rows.count) сфер", background: LifeStyle.paper)
                                Spacer()
                                Text(journal.isExample ? "Пример оценок" : auditDate(journal.lastAuditMillis))
                                    .font(.caption).foregroundStyle(LifeStyle.quiet)
                            }
                            LifeWheel(journal: journal)
                            HStack(spacing: 14) {
                                legend(journal.isExample ? "Пример баланса" : "Текущий баланс", LifeStyle.teal)
                                if journal.rows.first?.previous != nil { legend("Прошлый аудит", LifeStyle.coral) }
                                Spacer()
                            }
                            Divider()
                            Button {
                                sheet = .audit
                            } label: {
                                HStack { Text("Пройти аудит").font(.subheadline.weight(.semibold)); Spacer(); Image(systemName: "chevron.right") }
                                    .frame(minHeight: 40).contentShape(Rectangle())
                            }
                        }
                        .padding(15).background(.white, in: .rect(cornerRadius: 22))
                        HStack {
                            Text("Фокусные сферы").font(.title3.weight(.semibold))
                            Spacer()
                            chip("\(journal.focus.count) из \(journal.rows.count)")
                        }
                        ForEach(journal.focus, id: \.area.id) { row in
                            Button { sheet = .area(row.area.id) } label: { areaRow(row) }
                        }
                        Button { sheet = .all } label: {
                            Text("Все сферы и оценки").font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity, minHeight: 48)
                                .overlay(RoundedRectangle(cornerRadius: 15).stroke(LifeStyle.teal.opacity(0.24)))
                                .contentShape(Rectangle())
                        }
                    }
                    .padding(.horizontal, 22).padding(.vertical, 16)
                }
            } else {
                ActionsView(storedGoals: $storedGoals, showCompleted: $showCompletedActions) { goalID in
                    sheet = .goal(goalID)
                }
            }
            Divider()
            HStack(spacing: 0) {
                tab("Моя жизнь", "circle.hexagongrid", active: lifeTab) { lifeTab = true }
                tab("Действия", "checklist", active: !lifeTab) { lifeTab = false }
            }.padding(.vertical, 5)
        }
        .buttonStyle(.plain).foregroundStyle(LifeStyle.ink).tint(LifeStyle.teal)
        .background(LifeStyle.paper.ignoresSafeArea()).preferredColorScheme(.light)
        .sheet(item: $sheet) { route in
            NavigationStack {
                switch route {
                case .audit: audit(journal)
                case .all:
                    ScrollView {
                        VStack(alignment: .leading, spacing: 10) {
                            Text(journal.isExample ? "Пример оценок · шкала от 1 до 10" : "Последний аудит · \(auditDate(journal.lastAuditMillis))")
                                .font(.subheadline).foregroundStyle(LifeStyle.quiet)
                            ForEach(journal.rows, id: \.area.id) { row in
                                NavigationLink { detail(row, journal) } label: { areaRow(row) }
                            }
                        }.padding()
                    }.navigationTitle("Все сферы и оценки").navigationBarTitleDisplayMode(.inline)
                        .background(LifeStyle.paper)
                case .area(let id):
                    if let row = journal.rows.first(where: { $0.area.id == id }) { detail(row, journal) }
                case .goal(let id):
                    if let goal = GoalStore(stored: storedGoals).goal(id: id),
                       let row = journal.rows.first(where: { $0.area.id == goal.areaId }) {
                        GoalDetailView(goalID: id, area: row.area, storedGoals: $storedGoals)
                            .toolbar {
                                ToolbarItem(placement: .cancellationAction) {
                                    Button("К действиям") { sheet = nil }.foregroundStyle(LifeStyle.teal)
                                }
                            }
                    }
                }
            }
            .buttonStyle(.plain).tint(LifeStyle.teal).foregroundStyle(LifeStyle.ink)
            .presentationDragIndicator(.visible)
        }
    }

    private func detail(_ row: AreaScore, _ journal: LifeJournal) -> some View {
        AreaDetailView(
            row: row,
            history: journal.history(areaId: row.area.id).sorted { $0.atMillis < $1.atMillis },
            storedGoals: $storedGoals
        ) {
            audit(journal)
        }
    }

    private func audit(_ journal: LifeJournal) -> some View {
        AuditView(journal: journal) { ratings in
            let time = Int64(Date().timeIntervalSince1970 * 1000)
            stored = journal.record(atMillis: time, ratings: ratings).encode()
            sheet = nil
        }
    }
}

private func chip(_ text: String, background: Color = LifeStyle.mint) -> some View {
    Text(text).font(.caption).foregroundStyle(LifeStyle.quiet).padding(.horizontal, 11).padding(.vertical, 5)
        .background(background, in: .capsule)
}

private func legend(_ text: String, _ color: Color) -> some View {
    HStack(spacing: 5) { Capsule().fill(color).frame(width: 11, height: 3); Text(text).font(.caption2).foregroundStyle(LifeStyle.quiet) }
}

private func tab(_ title: String, _ symbol: String, active: Bool, action: @escaping () -> Void) -> some View {
    Button(action: action) {
        VStack(spacing: 3) {
            Image(systemName: symbol).frame(width: 54, height: 27)
                .background(active ? LifeStyle.mint : .clear, in: .capsule)
            Text(title).font(.caption.weight(active ? .semibold : .regular))
        }.foregroundStyle(active ? LifeStyle.teal : LifeStyle.quiet).frame(maxWidth: .infinity).contentShape(Rectangle())
    }.accessibilityAddTraits(active ? .isSelected : [])
}

private let symbols = ["confidence": "shield", "money": "wallet.bifold", "growth": "chart.line.uptrend.xyaxis",
    "family": "house", "creativity": "pencil", "health": "heart", "freedom": "location.north",
    "love": "heart", "beauty": "sparkle", "work": "briefcase", "friends": "person.2", "activity": "waveform.path.ecg"]

func areaIcon(_ id: String) -> some View {
    Image(systemName: symbols[id] ?? "circle").font(.system(size: 19, weight: .medium))
        .foregroundStyle(id == "money" ? Color(red: 0.39, green: 0.49, blue: 0.25) : LifeStyle.teal)
        .frame(width: 43, height: 43)
        .background(id == "money" ? Color(red: 0.93, green: 0.95, blue: 0.87) : LifeStyle.mint, in: .rect(cornerRadius: 14))
        .accessibilityHidden(true)
}

private func areaRow(_ row: AreaScore) -> some View {
    HStack(spacing: 12) {
        areaIcon(row.area.id)
        VStack(alignment: .leading, spacing: 3) {
            Text(row.area.title).font(.headline)
            Text(row.area.prompt).font(.caption).foregroundStyle(LifeStyle.quiet)
        }
        Spacer(minLength: 4)
        VStack(alignment: .trailing, spacing: 2) {
            Text("\(row.score) / 10").font(.subheadline.weight(.semibold))
            if row.previous != nil { Text("Δ \(row.changeLabel)").font(.caption).foregroundStyle(LifeStyle.quiet) }
        }
        Image(systemName: "chevron.right").font(.caption).foregroundStyle(LifeStyle.quiet)
    }.padding(14).foregroundStyle(LifeStyle.ink).background(.white, in: .rect(cornerRadius: 20))
}

func primaryLabel(_ title: String) -> some View {
    Text(title).font(.headline).frame(maxWidth: .infinity, minHeight: 48)
        .foregroundStyle(.white).background(LifeStyle.teal, in: .rect(cornerRadius: 15))
}

private struct AuditView: View {
    let journal: LifeJournal
    let save: ([AreaRating]) -> Void
    @State private var index = 0
    @State private var scores: [Int32]
    init(journal: LifeJournal, save: @escaping ([AreaRating]) -> Void) {
        self.journal = journal
        self.save = save
        _scores = State(initialValue: Array(repeating: 0, count: journal.rows.count))
    }

    var body: some View {
        let rows = journal.rows
        let row = rows[index]
        let ratings = zip(rows, scores).map { AreaRating(areaId: $0.area.id, score: $1) }
        let progress = journal.auditProgress(areaId: row.area.id, ratings: ratings)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Время для себя").font(.largeTitle.weight(.semibold))
                HStack {
                    chip("Сфера \(index + 1) из \(rows.count)")
                    Spacer(minLength: 8)
                    Text("Средняя оценка: \(progress.averageLabel ?? "—")")
                        .font(.subheadline.weight(.semibold)).foregroundStyle(LifeStyle.teal)
                }
                HStack { areaIcon(row.area.id); Text(row.area.title).font(.title2.bold()) }
                Text("Насколько вы довольны этой сферой сейчас?").font(.headline)
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 7), count: 5), spacing: 8) {
                    ForEach(1...10, id: \.self) { value in
                        let active = scores[index] == Int32(value)
                        Button { scores[index] = Int32(value) } label: {
                            Text("\(value)").font(.headline).frame(maxWidth: .infinity, minHeight: 46)
                                .foregroundStyle(active ? Color.white : LifeStyle.ink)
                                .background(active ? LifeStyle.teal : .white, in: .rect(cornerRadius: 13))
                        }.accessibilityAddTraits(active ? .isSelected : [])
                    }
                }
                HStack { Text("Совсем не устраивает"); Spacer(); Text("Всё устраивает") }.font(.caption2).foregroundStyle(LifeStyle.quiet)
                if let previous = progress.previousScore {
                    HStack(spacing: 10) {
                        chip("В прошлом аудите: \(previous.int32Value) из 10", background: .white)
                        if let change = progress.changeLabel { chip("Изменение: \(change)") }
                    }
                }
                Button {
                    if index < rows.count - 1 { index += 1 }
                    else { save(ratings) }
                } label: { primaryLabel(index == rows.count - 1 ? "Завершить аудит" : "Далее") }
                .disabled(scores[index] == 0).opacity(scores[index] == 0 ? 0.45 : 1)
                if index > 0 { Button("Назад") { index -= 1 }.foregroundStyle(LifeStyle.teal) }
            }.frame(maxWidth: .infinity, alignment: .leading).padding(22)
        }
        .background(LifeStyle.paper).navigationTitle("Еженедельный аудит").navigationBarTitleDisplayMode(.inline)
    }
}
