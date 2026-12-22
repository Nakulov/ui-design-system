# Spacing

## Назначение

`Spacing` задаёт отступы между компонентами и внутренние отступы (padding) компонентов. Используется единая шкала для
всех видов отступов.

Величины задаются в условных единицах: `dp` на Android, `pt` на iOS, `px` в Figma.

## Состав

| Файл                             | Роль                                                      |
|----------------------------------|-----------------------------------------------------------|
| `Spacing.json`                   | Публичный контракт: значения шкалы и произвольный отступ. |
| `definitions/SpacingScale.json`  | Вспомогательное перечисление: именованные значения шкалы. |
| `definitions/SpacingCustom.json` | Вспомогательный объект: произвольный отступ вне шкалы.    |
| `figma.json`                     | Отображение в Figma: области применения переменных.       |
| `preview.json`                   | Превью величины на странице документации Figma.           |

Величины шкалы записаны в контракте: поле `value` значений `definitions/SpacingScale.json`. Тема их не меняет.

## Варианты

Величины справочные: источником истины является `definitions/SpacingScale.json`.

| Вариант  | Величина по умолчанию |
|----------|-----------------------|
| `zero`   | 0                     |
| `xs2`    | 2                     |
| `xs`     | 4                     |
| `s`      | 8                     |
| `m`      | 12                    |
| `l`      | 16                    |
| `xl`     | 24                    |
| `xl2`    | 32                    |
| `xl3`    | 48                    |
| `custom` | произвольное целое    |

Ожидаемая модель на Kotlin:

```kotlin
sealed interface Spacing {
    val value: Int

    data object Zero : Spacing { override val value = 0 }
    data object Xs2 : Spacing { override val value = 2 }
    data object Xs : Spacing { override val value = 4 }
    data object S : Spacing { override val value = 8 }
    data object M : Spacing { override val value = 12 }
    data object L : Spacing { override val value = 16 }
    data object Xl : Spacing { override val value = 24 }
    data object Xl2 : Spacing { override val value = 32 }
    data object Xl3 : Spacing { override val value = 48 }
    data class Custom(override val value: Int) : Spacing
}
```

Величина входит в тип: общее поле `value`, у `Custom` — собственная.

```kotlin
val Spacing.dp: Dp get() = value.dp

Modifier.padding(Spacing.M.dp)
```

## Рекомендации по использованию

- Предпочитайте значения шкалы: они обеспечивают единый ритм интерфейса.
- `custom` используйте только в исключительных случаях, когда ни одно значение шкалы не подходит.
- В Figma `custom` задаётся числом без привязки к переменной; как значение свойства Figma-компонента он недоступен.

## Ограничения и открытые вопросы

