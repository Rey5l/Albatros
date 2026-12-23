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

enum LifeRoute: Hashable {
    case all, area(String), goal(String)
}

struct ContentView: View {
    @AppStorage("life_balance.audits") private var stored = ""
    @AppStorage("life_balance.goals") private var storedGoals = ""
    @State private var lifePath: [LifeRoute] = []
    @State private var actionsPath: [String] = []
    @State private var showingAudit = false

    var body: some View {
        let journal = LifeJournal(stored: stored)
        TabView {
            Tab("Моя жизнь", systemImage: "circle.hexagongrid") {
                NavigationStack(path: $lifePath) {
                    LifeOverview(journal: journal, startAudit: { showingAudit = true })
                        .navigationDestination(for: LifeRoute.self) { route in
                            switch route {
                            case .all:
                                List {
                                    Section {
                                        ForEach(journal.rows, id: \.area.id) { AreaLink(row: $0) }
                                    } header: {
                                        Text(journal.isExample ? "Пример оценок" : "Последний аудит · \(auditDate(journal.lastAuditMillis))")
                                    }
                                }
                                .lifeList()
                                .navigationTitle("Все сферы и оценки")
                                .navigationBarTitleDisplayMode(.inline)
                            case .area(let id):
                                if let row = journal.rows.first(where: { $0.area.id == id }) {
                                    AreaDetailView(row: row,
                                        history: journal.history(areaId: id).sorted { $0.atMillis < $1.atMillis },
                                        storedGoals: $storedGoals, startAudit: { showingAudit = true })
                                }
                            case .goal(let id):
                                goalDetail(id, journal)
                            }
                        }
                }
                .sheet(isPresented: $showingAudit) {
                    NavigationStack {
                        AuditView(journal: journal) { ratings in
                            let time = Int64(Date().timeIntervalSince1970 * 1000)
                            stored = journal.record(atMillis: time, ratings: ratings).encode()
                            showingAudit = false
                            lifePath.removeAll()
                        }
                    }
                    .presentationDragIndicator(.visible)
                }
            }
            Tab("Действия", systemImage: "checklist") {
                NavigationStack(path: $actionsPath) {
                    ActionsView(storedGoals: $storedGoals)
                        .navigationDestination(for: String.self) { goalDetail($0, journal) }
                }
            }
        }
        .tint(LifeStyle.teal)
        .onChange(of: storedGoals) { _, value in
            // Both tabs can be showing the goal that was just deleted.
            let goals = GoalStore(stored: value)
            if case let .goal(id) = lifePath.last, goals.goal(id: id) == nil {
                lifePath.removeLast()
            }
            if let id = actionsPath.last, goals.goal(id: id) == nil {
                actionsPath.removeLast()
            }
        }
    }

    @ViewBuilder private func goalDetail(_ id: String, _ journal: LifeJournal) -> some View {
        if let goal = GoalStore(stored: storedGoals).goal(id: id),
           let row = journal.rows.first(where: { $0.area.id == goal.areaId }) {
            GoalDetailView(goalID: id, area: row.area, storedGoals: $storedGoals)
        }
    }
}

extension View {
    func lifeList() -> some View {
        listStyle(.insetGrouped)
            .listSectionSpacing(.compact)
            .scrollContentBackground(.hidden)
            .background(LifeStyle.paper)
    }

    func mainAction() -> some View {
        buttonStyle(.borderedProminent).controlSize(.large)
            .buttonBorderShape(.capsule).foregroundStyle(LifeStyle.onTeal)
    }
}

private struct LifeOverview: View {
    let journal: LifeJournal
    let startAudit: () -> Void

    var body: some View {
        List {
            Section {
                VStack(spacing: 8) {
                    HStack {
                        Text("\(journal.rows.count) сфер")
                        Spacer()
                        Text(journal.isExample ? "Пример оценок" : auditDate(journal.lastAuditMillis))
                    }
                    .font(.subheadline).foregroundStyle(.secondary)
                    LifeWheel(journal: journal)
                    if journal.rows.first?.previous != nil {
                        ViewThatFits(in: .horizontal) {
                            HStack(spacing: 16) { legend }
                            VStack(alignment: .leading, spacing: 6) { legend }
                        }
                    }
                    Button(action: startAudit) {
                        Text("Пройти аудит").frame(maxWidth: .infinity)
                    }
                    .mainAction()
                }
                .padding(.vertical, 4)
            }
            Section {
                ForEach(journal.focus, id: \.area.id) { AreaLink(row: $0) }
                NavigationLink(value: LifeRoute.all) {
                    Text("Все сферы и оценки").foregroundStyle(LifeStyle.teal)
                        .frame(minHeight: 34)
                }
            } header: {
                Text("Фокусные сферы").font(.title3.bold()).foregroundStyle(Color.primary).textCase(nil)
            }
        }
        .lifeList()
        .toolbar(.hidden, for: .navigationBar)
    }

    @ViewBuilder private var legend: some View {
        legendEntry("Текущий баланс", color: LifeStyle.teal, dash: [])
        legendEntry("Прошлый аудит", color: LifeStyle.coral, dash: [4, 3])
    }

    private func legendEntry(_ text: String, color: Color, dash: [CGFloat]) -> some View {
        HStack(spacing: 6) {
            Path { path in
                path.move(to: CGPoint(x: 0, y: 1))
                path.addLine(to: CGPoint(x: 20, y: 1))
            }
            .stroke(color, style: StrokeStyle(lineWidth: 2, dash: dash))
            .frame(width: 20, height: 2)
            Text(text).font(.footnote)
        }
    }
}

private let symbols = ["confidence": "shield", "money": "wallet.bifold", "growth": "chart.line.uptrend.xyaxis",
    "family": "house", "creativity": "pencil", "health": "heart.text.square", "freedom": "location.north",
    "love": "heart", "beauty": "sparkle", "work": "briefcase", "friends": "person.2", "activity": "waveform.path.ecg"]

func areaIcon(_ id: String) -> some View {
    Image(systemName: symbols[id] ?? "circle").font(.body.weight(.medium))
        .foregroundStyle(LifeStyle.teal)
        .frame(width: 40, height: 40)
        .background(LifeStyle.teal.opacity(0.1), in: .rect(cornerRadius: 12))
        .accessibilityHidden(true)
}

private struct AreaLink: View {
    let row: AreaScore
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        NavigationLink(value: LifeRoute.area(row.area.id)) {
            HStack(spacing: 12) {
                if !typeSize.isAccessibilitySize { areaIcon(row.area.id) }
                VStack(alignment: .leading, spacing: 4) {
                    Text(row.area.title).font(.headline)
                    Text(row.area.prompt).font(.subheadline).foregroundStyle(.secondary)
                    if typeSize.isAccessibilitySize { score }
                }
                if !typeSize.isAccessibilitySize {
                    Spacer(minLength: 0)
                    score.fixedSize(horizontal: true, vertical: false)
                }
            }
            .padding(.vertical, 4)
        }
    }

    private var score: some View {
        VStack(alignment: typeSize.isAccessibilitySize ? .leading : .trailing, spacing: 2) {
            Text("\(row.score) / 10").font(.subheadline.weight(.semibold))
                .accessibilityLabel("\(row.score) из 10")
            if row.previous != nil {
                Text(row.changeLabel).font(.subheadline).foregroundStyle(.secondary)
                    .accessibilityLabel("Изменение: \(row.changeLabel)")
            }
        }.monospacedDigit()
    }
}
