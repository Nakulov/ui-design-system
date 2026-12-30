package io.github.nakulov.uidesign.runtime

import io.github.nakulov.uidesign.core.event.Event

/**
 * Взаимодействие пользователя с компонентом (docs/project/contracts/format.md, «Типы в коде»): событие из набора
 * компонента и результат по `results`. Генератор выпускает `sealed`-наследника на компонент с событиями; реализация
 * компонента отправляет его приложению.
 */
public interface Interaction {

    public val event: Event
}
