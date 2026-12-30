# Образцы — CTR-SAMPLE

Формат правил — [README.md](README.md#формат-правила). Как генерируются `<Контракт>SampleMin.json` и `<Контракт>SampleMax.json` — [files.md](files.md#образцы).

### CTR-SAMPLE-1. `<Контракт>SampleMin.json` и `<Контракт>SampleMax.json` — осмысленные модели
Почему: по ним работают документация и отрисовка в Figma. Строка `value` вместо адреса почты ничего не показывает.
Проверка: ревью — просмотр обоих файлов
Генератор подставил бессмысленное значение — добавь в контракт подсказку `sample` у типа, свойства или элемента `oneOf` и запусти `sync.py`. Файлы образцов руками не правятся: `sync.py` их перезаписывает.

```json
// Запрещено — в TextFieldSampleMax.json попадёт строка "value"
{ "name": "TextFieldValue", "type": "string" }

// Разрешено
{ "name": "TextFieldValue", "type": "string", "sample": "anna@example.com" }
```

### CTR-SAMPLE-2. Ветка, которой нет в `<Контракт>SampleMax.json`, покрыта именованным образцом
Почему: `<Контракт>SampleMax.json` берёт у `oneOf` один вариант. Остальные без образца никто не отрисует и не проверит.
Проверка: ревью
Пример: образец с символом у `Image` — `samples/ImageIconSample.json`, с загружаемой картинкой — `samples/ImageProductPhotoSample.json`.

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
