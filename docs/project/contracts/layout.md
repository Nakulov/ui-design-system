# Раскладка каталога сущности — CTR-LAYOUT

Формат правил — [README.md](README.md#формат-правила). Дополняет COM-PKG банка [engineering-standards](https://github.com/Nakulov/engineering-standards) (`docs/code-style/common/packages.md`): что лежит в корне каталога сущности `contracts/<слой>/<сущность>/`, где её документация и как разложены внутренние типы в `definitions/` ([Структура каталогов](files.md#структура-каталогов), п. 3). Список служебных имён — [Структура каталогов](files.md#структура-каталогов), п. 5.

```text
contracts/components/text/
  Text.json          главный контракт
  definitions/
    TextColor.json
  docs/
    README.md
  samples/
    TextLabelSample.json
```

### CTR-LAYOUT-1. В корне каталога сущности — главный контракт, документация и образцы — в своих каталогах
Почему: правило `COM-PKG-2` — в корне только точка входа. Корень читают первым, и по нему видно, что это за сущность, без деталей её документации. Каталог называет сущность так, как её ищут в пути, а имя контракта — имя класса без конфликта с платформой (`Color` есть в Compose и SwiftUI).
Проверка: `validate.py` — посторонний файл сущности, нет главного контракта, больше одного контракта в корне; ревью
- Главный контракт — единственный контракт в корне, `<Имя>.json` в `PascalCase`; имя может отличаться от имени каталога: `color/ColorRole.json` ([Структура каталогов](files.md#структура-каталогов), п. 2).
- Других контрактов в корне нет: внутренние типы — в `definitions/` (там же, п. 3).

```text
// Запрещено — README и внутренний тип в корне
text/
  Text.json
  TextSpan.json
  README.md

// Разрешено
text/
  Text.json
  definitions/
    TextColor.json
  docs/
    README.md
```

### CTR-LAYOUT-2. README сущности — `docs/README.md`, даже если в `docs/` один файл; образцы — `samples/`
Исключение из `COM-PKG-1` (пакеты «на вырост» и пакет из одного файла), названо здесь, как STRATA-SCREEN-2 банка: каталог `docs/` заводится у каждой сущности и ради одного README.
Почему: все сущности разложены одинаково, а второй файл документации не потребует переносить первый.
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

### CTR-LAYOUT-3. Образец — `<ГлавныйКонтракт><Случай>Sample.json`, сгенерированный — `<ГлавныйКонтракт>SampleMin.json` и `<ГлавныйКонтракт>SampleMax.json`
Почему: имя образца уникально во всём репозитории, как имя контракта: в поиске по имени, на вкладках IDE и в сообщениях валидатора файлы различимы. Префикс — имя главного контракта, а не каталога; суффикс `Sample` отличает образец от внутреннего типа в UpperCamelCase.
Проверка: `validate.py` — нет сгенерированного образца; ревью — имя именованного образца и его уникальность
- Ссылка на образец в `docs.json`, `figma.json` и в наборе плагина — путь от корня репозитория: `contracts/components/badge/samples/BadgeCountSample.json` ([Примеры компонентов](../figma/manifest.md#примеры-компонентов), [Сэмплы `figma.json`](../figma/figma-json.md#сэмплы)). В README — относительная ссылка `../samples/<имя>.json` (CTR-LAYOUT-2).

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

### CTR-LAYOUT-4. Каталог в `definitions/` — одна зона ответственности
Сужает `COM-PKG-1` для внутренних типов сущности. Пакет Kotlin — путь каталога в нижнем регистре ([Типы в коде](format.md#типы-в-коде)): `distribution/horizontal/` — `…container.definitions.distribution.horizontal`.
Почему: по каталогу видно, где искать внутренний тип и что заденет правка; в плоском `definitions/` Container шестнадцать файлов трёх зон, и зону приходится выяснять по имени каждого.
Проверка: `validate.py` — в `definitions/` только `<Имя>.json` и каталоги в `lowerCamelCase`; ревью — зоны, имена по зоне, число файлов
- Каталог заводится, только если делит внутренние типы своего уровня хотя бы на две зоны и в нём два файла или больше. Зона одна — уровень плоский при любом числе файлов: `badge/definitions/`, `spacing/definitions/`.
- `oneOf` лежит вместе со своими видами: `arrangement/` — `ContainerArrangement` и пять видов раскладки.
- Внутренний тип, которым пользуется один контракт, лежит с ним; общее — уровнем выше, где сходятся его пользователи: `ScrollListGridTracks` — в корне `definitions/`, им пользуются обе сетки.
- Общие внутренние типы одного назначения — каталог по назначению: `alignment/` — три выравнивания Container.
- Имя каталога — по зоне, в `lowerCamelCase`, не по виду файла (`COM-PKG-4`): не `variants/`, не `enums/`.

```text
// Запрещено — три зоны вперемешку
container/definitions/
  ContainerArrangement.json
  ContainerHorizontal.json
  ContainerHorizontalAlignment.json
  ContainerHorizontalDistribution.json
  ContainerHorizontalPacked.json
  ContainerDistributionMode.json
  …

// Разрешено
container/definitions/
  arrangement/
    ContainerArrangement.json
    ContainerHorizontal.json
    …
  alignment/
    ContainerHorizontalAlignment.json
    …
  distribution/
    ContainerDistributionMode.json
    horizontal/
      ContainerHorizontalDistribution.json
      ContainerHorizontalPacked.json
    …
```
