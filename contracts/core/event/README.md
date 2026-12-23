# Event

## Назначение

`Event` — событие, которое компонент передаёт приложению при взаимодействии пользователя. Вариант события задаёт
триггер (нажатие, долгое нажатие, изменение текста), а `payload` — что нужно сделать. Тип `payload` задаёт приложение: дизайн-система его
не интерпретирует и передаёт обработчику без изменений.

Компонент получает набор событий в поле `events` базовой модели `Component`; какие события он принимает, задаёт его
контракт — `variants` уточнения `events`
([Компоненты и базовая модель](../../../docs/project/contracts/format.md#компоненты-и-базовая-модель)). Каждое событие
задаётся в наборе не более одного раза. Новые триггеры добавляются вариантами `Event` по мере необходимости.

## Состав

| Файл                         | Роль                                              |
|------------------------------|---------------------------------------------------|
| `Event.json`                 | Публичный контракт: варианты событий.             |
| `definitions/EventData.json` | Данные события: `payload`.                        |
| `samples/`                   | Образцы: по одному на вариант.                    |

## Варианты

| Вариант     | Смысл                            | Compose                                                         | SwiftUI                         |
|-------------|----------------------------------|-----------------------------------------------------------------|---------------------------------|
| `click`     | нажатие                          | `Modifier.clickable` / `onClick`                                | `.onTapGesture` / `Button`      |
| `longPress` | долгое нажатие                   | `Modifier.combinedClickable(onLongClick)`                       | `.onLongPressGesture`           |
| `change`    | изменение текста поля ввода      | `TextFieldState`, `snapshotFlow { text }`                       | `.onChange(of: text)`           |
| `submit`    | Return в однострочном поле ввода | `KeyboardActions` / `onKeyboardAction`                          | `.onSubmit`                     |
| `focus`     | поле ввода получило фокус        | `Modifier.onFocusChanged`                                       | `@FocusState`, `.onChange`      |
| `unfocus`   | поле ввода потеряло фокус        | `Modifier.onFocusChanged`                                       | `@FocusState`, `.onChange`      |
| `reachEnd`  | долистали до конца списка        | `LazyListState`, `snapshotFlow` по последнему видимому элементу | `.onAppear` последнего элемента |

`change`, `submit`, `focus` и `unfocus` поддерживает только `TextField`. Вместе с `payload` обработчик получает текущее
значение поля (`TextFieldValue`): его задаёт `results` уточнения `events` в контракте `TextField`, а генератор
выпускает взаимодействие `TextFieldInteraction.Change(event, value)`
([Типы в коде](../../../docs/project/contracts/format.md#типы-в-коде)). У остальных событий результата нет: данные — в
`payload`.

`reachEnd` поддерживает только `ScrollList`: событие срабатывает, когда список долистали до текущего конца содержимого.
Пришла новая порция — конец сдвинулся, и событие сработает снова у нового конца; у перевёрнутого списка (`reversed`)
конец — верх.

Значения `Event` — элементы массива `events` компонента:

<!-- sample: samples/click.json -->
```json
{
  "click": {
    "payload": {
      "action": "openProfile",
      "userId": "42"
    }
  }
}
```

<!-- sample: samples/longPress.json -->
```json
{
  "longPress": {
    "payload": {
      "action": "copyLink"
    }
  }
}
```

<!-- sample: samples/change.json -->
```json
{
  "change": {
    "payload": {
      "action": "searchQueryChanged"
    }
  }
}
```

<!-- sample: samples/submit.json -->
```json
{
  "submit": {
    "payload": {
      "action": "login"
    }
  }
}
```

<!-- sample: samples/focus.json -->
```json
{
  "focus": {
    "payload": {
      "action": "trackFieldFocus",
      "field": "email"
    }
  }
}
```

<!-- sample: samples/unfocus.json -->
```json
{
  "unfocus": {
    "payload": {
      "action": "validateEmail"
    }
  }
}
```

<!-- sample: samples/reachEnd.json -->
```json
{
  "reachEnd": {
    "payload": {
      "action": "loadMoreOrders"
    }
  }
}
```

`Event` — открытый `oneOf` (`"open": true`,
[Композиция типов](../../../docs/project/contracts/format.md#композиция-типов), правило 8): у каждого компонента —
свой набор событий, а компонент продукта пишет свой набор так же и добавляет свои триггеры — вариант, которого в
`Event` нет (`BannerEvent.Swipe`).

Ожидаемая модель на Kotlin:

```kotlin
interface Event {
    val payload: Payload

    interface Click : Event
    interface LongPress : Event
    interface Change : Event
    interface Submit : Event
    interface Focus : Event
    interface Unfocus : Event
    interface ReachEnd : Event
}

// Набор событий компонента — рядом с компонентом, по variants уточнения events
sealed interface TextEvent : Event {
    data class Click(override val payload: Payload) : TextEvent, Event.Click
    data class LongPress(override val payload: Payload) : TextEvent, Event.LongPress
}

// Тип дизайн-системы; приложение реализует его своими моделями
interface Payload
```

Использование в коде приложения:

```kotlin
data class OpenProfile(val userId: String) : Payload
data object CopyLink : Payload

Text(
    events = setOf(
        TextEvent.Click(payload = OpenProfile(userId)),
        TextEvent.LongPress(payload = CopyLink),
    ),
)

// Любое нажатие, у какого бы компонента оно ни было
fun isClick(event: Event): Boolean = event is Event.Click
```

## Рекомендации по использованию

- Задавайте `id` компонента вместе с событиями, чтобы приложение различало источники событий в аналитике и тестах.
- Описывайте в `payload` действие приложения, а не детали интерфейса: что сделать, а не как это выглядит.
- Реализуйте `Payload` через `data class` и `data object` (в Swift — `Hashable`), чтобы модели сравнивались по
  значению.
- Модели с сервера приложение разбирает полиморфной десериализацией своих реализаций `Payload` (например,
  `polymorphic(Payload::class)` в kotlinx.serialization).
- `longPress` не используйте как единственный способ выполнить действие: его трудно обнаружить, и он хуже доступен.

## Ограничения и открытые вопросы

- Событие не из набора компонента валидатор деревьев отклоняет: `change` у `Text`, `click` у `TextField`, любое
  событие у `Badge`.
- В Figma события не реализуются (`willNotBeReleased`): `payload` — тип приложения, дизайнер его не задаёт, а на
  отрисовку события не влияют.
