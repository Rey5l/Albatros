import SharedLogic
import SwiftUI

struct ActionsView: View {
    @Binding var storedGoals: String
    @State private var showCompleted = false

    var body: some View {
        let actions = GoalStore(stored: storedGoals).actionsForActiveGoals(completed: showCompleted)
        List {
            Picker("Показать действия", selection: $showCompleted) {
                Text("Активные").tag(false)
                Text("Выполненные").tag(true)
            }
            .pickerStyle(.segmented)
            .listRowInsets(EdgeInsets())
            .listRowBackground(Color.clear)

            Section {
                if actions.isEmpty {
                    ContentUnavailableView {
                        Label {
                            Text(showCompleted ? "Нет выполненных действий" : "Нет активных действий")
                                .font(.headline).lineLimit(nil).fixedSize(horizontal: false, vertical: true)
                        } icon: {
                            Image(systemName: showCompleted ? "checkmark.circle" : "checklist")
                                .foregroundStyle(LifeStyle.teal)
                        }
                    } description: {
                        Text(showCompleted
                            ? "Здесь появятся выполненные действия по активным целям."
                            : "Добавьте действие в одну из целей на вкладке «Моя жизнь».")
                            .font(.subheadline)
                    }
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                }
                ForEach(actions, id: \.action.id) { item in
                    HStack(spacing: 8) {
                        CompletionButton(action: item.action) {
                            storedGoals = GoalStore(stored: storedGoals)
                                .setActionCompleted(goalId: item.goalId, actionId: item.action.id, completed: !item.action.isCompleted)
                                .encode()
                        }
                        NavigationLink(value: item.goalId) {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(item.action.title).strikethrough(item.action.isCompleted)
                                    .foregroundStyle(item.action.isCompleted ? .secondary : .primary)
                                Text("\(item.goalTitle) · \(item.area.title)")
                                    .font(.subheadline).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                        }
                        .accessibilityHint("Открывает цель")
                    }
                }
            }
        }
        .lifeList().navigationTitle("Действия")
    }
}

struct CompletionButton: View {
    let action: GoalAction
    let toggle: () -> Void

    var body: some View {
        Button(action: toggle) {
            Image(systemName: action.isCompleted ? "checkmark.circle.fill" : "circle")
                .font(.title2).foregroundStyle(LifeStyle.teal)
                .frame(minWidth: 44, minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(action.title)
        .accessibilityValue(action.isCompleted ? "Выполнено" : "Ожидает выполнения")
    }
}
