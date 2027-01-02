# Форма Appearance: отдельные углы, обрезка и значения по умолчанию

**Цель:** `Appearance` описывает скругление отдельных углов, всегда имеет тень и скругление и по умолчанию обрезает содержимое.
**Архитектура:** Запись `cornerRadius` становится внутренним типом `AppearanceCornerRadius`: `full`, `all` или `corners`. Плагин получает радиусы четырёх углов из чистой функции `cornerRadii`. Контракт, плагин и все модели переходят на новую запись в одном PR: старая запись отклоняется сразу.
**Стек:** JSON-контракты, Python (`tools/`), TypeScript (`figma-plugin/`, `node --test`), Kotlin Multiplatform (генерируемые модели, KotestKit).

---

## Ограничения
- Не трогать: `bundleFormat` в `spec-versions.json` — решение груминга, пункт 3, секция 3.
- Не трогать: `background`, `stroke`, `overlay` в `AppearancePlain` — остаются необязательными (груминг, пункт 9).
- Не трогать: 488 записей `"full"` и явные `"clip": true` в моделях — они верны и в новой записи (груминг, пункты 3 и 10).
- Не трогать: репозиторий `ui-design-system-compose` — там своя задача #65.
- `…SampleMin.json` и `…SampleMax.json` меняет только `python3 tools/sync.py`, руками они не правятся (`docs/project/contracts/samples.md`).
- Статус `released` не ставится: он возвращается после проверки в Figma (`docs/project/figma/checklist.md`).
- Отступление: лимит блока PR (20 файлов) — в PR 1 их 70: переход на новую запись не делится без временного кода, 47 файлов меняет скрипт или `sync.py` — согласовано: в плане, 2027-01-02.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: пункты 3, 9 и 10 из #533 — скругление отдельных углов, значения по умолчанию у `shadow` и `cornerRadius`, `clip: true` по умолчанию.
- Какую проблему решает, что даёт: нижний лист можно описать моделью; код отрисовки на Kotlin не проверяет тень и скругление на `null`; картинка не закрывает скруглённые углы карточки.
- Как встраивается: меняются `AppearancePlain` и шкала `CornerRadius`, за ними — модели, плагин Figma и порождённые модели Kotlin.
- Критерии цели:
  - нижний лист со скруглённым верхом описан образцом `ContainerBottomSheetSample.json` и рисуется в Figma;
  - `shadow` и `cornerRadius` в Kotlin не nullable;
  - `clip` по умолчанию `true`;
  - старая запись `"cornerRadius": "m"` и `full` внутри `corners` отклоняются `validate_model.py`;
  - в `AppearanceCornerRadiusMode` одно значение `full`, поддержки старой записи нет ни в контракте, ни в плагине;
  - все команды проекта зелёные.

## Контекст
- Задействованные файлы:
  - `contracts/core/appearance/definitions/plain/AppearancePlain.json` — единственное поле с типом `AppearanceCornerRadius`;
  - `contracts/foundation/corners/` — шкала радиусов угла;
  - `figma-plugin/src/render/core/appearance.ts` — оформление корня и слой `overlay`;
  - `figma-plugin/src/render/foundation/scale.ts` — `assignScale`: число и привязка к переменной;
  - `figma-plugin/src/checklist.ts` — пункт 4 Release Checklist: привязки к переменным;
  - `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt` — ожидаемый JSON со значениями по умолчанию.
- Паттерны: расчёт отдельно от Figma API — `figma-plugin/src/render/core/sides.ts` и `sides.test.ts`; запись «все / каждая сторона» — контракт `Padding`; вариант без данных в `oneOf` — `enum` с `inline` (`docs/project/contracts/format.md`, «Композиция типов», п. 1), как `LayoutPositionMode` с одним `flow`.
- Зависимости: `tools/sync.py` порождает `.idea/jsonSchemas.xml` и `…SampleMax.json`; `updateKotlinAbi` порождает `kotlin/models/api/{android,desktop}/models.api`.
- Сделано до переписывания плана: задачи 1 и 2 — в ветке `task/538-appearance-shape-pr1`, PR #539. В них остался временный приём старой записи; его убирает задача 4.
- Проверено прогоном на копии ветки PR #539: шаги задач 3 и 4 про модели и контракт — `validate.py`, `sync.py`, `validate_model.py`. Код плагина и блоки 2–3 взяты из прежнего плана, он прогонялся на копии от `3295c88`; в новом порядке они не прогонялись. В Figma ничего не проверялось.

## Структура файлов
Карта пакетов `contracts/core/appearance/definitions/plain/`:
- `cornerRadius/` — запись скругления углов компонента
- Источник структуры: `docs/project/contracts/layout.md`, CTR-LAYOUT-4

Запись скругления (PR 1):
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json` — варианты записи: `full`, `all`, `corners`
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadiusMode.json` — вариант без данных `full`
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCorners.json` — радиус каждого угла
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json:22` — ссылка поля `cornerRadius`
- Изменить: `contracts/core/appearance/Appearance.json`, `contracts/foundation/corners/CornerRadius.json` — статус Figma, описание
- Изменить: `contracts/foundation/corners/definitions/CornerRadiusScale.json` — шкала без `full`
- Изменить: `contracts/core/appearance/docs/README.md`, `contracts/foundation/corners/docs/README.md` — где описан `full`

Модели в новой записи (PR 1):
- Изменить: 17 именованных `*Sample.json`, 13 демонстраций `contracts/core/*/demos/`, 4 `contracts/foundation/*/preview.json`, 7 элементов `figma/documentation/elements/` — запись `all`
- Изменить: `docs/project/figma/documentation.md:265` — превью `CornerRadius`
- Создать: `contracts/components/container/samples/ContainerBottomSheetSample.json` — нижний лист
- Изменить: `contracts/components/container/docs/README.md` — ссылка на образец

Отрисовка скругления (PR 1, PR 2):
- Создать: `figma-plugin/src/render/core/corners.ts` — радиусы углов из записи; вход: `cornerRadii(cornerRadius: CornerRadius): Corners`, `isFullRadius(radius: number): boolean`
- Создать: `figma-plugin/src/render/core/corners.test.ts` — случаи `full`, `all`, `corners`, `custom`, `zero`
- Изменить: `figma-plugin/src/render/foundation/scale.ts:53` — вместо `assignRadius` снятие привязок; вход: `unbindScale(node: Scaled, fields: readonly ScaleField[]): void`
- Изменить: `figma-plugin/src/render/core/base.ts:11` — вызов `unbindScale`
- Изменить: `figma-plugin/src/render/core/appearance.ts:15,33` — одна функция скругления у корня и наложения
- Изменить: `figma-plugin/src/render/core/model.ts:43` — тип `CornerRadius`
- Изменить: `figma-plugin/src/render/core/shown.test.ts:6` — полные значения `Plain` (PR 2)
- Изменить: `docs/project/figma/render.md` — «Базовая модель», таблица и п. 3, 6, 7

Release Checklist (PR 1):
- Изменить: `figma-plugin/src/checklist.ts:7,259` — полное скругление без переменной не ошибка
- Изменить: `docs/project/figma/documentation.md:165` — то же исключение в пункте 4

Значения по умолчанию (PR 2, PR 3):
- Изменить: `AppearancePlain.json` — `default` у `shadow`, `cornerRadius`, `clip`
- Изменить: `UiDesignJsonSpecData.kt:41` — ожидаемый JSON
- Изменить: `contracts/core/appearance/demos/plainFields.json`, `contracts/core/layout/demos/pinnedEdge.json` и 7 элементов документации — `"clip": false`

Порождённые: `.idea/jsonSchemas.xml` и 6 `…SampleMax.json` (PR 1), `kotlin/models/api/{android,desktop}/models.api` (PR 1, PR 2).

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — `full` отдельным вариантом, `default` только у `shadow` и `cornerRadius`, `clip` остаётся `boolean`.
- Решения:
  - `full` — не значение шкалы: это форма всего компонента; на части углов Compose рисует не половину меньшей стороны, а всю.
  - Переход на новую запись — целиком в PR 1. Модели переводит скрипт, читать в них нечего; на ревью — контракты, плагин и документация.
  - Long-ветка: три ломающих изменения API попадают в `dev` вместе.
  - Перед записью углов привязки снимаются: слой `overlay` переиспользуется и иначе сохранил бы прежнюю переменную.
  - Пункт 4 Release Checklist требует переменную у каждого ненулевого скругления, а у `full` её больше нет: чеклист пропускает такой угол, иначе `TextField` с круглой кнопкой очистки не прошёл бы его никогда. Исправление — в том же PR, где переменная исчезает.
  - `zero` в Figma — число 0 без переменной, тень `zero` — без стиля эффекта: у компонента без оформления нет привязок.
- Как вписывается в систему: компоненты не меняются, все берут скругление из `AppearancePlain`.
- Обратная совместимость: не нужна — ломающее изменение согласовано в #538, `Appearance` и `CornerRadius` возвращаются в `figma: notReleased`.
- Известная цена `clip: true`: у колонки без скругления тени карточек срезаются по её краю, пока не указан `"clip": false`.
- Отклонено: переход через временные величины в `AppearanceCornerRadiusMode` ради 20 файлов в PR — копия шкалы `CornerRadiusScale` (CTR-FILE-1) и переходный код, который ревьюится и тут же удаляется.
- Отклонено: `full` остаётся в шкале — на части углов Compose рисует не то, что обещает контракт, и переписывать пришлось бы все 594 значения.
- Отклонено: значения по умолчанию у всех пяти полей — пришлось бы заводить `none` у заливки и обводку с цветом, который ничего не значит.
- Отклонено: `none` у обводки — меняет запись 169 обводок.
- Отклонено: перечисление `auto`/`enabled`/`disabled` у `clip` — меняет тип поля, 50 явных `true` пришлось бы переписать.
- Отклонено: оставить `clip: false` — картинка закрывает скруглённые углы, если `clip` забыли.

## Технические детали
- Запись `cornerRadius`: `"full"` | `{ "all": "m" }` | `{ "corners": { "topStart": "xl", "topEnd": "xl", "bottomStart": "zero", "bottomEnd": "zero" } }`. `custom` допустим внутри `all` и у любого угла.
- Соответствие Figma: `topStart` → `topLeftRadius`, `topEnd` → `topRightRadius`, `bottomStart` → `bottomLeftRadius`, `bottomEnd` → `bottomRightRadius`.
- Поток: модель → `cornerRadii` → `unbindScale` снимает привязки → `assignScale` ставит число и переменную шкалы; у `custom` переменной нет.
- Kotlin: порядок полей конструктора `Appearance.Plain` становится `shadow, cornerRadius, clip, background, stroke, overlay`.
- Временные скрипты и модели (`wrap_radius.py`, `unclip.py`, `oldRadius.json`, `fullCorner.json`) создаются инструментом Write во временной папке сессии — в шагах `<временная папка>`. В коммит они не входят.
- Команды запускаются из корня рабочей папки.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: `Appearance` принимает скругление отдельных углов
  - [x] Задача 1: контракт принимает `full`, `all` и `corners`
  - [x] Задача 2: плагин рисует радиус каждого угла
  - [x] Задача 3: модели переведены на `all`
  - [x] Задача 4: старая запись отклоняется
  - [x] Задача 5: чеклист принимает полное скругление без переменной
  - [x] Задача 6: образец нижнего листа
  - [x] Приёмка
- PR 2: тень и скругление всегда имеют значение
  - [x] Задача 7: значения по умолчанию в контракте и моделях Kotlin
  - [x] Задача 8: плагин рисует `zero` без стиля и привязок
  - [x] Приёмка
- PR 3: содержимое обрезается по умолчанию
  - [x] Задача 9: `clip` по умолчанию `true`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по разделу «После завершения» — в открытом итоговом PR в `dev`, до слияния.

## PR 1: `Appearance` принимает скругление отдельных углов
**Объём:** контракты `Appearance` и `CornerRadius`, отрисовка углов и чеклист в плагине, `render.md`, `documentation.md`, образец нижнего листа с README `Container`, 41 модель в новой записи (скрипт), порождённые 6 `…SampleMax.json`, схемы IDE и 2 эталона API; 70 файлов, согласовано в «Ограничениях»

### Задача 1: контракт принимает `full`, `all` и `corners`
- Создано: три файла в `contracts/core/appearance/definitions/plain/cornerRadius/`
- Изменено: `AppearancePlain.json`, `Appearance.json`, `CornerRadius.json`, `CornerRadiusScale.json`, README `Appearance` и `CornerRadius`
- Порождено: `.idea/jsonSchemas.xml`, `kotlin/models/api/{android,desktop}/models.api`

- [x] 1. Контракты, README и порождённые файлы — коммит `9fce0ac9`

### Задача 2: плагин рисует радиус каждого угла
- Создано: `figma-plugin/src/render/core/corners.ts`, `corners.test.ts`
- Изменено: `scale.ts`, `base.ts`, `appearance.ts`, `model.ts`, `docs/project/figma/render.md`

- [x] 1. Тест, код и `render.md` — коммиты `3e35d8f2`, `16016dda`

### Задача 3: модели переведены на `all`
- Изменить: 41 модель из команды шага 2 — запись `all`; `…SampleMax.json` не трогаются, их меняет `sync.py` в задаче 4
- Изменить: `docs/project/figma/documentation.md:265`
- Тест: не применим — данные без логики, формат проверяет `validate.py`.

- [x] 1. Создать `<временная папка>/wrap_radius.py`
  ```python
  """Переводит значения cornerRadius из "m" в {"all": "m"}; "full" и объекты не трогает."""

  import json
  import sys
  from pathlib import Path


  def wrap(node: object) -> object:
      """Возвращает копию узла JSON с новой записью cornerRadius."""
      if isinstance(node, list):
          return [wrap(item) for item in node]
      if not isinstance(node, dict):
          return node
      return {
          key: {"all": value} if key == "cornerRadius" and isinstance(value, str) and value != "full" else wrap(value)
          for key, value in node.items()
      }


  for name in sys.argv[1:]:
      path = Path(name)
      path.write_text(json.dumps(wrap(json.loads(path.read_text())), ensure_ascii=False, indent=2) + "\n")
  ```
- [x] 2. Запустить — код выхода 0, `git diff --stat` показывает ровно 41 файл
  ```sh
  git grep -lE '"cornerRadius": "(zero|xs|s|m|l|xl|\$value)"' -- contracts figma ':!*SampleMax.json' | xargs python3 <временная папка>/wrap_radius.py
  ```
  В диффе каждая правка одного вида:
  ```diff
  -          "cornerRadius": "m"
  +          "cornerRadius": {
  +            "all": "m"
  +          }
  ```
  В `contracts/foundation/corners/preview.json` получается `"cornerRadius": { "all": "$value" }`.
- [x] 3. Изменить `docs/project/figma/documentation.md:265`
  ```diff
  -| `CornerRadius`   | `Container` `xl × xl`, фон `surface2`, скругление `$value`                                                 |
  +| `CornerRadius`   | `Container` `xl × xl`, фон `surface2`, скругление всех углов `$value`                                      |
  ```
- [x] 4. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [x] 5. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 6. Коммит

### Задача 4: старая запись отклоняется
- Изменить: `AppearanceCornerRadius.json` (`sample`), `AppearanceCornerRadiusMode.json` (только `full`)
- Изменить: `figma-plugin/src/render/core/corners.ts`, `corners.test.ts`, `model.ts` — без старой записи
- Порождённые: 6 `…SampleMax.json`, `kotlin/models/api/{android,desktop}/models.api`

- [x] 1. Создать модели, которые должны отклоняться
  `<временная папка>/oldRadius.json`:
  ```json
  {
    "Container": {
      "layout": {"width": {"sizing": "hug"}, "height": {"sizing": "hug"}, "position": "flow"},
      "padding": {"all": "zero"},
      "appearance": {"plain": {"cornerRadius": "m"}},
      "arrangement": {"overlay": {"horizontal": "start", "vertical": "top"}}
    }
  }
  ```
  `<временная папка>/fullCorner.json`:
  ```json
  {
    "Container": {
      "layout": {"width": {"sizing": "hug"}, "height": {"sizing": "hug"}, "position": "flow"},
      "padding": {"all": "zero"},
      "appearance": {
        "plain": {
          "cornerRadius": {"corners": {"topStart": "full", "topEnd": "xl", "bottomStart": "zero", "bottomEnd": "zero"}}
        }
      },
      "arrangement": {"overlay": {"horizontal": "start", "vertical": "top"}}
    }
  }
  ```
- [x] 2. Запустить `python3 tools/validate_model.py <временная папка>/oldRadius.json` — код выхода 0: старая запись ещё принимается
- [x] 3. Изменить контракт
  `AppearanceCornerRadius.json`:
  ```diff
  -  "sample": "m",
  +  "sample": {
  +    "all": "m"
  +  },
  ```
  `AppearanceCornerRadiusMode.json` целиком:
  ```json
  {
    "name": "AppearanceCornerRadiusMode",
    "type": "enum",
    "description": "Скругление без своего радиуса",
    "values": [
      {
        "name": "full",
        "description": "Полное скругление: радиус равен половине меньшей стороны компонента"
      }
    ]
  }
  ```
- [x] 4. Убрать старую запись из плагина
  `corners.ts`:
  ```diff
       if (cornerRadius === "full") return sameCorners(FULL_RADIUS);
  -    // Прежняя запись: величина шкалы без `all`.
  -    if (typeof cornerRadius === "string") return sameCorners(cornerRadius);
       return "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
  ```
  `corners.test.ts` — удалить последний тест:
  ```diff
  -
  -test("прежняя запись — величина шкалы у всех углов", () => {
  -    assert.deepEqual(cornerRadii("m"), { topStart: "m", topEnd: "m", bottomStart: "m", bottomEnd: "m" });
  -});
  ```
  `model.ts`:
  ```diff
  -/**
  - * Скругление углов (contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json); строка,
  - * кроме `full`, — прежняя запись величиной шкалы.
  - */
  +/** Скругление углов (contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json). */
   export type CornerRadius =
  -    | string
  +    | "full"
  ```
- [x] 5. Запустить `python3 tools/sync.py` — код выхода 0, изменены ровно 6 `…SampleMax.json`: `Container`, `Image`, `Pressable`, `ScrollList`, `Text`, `TextField`
- [x] 6. Запустить `python3 tools/validate.py` — «Ошибок нет»: старой записи не осталось ни в одной модели
- [x] 7. Запустить `python3 tools/validate_model.py <временная папка>/oldRadius.json` — код выхода 1: «`модель.Container.appearance.plain.cornerRadius: «m» — не вариант без данных AppearanceCornerRadius`»
- [x] 8. Запустить `python3 tools/validate_model.py <временная папка>/fullCorner.json` — код выхода 1: «`модель.Container.appearance.plain.cornerRadius.corners.topStart: «full» — не вариант без данных CornerRadius`»
- [x] 9. Запустить `node --test figma-plugin/src/render/core/corners.test.ts` — `pass 4`, `fail 0`
- [x] 10. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] 11. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `models.api`
- [x] 12. Коммит — контракт, плагин и порождённые файлы вместе

### Задача 5: чеклист принимает полное скругление без переменной
- Изменить: `figma-plugin/src/render/core/corners.test.ts` — случай `isFullRadius`
- Изменить: `figma-plugin/src/render/core/corners.ts` — `FULL_RADIUS` числом и функция `isFullRadius`
- Изменить: `figma-plugin/src/checklist.ts:7,259` — пропуск такого угла в `bound`
- Изменить: `docs/project/figma/documentation.md:165` — исключение в пункте 4
- Сам обход в `checklist.ts` тестом не покрыт: он работает с Figma API (TS-TEST-2). Условие вынесено в чистую функцию, обход проверяется в Figma.

- [x] 1. Тест в `corners.test.ts`: импорт и новый случай в конце файла
  ```diff
  -import { cornerRadii } from "./corners.ts";
  +import { cornerRadii, isFullRadius } from "./corners.ts";
  ```
  ```ts
  test("полное скругление — только число full, не радиус шкалы", () => {
      assert.equal(isFullRadius(9999), true);
      assert.equal(isFullRadius(24), false);
      assert.equal(isFullRadius(0), false);
  });
  ```
- [x] 2. Минимальный код
  `corners.ts`:
  ```diff
  -const FULL_RADIUS: Token = { custom: { value: 9999 } };
  +const FULL_RADIUS = 9999;
  ```
  ```diff
  -    if (cornerRadius === "full") return sameCorners(FULL_RADIUS);
  +    if (cornerRadius === "full") return sameCorners({ custom: { value: FULL_RADIUS } });
  ```
  Новая функция — между `cornerRadii` и `sameCorners`:
  ```ts
  /** Число в поле угла — полное скругление: переменной у него нет. */
  export function isFullRadius(radius: number): boolean {
      return radius === FULL_RADIUS;
  }
  ```
  `checklist.ts`, импорты и последняя проверка в цикле по `NUMBER_FIELDS`:
  ```diff
   import type { Build, ChecklistView, Imports } from "./messages";
  +import { isFullRadius } from "./render/core/corners.ts";
  ```
  ```diff
  +                // Полное скругление — число без переменной (docs/project/figma/render.md, «Базовая модель», п. 7).
  +                if (field.endsWith("Radius") && typeof value === "number" && isFullRadius(value)) continue;
                   // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
                   if (typeof value === "number" && value > 0 && !bound[field]) problems.add(`${node.name}: ${field}`);
  ```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `pass 141`, `fail 0`
- [x] 4. Изменить `docs/project/figma/documentation.md:165`, пункт 4: после «у текстов назначен стиль.» вставить «Полное скругление (`full`) — число без переменной, его пункт не проверяет.»
- [x] 5. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] 6. Коммит — тест, код и `documentation.md` вместе

### Задача 6: образец нижнего листа
- Создать: `contracts/components/container/samples/ContainerBottomSheetSample.json` — лист со скруглённым верхом
- Изменить: `contracts/components/container/docs/README.md`, «Примеры» — ссылка на образец
- Тест: не применим — данные без логики; образец разбирают `validate.py` и порождённые тесты моделей Kotlin.

- [x] 1. Создать `contracts/components/container/samples/ContainerBottomSheetSample.json`
  ```json
  {
    "Container": {
      "layout": {
        "width": {
          "sizing": "fill"
        },
        "height": {
          "sizing": "hug"
        },
        "position": "flow"
      },
      "padding": {
        "all": "l"
      },
      "appearance": {
        "plain": {
          "background": {
            "solid": "surface2"
          },
          "cornerRadius": {
            "corners": {
              "topStart": "xl",
              "topEnd": "xl",
              "bottomStart": "zero",
              "bottomEnd": "zero"
            }
          },
          "clip": true
        }
      },
      "arrangement": {
        "vertical": {
          "alignment": "start",
          "distribution": {
            "packed": {
              "gap": "s",
              "position": "top"
            }
          }
        }
      },
      "children": [
        {
          "Text": {
            "layout": {
              "width": {
                "sizing": "fill"
              },
              "height": {
                "sizing": "hug"
              },
              "position": "flow"
            },
            "padding": {
              "all": "zero"
            },
            "appearance": {
              "plain": {}
            },
            "content": {
              "plain": "Доставка"
            },
            "typography": "headlineSmall",
            "color": {
              "solid": "onSurface"
            },
            "alignment": "start"
          }
        },
        {
          "Text": {
            "layout": {
              "width": {
                "sizing": "fill"
              },
              "height": {
                "sizing": "hug"
              },
              "position": "flow"
            },
            "padding": {
              "all": "zero"
            },
            "appearance": {
              "plain": {}
            },
            "content": {
              "plain": "Курьер привезёт заказ завтра с 10 до 14"
            },
            "typography": "bodyMedium",
            "color": {
              "solid": "onSurfaceMuted"
            },
            "alignment": "start"
          }
        }
      ]
    }
  }
  ```
- [x] 2. Добавить ссылку в `contracts/components/container/docs/README.md`
  ```diff
   - [Промо-баннер](../samples/ContainerPromoBannerSample.json) — заголовок поверх картинки, углы скруглены у контейнера.
  +- [Нижний лист](../samples/ContainerBottomSheetSample.json) — скруглены только верхние углы.
  ```
- [x] 3. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [x] 4. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны не изменились
- [x] 6. Коммит

### Приёмка
- [x] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] Запустить `! git grep -qE 'Прежняя запись|прежняя запись' -- contracts figma-plugin` — код выхода 0: временного кода нет
- [x] Запустить `pytest` — `525 passed`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `npm --prefix figma-plugin run build` — «Done»
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: нижний лист описан образцом, шаги 7 и 8 задачи 4 отклонили обе модели
- [x] Крайние случаи обработаны: `custom` в `all` и у угла, `"full"` у всего компонента принимается, записи `"full"` в моделях не изменились, шаблон `$value` в превью `CornerRadius` лежит внутри `all`

## PR 2: тень и скругление всегда имеют значение
**Объём:** `AppearancePlain.json`, 5 файлов плагина, `render.md`, данные спеки Kotlin, 2 эталона API; 10 файлов

### Задача 7: значения по умолчанию в контракте и моделях Kotlin
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt:41` — ожидаемый JSON
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json:16,22` — `default` у `shadow` и `cornerRadius`
- Порождённые: `kotlin/models/api/{android,desktop}/models.api`

- [x] 1. Падающий тест: запись модели содержит тень и скругление по умолчанию — `BANNER_EVENTS_WRITTEN_JSON`
  ```diff
  -    """"padding":{"all":"zero"},"appearance":{"plain":{"clip":false}},""" +
  +    """"padding":{"all":"zero"},""" +
  +    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":false}},""" +
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — падает на проверке: «Contents did not match exactly», в фактическом JSON `"appearance":{"plain":{"clip":false}}`
- [x] 3. Минимальный код — `AppearancePlain.json`
  ```diff
         "name": "shadow",
         "$ref": "foundation/elevation/Elevation",
  -      "required": false,
  -      "description": "Тень. Если не задана, тени нет"
  +      "required": true,
  +      "default": "zero",
  +      "description": "Тень"
       },
       {
         "name": "cornerRadius",
         "$ref": "core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius",
  -      "required": false,
  -      "description": "Скругление углов. Если не задано, углы прямые"
  +      "required": true,
  +      "default": {
  +        "all": "zero"
  +      },
  +      "description": "Скругление углов"
       },
  ```
- [x] 4. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [x] 5. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 6. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — `BUILD SUCCESSFUL`
- [x] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `models.api`
- [x] 8. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 9. Коммит — тест, контракт и эталоны вместе

### Задача 8: плагин рисует `zero` без стиля и привязок
- Изменить: `figma-plugin/src/render/core/corners.test.ts` — случаи `zero`
- Изменить: `figma-plugin/src/render/core/corners.ts` — `zero` числом 0
- Изменить: `figma-plugin/src/render/core/model.ts`, `appearance.ts`, `shown.test.ts` — обязательные поля
- Изменить: `docs/project/figma/render.md` — п. 6 и 7

- [x] 1. Падающий тест: `zero` — число 0 без переменной. В `corners.test.ts` угол `bottomStart` прежнего теста становится `"m"`, в конец файла — два теста
  ```diff
  -    const corners = { topStart: "xl", topEnd: { custom: { value: 6 } }, bottomStart: "zero", bottomEnd: "s" };
  +    const corners = { topStart: "xl", topEnd: { custom: { value: 6 } }, bottomStart: "m", bottomEnd: "s" };
  ```
  ```ts
  test("zero — число 0 без переменной шкалы", () => {
      const square = { custom: { value: 0 } };
      assert.deepEqual(cornerRadii({ all: "zero" }), {
          topStart: square,
          topEnd: square,
          bottomStart: square,
          bottomEnd: square,
      });
  });

  test("corners с zero — число 0 только у этих углов", () => {
      const square = { custom: { value: 0 } };
      const corners = { topStart: "xl", topEnd: "xl", bottomStart: "zero", bottomEnd: "zero" };
      assert.deepEqual(cornerRadii({ corners }), { ...corners, bottomStart: square, bottomEnd: square });
  });
  ```
- [x] 2. Запустить `node --test figma-plugin/src/render/core/corners.test.ts` — `fail 2`: фактическое `'zero'`, ожидалось `{ custom: { value: 0 } }`
- [x] 3. Минимальный код
  `corners.ts` — константа после `FULL_RADIUS`, тело `cornerRadii` и функция в конце файла:
  ```diff
   const FULL_RADIUS = 9999;
  +/** Прямой угол — число без переменной: скругления у него нет. */
  +const NO_RADIUS: Token = { custom: { value: 0 } };
  ```
  ```diff
       if (cornerRadius === "full") return sameCorners({ custom: { value: FULL_RADIUS } });
  -    return "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
  +    const radii = "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
  +    return {
  +        topStart: withoutZero(radii.topStart),
  +        topEnd: withoutZero(radii.topEnd),
  +        bottomStart: withoutZero(radii.bottomStart),
  +        bottomEnd: withoutZero(radii.bottomEnd),
  +    };
   }
  ```
  ```ts
  function withoutZero(radius: Token): Token {
      return radius === "zero" ? NO_RADIUS : radius;
  }
  ```
  `model.ts`, тип `Plain`:
  ```diff
  -    shadow?: Shadow;
  -    cornerRadius?: CornerRadius;
  +    shadow: Shadow;
  +    cornerRadius: CornerRadius;
  ```
  `appearance.ts`, `applyAppearance` и `styleOverlay`:
  ```diff
  -    if (plain.shadow !== undefined) await applyShadow(env, frame, plain.shadow);
  -    if (plain.cornerRadius !== undefined) applyCornerRadius(env, frame, plain.cornerRadius);
  +    if (plain.shadow !== "zero") await applyShadow(env, frame, plain.shadow);
  +    applyCornerRadius(env, frame, plain.cornerRadius);
  ```
  ```diff
  -    if (plain.cornerRadius !== undefined) applyCornerRadius(env, layer, plain.cornerRadius);
  +    applyCornerRadius(env, layer, plain.cornerRadius);
  ```
  `shown.test.ts`, константы:
  ```diff
  -const DEFAULT: Plain = { clip: false };
  -const PRESSED: Plain = { clip: false, overlay: { solid: "overlayPressed" } };
  -const DISABLED: Plain = { clip: true };
  -const FOCUSED: Plain = { clip: false, stroke: { width: "m", color: "primary" } };
  +const DEFAULT: Plain = { shadow: "zero", cornerRadius: { all: "zero" }, clip: false };
  +const PRESSED: Plain = { ...DEFAULT, overlay: { solid: "overlayPressed" } };
  +const DISABLED: Plain = { ...DEFAULT, clip: true };
  +const FOCUSED: Plain = { ...DEFAULT, stroke: { width: "m", color: "primary" } };
  ```
- [x] 4. Запустить `npm --prefix figma-plugin test` — `pass 143`, `fail 0`
- [x] 5. Изменить `docs/project/figma/render.md`, «Базовая модель»: п. 6 дополнить последним предложением «При `shadow: zero` стиля эффекта у слоя нет.»; п. 7 целиком:
  ```markdown
  7. **Скругление** задаётся четырьмя полями: `topStart` — `topLeftRadius`, `topEnd` — `topRightRadius`, `bottomStart` —
     `bottomLeftRadius`, `bottomEnd` — `bottomRightRadius`; `all` — одна величина во всех. Величина шкалы привязана к
     переменной `CornerRadius`, `custom` — число, `zero` — число 0 без переменной. `full` — число 9999 без переменной:
     Figma ограничивает радиус половиной меньшей стороны. Перед записью плагин снимает прежние привязки углов, в том
     числе у слоя наложения.
  ```
- [x] 6. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] 7. Коммит — тест, код и `render.md` вместе

### Приёмка
- [x] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] Запустить `pytest` — `525 passed`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `npm --prefix figma-plugin run build` — «Done»
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: в `models.api` у `Appearance.Plain` поля `shadow` и `cornerRadius` идут до `clip`, то есть среди обязательных
- [x] Крайние случаи обработаны: `zero` у всех углов и у части углов, тень `zero`

## PR 3: содержимое обрезается по умолчанию
**Объём:** `AppearancePlain.json`, README `Appearance`, `render.md`, данные спеки Kotlin, 2 демонстрации и 7 элементов документации; 13 файлов

### Задача 9: `clip` по умолчанию `true`
- Изменить: `UiDesignJsonSpecData.kt` — ожидаемый JSON
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json` — `default` у `clip`
- Изменить: `contracts/core/appearance/demos/plainFields.json`, `contracts/core/layout/demos/pinnedEdge.json` и `figma/documentation/elements/{valueRow,table,grid,section,page,example,exampleWide}.json` — `"clip": false`, чтобы тени и метки внутри не срезались; у `pinnedEdge` метка стоит в скруглённом углу корня (добавлено при плане, 2027-01-02)
- Изменить: `contracts/core/appearance/docs/README.md`, `docs/project/figma/render.md`

- [x] 1. Падающий тест: запись модели содержит `"clip":true` — `BANNER_EVENTS_WRITTEN_JSON`
  ```diff
  -    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":false}},""" +
  +    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":true}},""" +
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — падает на проверке: «Contents did not match exactly», в фактическом JSON `"clip":false`
- [x] 3. Минимальный код — `AppearancePlain.json`, поле `clip`
  ```diff
  -      "default": false,
  +      "default": true,
  ```
- [x] 4. Создать `<временная папка>/unclip.py`
  ```python
  """Ставит "clip": false корню модели: {"Container": ...} лежит в ключе model."""

  import json
  import sys
  from pathlib import Path

  for name in sys.argv[1:]:
      path = Path(name)
      data = json.loads(path.read_text())
      data["model"]["Container"]["appearance"]["plain"]["clip"] = False
      path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n")
  ```
- [x] 5. Запустить — код выхода 0, в каждом из 9 файлов добавлено одно поле `"clip": false`
  ```sh
  python3 <временная папка>/unclip.py contracts/core/appearance/demos/plainFields.json contracts/core/layout/demos/pinnedEdge.json figma/documentation/elements/valueRow.json figma/documentation/elements/table.json figma/documentation/elements/grid.json figma/documentation/elements/section.json figma/documentation/elements/page.json figma/documentation/elements/example.json figma/documentation/elements/exampleWide.json
  ```
- [x] 6. Изменить `contracts/core/appearance/docs/README.md`
  ```diff
  -- Содержимое не должно выходить за скруглённые углы — `clip`.
  +- Ребёнок должен быть виден за формой компонента: бейдж на круглом аватаре, карточки с тенью у самого края колонки, —
  +  `"clip": false`.
  ```
  ```diff
   Тень повторяет форму компонента и рисуется только снаружи: сквозь прозрачный или полупрозрачный фон её не видно.
   
  +### Обрезка
  +
  +Содержимое обрезается по форме компонента, вместе с тенями детей. Своя тень компонента не обрезается. Чтобы тени
  +карточек в колонке были видны целиком, `clip` выключается и у колонки, и у контейнеров вокруг неё.
  +
   ### Полное скругление
  ```
- [x] 7. Изменить `docs/project/figma/render.md`, «Базовая модель», п. 6 целиком
  ```markdown
  6. Тень в Figma расходится с платформами в двух случаях. У компонента без фона Figma рисует тень от содержимого, а
     платформы — от формы компонента. `spread` у фрейма действует, только если у него есть фон и не выключен `clip` (по
     умолчанию включён). При `shadow: zero` стиля эффекта у слоя нет.
  ```
- [x] 8. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [x] 9. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 10. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — `BUILD SUCCESSFUL`
- [x] 11. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны не изменились
- [x] 12. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 13. Коммит — тест, контракт, модели и документация вместе

### Приёмка
- [x] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] Запустить `pytest` — `525 passed`
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `npm --prefix figma-plugin run build` — «Done»
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: модель без `clip` записывается с `"clip":true`
- [x] Крайние случаи обработаны: явные `"clip": true` в моделях не изменились
- [x] Критерии цели из «Обзора»:
  - [x] нижний лист описан `ContainerBottomSheetSample.json`; отрисовка — в «После завершения»
  - [x] `shadow` и `cornerRadius` в Kotlin не nullable
  - [x] `clip` по умолчанию `true`
  - [x] старая запись и `full` внутри `corners` отклонены (задача 4, шаги 7 и 8)
  - [x] в `AppearanceCornerRadiusMode` одно значение `full`, поддержки старой записи нет
  - [x] все команды проекта зелёные
- [x] Документация: README `Appearance`, `CornerRadius`, `Container`, `render.md`, `documentation.md` — обновлены в своих блоках

## Открыто
- Нет.

## После завершения
- Ручная проверка в Figma (`docs/project/figma/check.md`) — в открытом итоговом PR в `dev`, до слияния. Собрать `python3 tools/bundle.py` и `npm --prefix figma-plugin run build`, открыть `build/bundle.json` в плагине, отрисовать библиотеку, образцы и документацию. Ожидается:
  - кнопки и карточки выглядят как раньше;
  - `ContainerBottomSheetSample`: скруглены только верхние углы, нижние прямые;
  - наложение у кнопок повторяет форму корня, привязки к `cornerRadius/full` нет, самой переменной `cornerRadius/full` в библиотеке тоже нет;
  - в отчёте сборки документации пункт 4 Release Checklist у `TextField` не сообщает о скруглении;
  - у компонента без тени и скругления нет стиля эффекта и привязок углов;
  - на страницах `Elevation` и `Appearance` тени видны целиком;
  - в демонстрациях `pinnedEdge` и `pinnedContent` метки не срезаны.
- Статус `figma: released` у `Appearance` и `CornerRadius` возвращается после этой проверки по `docs/project/figma/checklist.md`, не в этом плане.
- Compose-библиотека — `ui-design-system-compose`#65, после выпуска моделей.
