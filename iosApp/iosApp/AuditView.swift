import SharedLogic
import SwiftUI

struct AuditView: View {
    let journal: LifeJournal
    let save: ([AreaRating]) -> Void
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var typeSize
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
        let isLast = index == rows.count - 1
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                VStack(alignment: .leading, spacing: 10) {
                    Text("Сфера \(index + 1) из \(rows.count)").font(.subheadline).foregroundStyle(.secondary)
                    ProgressView(value: Double(index + 1), total: Double(rows.count)).accessibilityHidden(true)
                }
                HStack {
                    areaIcon(row.area.id)
                    Text(row.area.title).font(.title.bold()).accessibilityAddTraits(.isHeader)
                }
                Text("Насколько вы довольны этой сферой сейчас?").font(.headline)
                scoreGrid
                VStack(alignment: .leading, spacing: 10) {
                    if let previous = progress.previousScore {
                        Text("В прошлом аудите: \(previous.int32Value) из 10")
                        if let change = progress.changeLabel {
                            Text("Изменение: \(change)").fontWeight(.medium)
                        }
                        Divider()
                    }
                    Text("Средняя оценка: \(progress.averageLabel ?? "—")")
                        .foregroundStyle(LifeStyle.teal).fontWeight(.semibold)
                }
                .monospacedDigit().frame(maxWidth: .infinity, alignment: .leading)
                .padding().background(Color(.secondarySystemGroupedBackground), in: .rect(cornerRadius: 16))
                Button {
                    if isLast { save(ratings) } else { index += 1 }
                } label: {
                    Text(isLast ? "Завершить аудит" : "Далее").frame(maxWidth: .infinity)
                }
                .mainAction().disabled(scores[index] == 0)
                if index > 0 {
                    Button { index -= 1 } label: {
                        Text("Назад").frame(maxWidth: .infinity, minHeight: 44).contentShape(Rectangle())
                    }
                }
            }
            .frame(maxWidth: 560, alignment: .leading)
            .padding(20).frame(maxWidth: .infinity)
        }
        .id(index)
        .background(LifeStyle.paper)
        .navigationTitle("Еженедельный аудит")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button("Закрыть", systemImage: "xmark") { dismiss() }
            }
        }
    }

    private var scoreGrid: some View {
        VStack(spacing: 12) {
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: typeSize.isAccessibilitySize ? 3 : 5), spacing: 8) {
                ForEach(1...10, id: \.self) { value in
                    let selected = scores[index] == Int32(value)
                    Button { scores[index] = Int32(value) } label: {
                        Text("\(value)").font(.headline).monospacedDigit()
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .foregroundStyle(selected ? LifeStyle.onTeal : Color.primary)
                            .background(selected ? LifeStyle.teal : Color(.secondarySystemGroupedBackground),
                                        in: .rect(cornerRadius: 12))
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(selected ? .isSelected : [])
                }
            }
            HStack(alignment: .top) {
                Text("Совсем не устраивает")
                Spacer(minLength: 10)
                Text("Всё устраивает").multilineTextAlignment(.trailing)
            }.font(.footnote).foregroundStyle(.secondary)
        }
    }
}
