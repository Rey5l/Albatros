import SharedLogic
import SwiftUI

struct ItemEditor: View {
    enum Kind {
        case goal(LifeArea)
        case action(Goal)
    }

    let kind: Kind
    let editing: Bool
    let onSave: (String, String) -> Void
    @Environment(\.dismiss) private var dismiss
    @FocusState private var focus: Field?
    @State private var title: String
    @State private var description: String
    private enum Field { case title, description }

    init(kind: Kind, editing: Bool = false, title: String, description: String,
         onSave: @escaping (String, String) -> Void) {
        self.kind = kind
        self.editing = editing
        self.onSave = onSave
        _title = State(initialValue: title)
        _description = State(initialValue: description)
    }

    private var isGoal: Bool {
        if case .goal = kind { return true }
        return false
    }

    var body: some View {
        let valid = isGoal ? GoalStoreKt.isValidGoalTitle(title: title) : GoalStoreKt.isValidActionTitle(title: title)
        let titleLabel = isGoal ? "Название цели" : "Название действия"
        let screenTitle = isGoal ? (editing ? "Изменить цель" : "Новая цель") : (editing ? "Изменить действие" : "Новое действие")
        NavigationStack {
            Form {
                Section(titleLabel) {
                    TextField(titleLabel, text: $title, prompt: Text(isGoal ? "Например, пробежать 10 км" : "Например, лёгкая пробежка"))
                        .accessibilityLabel(titleLabel)
                        .focused($focus, equals: .title)
                        .submitLabel(.next)
                        .onSubmit { focus = .description }
                }
                Section("Описание (необязательно)") {
                    TextField("Описание", text: $description, axis: .vertical)
                        .lineLimit(3...6)
                        .focused($focus, equals: .description)
                        .accessibilityLabel("Описание (необязательно)")
                }
                Section {
                    switch kind {
                    case .goal(let area):
                        LabeledContent("Сфера жизни", value: area.title)
                    case .action(let goal):
                        LabeledContent("Цель", value: goal.title)
                    }
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(screenTitle).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Отмена", systemImage: "xmark") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(editing ? "Сохранить" : (isGoal ? "Создать цель" : "Добавить действие"), systemImage: "checkmark") {
                        onSave(title, description)
                    }
                    .tint(Color(red: 0, green: 0.34, blue: 0.3))
                    .disabled(!valid)
                }
            }
        }
        .presentationDragIndicator(.visible)
    }
}
