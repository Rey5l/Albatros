import SwiftUI
import SharedLogic

private enum ActionEditor: Identifiable {
    case new, edit(GoalAction)

    var id: String {
        switch self {
        case .new: "new"
        case .edit(let action): action.id
        }
    }

    var action: GoalAction? {
        if case .edit(let action) = self { return action }
        return nil
    }
}

private enum GoalDeletion {
    case goal(Goal), action(GoalAction)

    var title: String {
        switch self {
        case .goal: "Удалить цель?"
        case .action: "Удалить действие?"
        }
    }

    var message: String {
        switch self {
        case .goal(let goal): "Цель «\(goal.title)» и все её действия будут удалены."
        case .action(let action): action.title
        }
    }
}

struct GoalDetailView: View {
    let goalID: String
    let area: LifeArea
    @Binding var storedGoals: String
    @State private var editor: ActionEditor?
    @State private var showingGoalEditor = false
    @State private var pendingDeletion: GoalDeletion?
    @State private var showingDelete = false

    var body: some View {
        let goal = GoalStore(stored: storedGoals).goal(id: goalID)
        List {
            if let goal {
                Section {
                    VStack(alignment: .leading, spacing: 8) {
                        Label(goal.isAchieved ? "Цель достигнута" : "В процессе",
                              systemImage: goal.isAchieved ? "checkmark.seal.fill" : "target")
                            .font(.subheadline.weight(.medium)).foregroundStyle(LifeStyle.teal)
                        Text(goal.title).font(.title2.bold()).accessibilityAddTraits(.isHeader)
                        if !goal.descriptionText.isEmpty {
                            Text(goal.descriptionText).foregroundStyle(.secondary)
                        }
                    }.padding(.vertical, 4)
                    progressCard(goal.progress)
                } header: {
                    Text(area.title)
                }
                Section("Действия к цели") {
                    if goal.actions.isEmpty {
                        Text("Действий пока нет.").foregroundStyle(.secondary)
                    }
                    ForEach(goal.actions, id: \.id) { action in
                        actionRow(action)
                    }
                    Button("Добавить действие", systemImage: "plus") { editor = .new }
                }
                Section {
                    Button(goal.isAchieved ? "Вернуть цель в работу" : "Отметить цель достигнутой",
                           systemImage: goal.isAchieved ? "arrow.uturn.backward" : "checkmark.seal") {
                        update { $0.setGoalAchieved(goalId: goalID, achieved: !goal.isAchieved) }
                    }
                }
            }
        }
        .lifeList().navigationTitle("Цель").navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editor) { route in
            if let goal {
                ItemEditor(kind: .action(goal), editing: route.action != nil,
                           title: route.action?.title ?? "", description: route.action?.descriptionText ?? "") { title, description in
                    guard editor?.id == route.id else { return }
                    update { store in
                        if let action = route.action {
                            return store.editAction(goalId: goalID, actionId: action.id, title: title, description: description)
                        }
                        return store.addAction(goalId: goalID, title: title, description: description)
                    }
                    editor = nil
                }
            }
        }
        .toolbar {
            if let goal {
                ToolbarItem(placement: .primaryAction) {
                    Menu {
                        Button("Редактировать цель") { showingGoalEditor = true }
                        Button("Удалить цель", role: .destructive) {
                            pendingDeletion = .goal(goal)
                            showingDelete = true
                        }
                    } label: {
                        Image(systemName: "ellipsis").foregroundStyle(LifeStyle.teal)
                    }
                    .accessibilityLabel("Параметры цели")
                }
            }
        }
        .sheet(isPresented: $showingGoalEditor) {
            if let goal {
                ItemEditor(kind: .goal(area), editing: true, title: goal.title, description: goal.descriptionText) { title, description in
                    guard showingGoalEditor else { return }
                    update { $0.editGoal(goalId: goalID, title: title, description: description) }
                    showingGoalEditor = false
                }
            }
        }
        .alert(pendingDeletion?.title ?? "", isPresented: $showingDelete, presenting: pendingDeletion) { deletion in
            Button("Удалить", role: .destructive) {
                pendingDeletion = nil
                switch deletion {
                case .goal:
                    update { $0.removeGoal(goalId: goalID) }
                case .action(let action):
                    update { $0.removeAction(goalId: goalID, actionId: action.id) }
                }
            }
            Button("Отмена", role: .cancel) { pendingDeletion = nil }
        } message: { deletion in
            Text(deletion.message)
        }
    }

    private func progressCard(_ progress: GoalProgress) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            LabeledContent("Прогресс цели") {
                Text("\(progress.percent)%").font(.title2.bold()).monospacedDigit().foregroundStyle(LifeStyle.teal)
            }
            ProgressView(value: progress.fraction).accessibilityHidden(true)
            Text("Выполнено \(progress.completed) из \(progress.total)")
                .font(.subheadline).foregroundStyle(.secondary)
        }.padding(.vertical, 6)
    }

    private func actionRow(_ action: GoalAction) -> some View {
        HStack(spacing: 8) {
            CompletionButton(action: action) {
                update { $0.setActionCompleted(goalId: goalID, actionId: action.id, completed: !action.isCompleted) }
            }
            VStack(alignment: .leading, spacing: 4) {
                Text(action.title).strikethrough(action.isCompleted)
                    .foregroundStyle(action.isCompleted ? .secondary : .primary)
                    .accessibilityHidden(true)
                if !action.descriptionText.isEmpty {
                    Text(action.descriptionText).font(.subheadline).foregroundStyle(.secondary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Menu {
                Button("Редактировать", systemImage: "pencil") { editor = .edit(action) }
                Button("Удалить", systemImage: "trash", role: .destructive) {
                    pendingDeletion = .action(action)
                    showingDelete = true
                }
            } label: {
                Image(systemName: "ellipsis").frame(minWidth: 44, minHeight: 44).contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityLabel("Параметры действия «\(action.title)»")
        }
    }

    private func update(_ change: (GoalStore) -> GoalStore) {
        storedGoals = change(GoalStore(stored: storedGoals)).encode()
    }
}
