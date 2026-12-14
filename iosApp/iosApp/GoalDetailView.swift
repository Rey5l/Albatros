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
    @Environment(\.dismiss) private var dismiss
    @State private var editor: ActionEditor?
    @State private var showingGoalEditor = false
    @State private var pendingDeletion: GoalDeletion?
    @State private var showingDelete = false

    var body: some View {
        let goal = GoalStore(stored: storedGoals).goal(id: goalID)
        ScrollView {
            if let goal {
                VStack(alignment: .leading, spacing: 14) {
                    HStack {
                        Text(area.title).font(.caption.weight(.semibold)).foregroundStyle(LifeStyle.teal)
                            .padding(.horizontal, 12).padding(.vertical, 5).background(LifeStyle.mint, in: .capsule)
                        Spacer()
                        Text(goal.isAchieved ? "Цель достигнута" : "В процессе")
                            .font(.caption).foregroundStyle(LifeStyle.quiet)
                    }
                    Text(goal.title).font(.largeTitle.weight(.semibold))
                    if !goal.descriptionText.isEmpty {
                        Text(goal.descriptionText).foregroundStyle(LifeStyle.quiet)
                    }
                    progressCard(goal.progress)

                    Text("Действия к цели").font(.title3.weight(.semibold)).accessibilityAddTraits(.isHeader)
                    if goal.actions.isEmpty {
                        Text("Действий пока нет.").font(.subheadline).foregroundStyle(LifeStyle.quiet)
                    }
                    ForEach(goal.actions, id: \.id) { action in
                        actionRow(action)
                    }
                    Button { editor = .new } label: { primaryLabel("Добавить действие") }
                    Button(goal.isAchieved ? "Вернуть цель в работу" : "Отметить цель достигнутой") {
                        update { $0.setGoalAchieved(goalId: goalID, achieved: !goal.isAchieved) }
                    }
                    .font(.subheadline.weight(.semibold)).foregroundStyle(LifeStyle.teal)
                    .frame(minHeight: 44)
                }
                .frame(maxWidth: .infinity, alignment: .leading).padding(22)
                .sheet(item: $editor) { route in
                    ActionFormView(goal: goal, action: route.action) { title, description in
                        guard editor?.id == route.id else { return }
                        update { store in
                            if let action = route.action {
                                return store.editAction(goalId: goalID, actionId: action.id, title: title, description: description)
                            }
                            return store.addAction(goalId: goalID, title: title, description: description)
                        }
                        editor = nil
                    }
                    .presentationDragIndicator(.visible)
                }
            }
        }
        .background(LifeStyle.paper).navigationTitle("Цель").navigationBarTitleDisplayMode(.inline)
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
                GoalFormView(area: area, goal: goal) { title, description in
                    guard showingGoalEditor else { return }
                    update { $0.editGoal(goalId: goalID, title: title, description: description) }
                    showingGoalEditor = false
                }
                .presentationDragIndicator(.visible)
            }
        }
        .alert(pendingDeletion?.title ?? "", isPresented: $showingDelete, presenting: pendingDeletion) { deletion in
            Button("Удалить", role: .destructive) {
                pendingDeletion = nil
                switch deletion {
                case .goal:
                    dismiss()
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
        VStack(alignment: .leading, spacing: 8) {
            Text("Прогресс цели").font(.subheadline).foregroundStyle(LifeStyle.quiet)
            Text("\(progress.percent)%").font(.largeTitle.weight(.semibold))
            ProgressView(value: progress.fraction).tint(LifeStyle.teal).accessibilityHidden(true)
            Text("Выполнено \(progress.completed) из \(progress.total)")
                .font(.caption).foregroundStyle(LifeStyle.quiet)
        }
        .padding(16).frame(maxWidth: .infinity, alignment: .leading)
        .background(.white, in: .rect(cornerRadius: 20))
    }

    private func actionRow(_ action: GoalAction) -> some View {
        HStack(spacing: 0) {
            Button {
                update { $0.setActionCompleted(goalId: goalID, actionId: action.id, completed: !action.isCompleted) }
            } label: {
                Image(systemName: action.isCompleted ? "checkmark.square.fill" : "square")
                    .font(.title3).foregroundStyle(LifeStyle.teal)
                    .frame(width: 48, height: 44).contentShape(Rectangle())
            }
            .accessibilityLabel(action.title)
            .accessibilityValue(action.isCompleted ? "Выполнено" : "Ожидает выполнения")

            VStack(alignment: .leading, spacing: 4) {
                Text(action.title).strikethrough(action.isCompleted)
                    .foregroundStyle(action.isCompleted ? LifeStyle.quiet : LifeStyle.ink)
                    .accessibilityHidden(true)
                if !action.descriptionText.isEmpty {
                    Text(action.descriptionText).font(.caption).foregroundStyle(LifeStyle.quiet)
                }
            }
            .padding(.vertical, 8).frame(maxWidth: .infinity, alignment: .leading)

            Menu {
                Button("Редактировать") { editor = .edit(action) }
                Button("Удалить", role: .destructive) {
                    pendingDeletion = .action(action)
                    showingDelete = true
                }
            } label: {
                Image(systemName: "ellipsis").foregroundStyle(LifeStyle.quiet)
                    .frame(width: 48, height: 44).contentShape(Rectangle())
            }
            .accessibilityLabel("Параметры действия «\(action.title)»")
        }
        .padding(.vertical, 4)
        .background(.white, in: .rect(cornerRadius: 20))
    }

    private func update(_ change: (GoalStore) -> GoalStore) {
        storedGoals = change(GoalStore(stored: storedGoals)).encode()
    }
}

private struct ActionFormView: View {
    let goal: Goal
    let action: GoalAction?
    let onSave: (String, String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var title: String
    @State private var description: String

    init(goal: Goal, action: GoalAction?, onSave: @escaping (String, String) -> Void) {
        self.goal = goal
        self.action = action
        self.onSave = onSave
        _title = State(initialValue: action?.title ?? "")
        _description = State(initialValue: action?.descriptionText ?? "")
    }

    var body: some View {
        let canSave = GoalStoreKt.isValidActionTitle(title: title)
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(action == nil ? "Новое действие" : "Редактировать действие")
                        .font(.largeTitle.weight(.semibold))
                    Text("Название действия").font(.subheadline)
                    TextField("Название действия", text: $title, prompt: Text("Например, лёгкая пробежка"))
                        .padding(14).background(.white, in: .rect(cornerRadius: 15))
                        .accessibilityLabel("Название действия")
                    Text("Цель").font(.subheadline)
                    Text(goal.title).font(.headline)
                        .padding(14).frame(maxWidth: .infinity, alignment: .leading)
                        .background(.white, in: .rect(cornerRadius: 15))
                    Text("Описание (необязательно)").font(.subheadline)
                    TextField("Описание (необязательно)", text: $description, axis: .vertical)
                        .lineLimit(3...6).padding(14).background(.white, in: .rect(cornerRadius: 15))
                        .accessibilityLabel("Описание (необязательно)")
                    Button {
                        onSave(title, description)
                    } label: {
                        primaryLabel(action == nil ? "Добавить действие" : "Сохранить")
                    }
                    .disabled(!canSave).opacity(canSave ? 1 : 0.45)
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
