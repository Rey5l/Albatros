import SharedLogic
import SwiftUI

struct ActionsView: View {
    @Binding var storedGoals: String
    @Binding var showCompleted: Bool
    let onOpenGoal: (String) -> Void

    var body: some View {
        let actions = GoalStore(stored: storedGoals).actionsForActiveGoals(completed: showCompleted)
        VStack(alignment: .leading, spacing: 12) {
            Text("Действия").font(.system(size: 30, weight: .semibold)).accessibilityAddTraits(.isHeader)
            HStack(spacing: 8) {
                filter("Активные", completed: false)
                filter("Выполненные", completed: true)
            }
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 10) {
                    if actions.isEmpty {
                        Text(showCompleted ? "Пока нет выполненных действий." : "Пока нет активных действий.")
                            .foregroundStyle(LifeStyle.quiet)
                    }
                    ForEach(actions, id: \.action.id) { item in
                        actionRow(item)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.bottom, 14)
            }
        }
        .padding(.horizontal, 22)
        .padding(.top, 6)
    }

    private func filter(_ title: String, completed: Bool) -> some View {
        let selected = completed == showCompleted
        return Button {
            showCompleted = completed
        } label: {
            Text(title).font(.subheadline.weight(.semibold))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 8).padding(.vertical, 6)
                .frame(maxWidth: .infinity, minHeight: 48)
                .foregroundStyle(selected ? LifeStyle.teal : LifeStyle.quiet)
                .background(selected ? LifeStyle.mint : .white, in: .rect(cornerRadius: 15))
                .contentShape(.rect(cornerRadius: 15))
        }
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func actionRow(_ item: GoalActionItem) -> some View {
        let action = item.action
        return HStack(spacing: 0) {
            Button {
                storedGoals = GoalStore(stored: storedGoals)
                    .setActionCompleted(goalId: item.goalId, actionId: action.id, completed: !action.isCompleted)
                    .encode()
            } label: {
                Image(systemName: action.isCompleted ? "checkmark.square.fill" : "square")
                    .font(.title3).foregroundStyle(LifeStyle.teal)
                    .frame(width: 48, height: 48).contentShape(Rectangle())
            }
            .accessibilityLabel(action.title)
            .accessibilityValue(action.isCompleted ? "Выполнено" : "Ожидает выполнения")

            Button {
                onOpenGoal(item.goalId)
            } label: {
                HStack(spacing: 8) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(action.title).strikethrough(action.isCompleted)
                            .foregroundStyle(action.isCompleted ? LifeStyle.quiet : LifeStyle.ink)
                        Text("\(item.goalTitle) · \(item.area.title)")
                            .font(.caption).foregroundStyle(LifeStyle.quiet)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "chevron.right").font(.caption)
                        .foregroundStyle(LifeStyle.quiet).accessibilityHidden(true)
                }
                .multilineTextAlignment(.leading)
                .padding(.trailing, 14).padding(.vertical, 10)
                .frame(minHeight: 64)
                .contentShape(Rectangle())
            }
            .accessibilityHint("Открывает цель")
        }
        .background(.white, in: .rect(cornerRadius: 20))
    }
}
