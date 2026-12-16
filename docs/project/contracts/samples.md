# Образцы — CTR-SAMPLE

Формат правил — [README.md](README.md#формат-правила). Как генерируются `min.json` и `max.json` — `specifications/schema-format.md`, раздел 11.1, правило 8.

### CTR-SAMPLE-1. `min.json` и `max.json` — осмысленные модели
Почему: по ним работают документация и отрисовка в Figma. Строка `value` вместо адреса почты ничего не показывает.
Проверка: ревью — просмотр обоих файлов
Значение бессмысленно — добавь подсказку `sample` у типа, свойства или элемента `oneOf`. Сами файлы руками не правятся.

```json
// Запрещено — в max.json попадёт строка "value"
{ "name": "TextFieldValue", "type": "string" }

// Разрешено
{ "name": "TextFieldValue", "type": "string", "sample": "anna@example.com" }
```

### CTR-SAMPLE-2. Ветка, которой нет в `max.json`, покрыта именованным образцом
Почему: `max.json` берёт у `oneOf` один вариант. Остальные без образца никто не отрисует и не проверит.
Проверка: ревью
Пример: образец с символом у `Image` — `samples/icon.json`, с загружаемой картинкой — `samples/productPhoto.json`.

### CTR-SAMPLE-3. Картинка по адресу — из `assets/images/` или с хостом `.invalid`
Почему: чужой адрес может исчезнуть, и образец сломается без правок в репозитории.
Проверка: ревью
- Новая картинка — до 100 КБ, со свободной лицензией или сгенерированная. Источник записан в `assets/images/README.md`.
- Хост в домене `.invalid` — только там, где образец показывает `error` или `placeholder`: плагин такую картинку не загружает.

```json
// Запрещено — чужой хост
"url": "https://example.com/photos/mug.jpg"

// Разрешено
"url": "https://raw.githubusercontent.com/Nakulov/ui-design-system/dev/assets/images/product.jpg"
```
