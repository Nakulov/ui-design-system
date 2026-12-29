# Раскладка каталога сущности — CTR-LAYOUT

Формат правил — [README.md](README.md#формат-правила). Дополняет COM-PKG банка [engineering-standards](https://github.com/Nakulov/engineering-standards) (`docs/code-style/common/packages.md`): что лежит в корне каталога сущности `contracts/<слой>/<сущность>/` и где её документация. Список служебных имён — [Структура каталогов](files.md#структура-каталогов), п. 5.

```text
contracts/components/text/
  Text.json          главный контракт
  definitions/
    TextSpan.json
  docs/
    README.md
  samples/
    TextLabelSample.json
```

### CTR-LAYOUT-1. В корне каталога сущности — главный контракт, документация и образцы — в своих каталогах
Почему: правило `COM-PKG-2` — в корне только точка входа. Корень читают первым, и по нему видно, что это за сущность, без деталей её документации.
Проверка: `validate.py` — посторонний файл сущности; ревью
- Главный контракт — `<Сущность>.json`, имя совпадает с именем каталога в `PascalCase` ([Структура каталогов](files.md#структура-каталогов), п. 2).
- Других контрактов в корне нет: вспомогательные определения — в `definitions/` (там же, п. 3).

```text
// Запрещено — README и вспомогательный контракт в корне
text/
  Text.json
  TextSpan.json
  README.md

// Разрешено
text/
  Text.json
  definitions/
    TextSpan.json
  docs/
    README.md
```

### CTR-LAYOUT-2. README сущности — `docs/README.md`, даже если в `docs/` один файл; образцы — `samples/`
Исключение из `COM-PKG-1` (пакеты «на вырост» и пакет из одного файла), названо здесь, как STRATA-SCREEN-2 банка: каталог `docs/` заводится у каждой сущности и ради одного README.
Почему: все сущности разложены одинаково, а второй файл документации не потребует переносить первый. Цена принята: GitHub и IDE не показывают README при открытии каталога сущности, ссылки README на образцы — `../samples/<имя образца>.json`.
Проверка: `validate.py` — нет `docs/README.md`, `README.md` в корне — посторонний файл; ревью
- Содержание README — [README сущности](files.md#readme-сущности).
- `samples/` — когда у сущности есть образцы ([Образцы](files.md#образцы)).

```text
// Запрещено — README в корне, ссылка на образец от корня
badge/
  Badge.json
  README.md          [Счётчик](samples/BadgeCountSample.json)

// Разрешено
badge/
  Badge.json
  docs/
    README.md        [Счётчик](../samples/BadgeCountSample.json)
  samples/
    BadgeCountSample.json
```

### CTR-LAYOUT-3. Образец — `<ГлавныйКонтракт><Случай>Sample.json`, сгенерированный — `<ГлавныйКонтракт>SampleMin.json` и `…SampleMax.json`
Почему: имя образца уникально во всём репозитории, как имя контракта: в поиске по имени, на вкладках IDE и в сообщениях валидатора файлы различимы. Префикс — имя главного контракта, а не каталога; суффикс `Sample` отличает образец от определения в UpperCamelCase. Отказ в #92 касался повтора имени сущности в пути, здесь причина другая — различимость файлов.
Проверка: `validate.py` — нет сгенерированного образца; ревью — имя именованного образца и уникальность: префикс её не гарантирует (`Text` + `FieldLabel` и `TextField` + `Label` дают одно `TextFieldLabelSample`)
- Ссылка на образец в `docs.json`, `figma.json` и в наборе плагина — путь от корня репозитория: `contracts/components/badge/samples/BadgeCountSample.json` ([Примеры компонентов](../figma/manifest.md#примеры-компонентов), [Образцы `figma.json`](../figma/figma-json.md#образцы)). В README — относительная ссылка `../samples/<имя>.json` (CTR-LAYOUT-2).
- Демонстрации `demos/` именуются в `lowerCamelCase`, как прежде.

```text
// Запрещено — имя повторяется в других сущностях, префикс — каталог
badge/samples/
  count.json
  max.json
  badgeCount.json

// Разрешено
badge/samples/
  BadgeCountSample.json
  BadgeSampleMin.json
  BadgeSampleMax.json
```
