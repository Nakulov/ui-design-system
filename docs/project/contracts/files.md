# Файлы сущности — CTR-FILE

Формат правил — [README.md](README.md#формат-правила). Состав каталога — `specifications/schema-format.md`, раздел 11.1.

### CTR-FILE-1. Подходящий тип уже есть — ссылка `$ref`, а не копия
Почему: копия расходится с оригиналом при первой же правке.
Проверка: ревью
Пример: цвет символа в `ImageResourceIcon` — `"$ref": "foundation/colorRole/ColorRole"`.

### CTR-FILE-2. Новая сущность, свойство или вариант — `notReleased`; выпуск решает пользователь
Почему: `released` означает пройденный чеклист (`specifications/figma-mapping.md`, раздел 8), а его ручные пункты проходит пользователь. Поэтому выпуск не входит и в критерии готовности задачи.
Проверка: ревью — статус `released` появился в диффе без решения пользователя

### CTR-FILE-3. Пример на Kotlin в README показывает тип, а не величины
Почему: величины хранятся в теме. Записанные в тип, они устаревают при её правке.
Проверка: ревью

```kotlin
// Запрещено
enum class Size(val dp: Int) { S(24), M(32) }

// Разрешено
sealed interface Size {
    data object S : Size
    data object M : Size
    data class Custom(val value: Int) : Size
}
```
