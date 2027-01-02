# Форма Appearance: отдельные углы, обрезка и значения по умолчанию

**Цель:** `Appearance` описывает скругление отдельных углов, всегда имеет тень и скругление и по умолчанию обрезает содержимое.
**Архитектура:** Запись `cornerRadius` становится внутренним типом `AppearanceCornerRadius`: `full`, `all` или `corners`. Плагин получает радиусы четырёх углов из чистой функции `cornerRadii`. На время перевода моделей контракт принимает и старую, и новую запись; старая удаляется в PR 4.
**Стек:** JSON-контракты, Python (`tools/`), TypeScript (`figma-plugin/`, `node --test`), Kotlin Multiplatform (генерируемые модели, KotestKit).

---

## Ограничения
- Не трогать: `bundleFormat` в `spec-versions.json` — решение груминга, пункт 3, секция 3.
- Не трогать: `background`, `stroke`, `overlay` в `AppearancePlain` — остаются необязательными (груминг, пункт 9).
- Не трогать: 488 записей `"full"` и явные `"clip": true` в моделях — они верны и в новой записи (груминг, пункты 3 и 10).
- Не трогать: репозиторий `ui-design-system-compose` — там своя задача #65.
- `…SampleMin.json` и `…SampleMax.json` меняет только `python3 tools/sync.py`, руками они не правятся (`docs/project/contracts/samples.md`).
- Статус `released` не ставится: он возвращается после проверки в Figma (`docs/project/figma/checklist.md`).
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
  - все команды проекта зелёные.

## Контекст
- Задействованные файлы:
  - `contracts/core/appearance/definitions/plain/AppearancePlain.json` — единственное поле со ссылкой на `CornerRadius`;
  - `contracts/foundation/corners/` — шкала радиусов, в ней `full` = 9999;
  - `figma-plugin/src/render/core/appearance.ts` — оформление корня и слой `overlay`;
  - `figma-plugin/src/render/foundation/scale.ts` — `assignScale`: число и привязка к переменной;
  - `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt` — ожидаемый JSON со значениями по умолчанию.
- Паттерны: расчёт отдельно от Figma API — `figma-plugin/src/render/core/sides.ts` и `sides.test.ts`; запись «все / каждая сторона» — контракт `Padding`.
- Зависимости: `tools/sync.py` порождает `.idea/jsonSchemas.xml` и `…SampleMax.json`; `updateKotlinAbi` порождает `kotlin/models/api/{android,desktop}/models.api`.
- План проверен прогоном на копии репозитория от `3295c88`: состояние после каждого блока проходит `validate.py`, сборку Kotlin и проверки плагина. В Figma ничего не проверялось.

## Структура файлов
Карта пакетов `contracts/core/appearance/definitions/plain/`:
- `cornerRadius/` — запись скругления углов компонента
- Источник структуры: `docs/project/contracts/layout.md`, CTR-LAYOUT-4

Запись скругления (PR 1, PR 4):
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json` — варианты записи: `full`, `all`, `corners`
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadiusMode.json` — варианты без данных; до PR 4 в нём и прежние величины шкалы
- Создать: `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCorners.json` — радиус каждого угла
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json:22` — ссылка поля `cornerRadius`
- Изменить: `contracts/core/appearance/Appearance.json`, `contracts/foundation/corners/CornerRadius.json` — статус Figma, описание
- Изменить: `contracts/foundation/corners/definitions/CornerRadiusScale.json` — шкала без `full`
- Изменить: `contracts/core/appearance/docs/README.md`, `contracts/foundation/corners/docs/README.md` — где описан `full`

Отрисовка скругления (PR 1, PR 4, PR 5):
- Создать: `figma-plugin/src/render/core/corners.ts` — радиусы углов из записи; вход: `cornerRadii(cornerRadius: CornerRadius): Corners`
- Создать: `figma-plugin/src/render/core/corners.test.ts` — случаи `full`, `all`, `corners`, `custom`, `zero`
- Изменить: `figma-plugin/src/render/foundation/scale.ts:53` — вместо `assignRadius` снятие привязок; вход: `unbindScale(node: Scaled, fields: readonly ScaleField[]): void`
- Изменить: `figma-plugin/src/render/core/base.ts:11` — вызов `unbindScale`
- Изменить: `figma-plugin/src/render/core/appearance.ts:15,33` — одна функция скругления у корня и наложения
- Изменить: `figma-plugin/src/render/core/model.ts:43` — тип `CornerRadius`
- Изменить: `figma-plugin/src/render/core/shown.test.ts:6` — полные значения `Plain` (PR 5)
- Изменить: `docs/project/figma/render.md` — «Базовая модель», таблица и п. 3, 6, 7

Release Checklist (PR 5):
- Изменить: `figma-plugin/src/render/core/corners.ts` — признак полного скругления; вход: `isFullRadius(radius: number): boolean`
- Изменить: `figma-plugin/src/checklist.ts:7,259` — полное скругление без переменной не ошибка
- Изменить: `docs/project/figma/documentation.md:165` — то же исключение в пункте 4

Модели в новой записи (PR 2–4):
- Создать: `contracts/components/container/samples/ContainerBottomSheetSample.json` — нижний лист
- Изменить: `contracts/components/container/docs/README.md` — ссылка на образец
- Изменить: 17 именованных `*Sample.json` (PR 2), 13 демонстраций и 4 `preview.json` (PR 3), 7 элементов `figma/documentation/elements/` (PR 4) — запись `all`
- Изменить: `docs/project/figma/documentation.md:265` — превью `CornerRadius`

Значения по умолчанию (PR 5, PR 6):
- Изменить: `AppearancePlain.json` — `default` у `shadow`, `cornerRadius`, `clip`
- Изменить: `UiDesignJsonSpecData.kt:41` — ожидаемый JSON
- Изменить: `contracts/core/appearance/demos/plainFields.json` и 7 элементов документации — `"clip": false`

Порождённые: `.idea/jsonSchemas.xml` (PR 1), 6 `…SampleMax.json` (PR 4), `kotlin/models/api/{android,desktop}/models.api` (PR 1, 4, 5).

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — `full` отдельным вариантом, `default` только у `shadow` и `cornerRadius`, `clip` остаётся `boolean`.
- Решения:
  - `full` — не значение шкалы: это форма всего компонента; на части углов Compose рисует не половину меньшей стороны, а всю.
  - Переход через временные величины в `AppearanceCornerRadiusMode`: 106 значений не помещаются в один PR из 20 файлов, а каждый блок должен собираться.
  - Long-ветка: переходное состояние не попадает в `dev`.
  - Перед записью углов привязки снимаются: слой `overlay` переиспользуется и иначе сохранил бы прежнюю переменную.
  - Пункт 4 Release Checklist требует переменную у каждого ненулевого скругления, а у `full` её больше нет: чеклист пропускает такой угол, иначе `TextField` с круглой кнопкой очистки не прошёл бы его никогда. Исправление — в PR 5: в PR 1 с ним вышел бы 21 файл. Между PR 1 и PR 5 пункт ложно падает, только в long-ветке.
  - `zero` в Figma — число 0 без переменной, тень `zero` — без стиля эффекта: у компонента без оформления нет привязок.
- Как вписывается в систему: компоненты не меняются, все берут скругление из `AppearancePlain`.
- Обратная совместимость: не нужна — ломающее изменение согласовано в #538, `Appearance` и `CornerRadius` возвращаются в `figma: notReleased`.
- Известная цена `clip: true`: у колонки без скругления тени карточек срезаются по её краю, пока не указан `"clip": false`.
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

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: `Appearance` принимает скругление отдельных углов
  - [x] Задача 1: контракт принимает `full`, `all` и `corners`
  - [x] Задача 2: плагин рисует радиус каждого угла
  - [x] Приёмка
- PR 2: образцы компонентов показывают новую запись скругления
  - [ ] Задача 3: именованные образцы переведены на `all`
  - [ ] Задача 4: образец нижнего листа
  - [ ] Приёмка
- PR 3: демонстрации и превью записаны по-новому
  - [ ] Задача 5: демонстрации и превью переведены на `all`
  - [ ] Приёмка
- PR 4: старая запись скругления отклоняется
  - [ ] Задача 6: элементы документации переведены на `all`
  - [ ] Задача 7: прежние величины удалены из контракта и плагина
  - [ ] Приёмка
- PR 5: тень и скругление всегда имеют значение
  - [ ] Задача 8: значения по умолчанию в контракте и моделях Kotlin
  - [ ] Задача 9: плагин рисует `zero` без стиля и привязок
  - [ ] Задача 10: чеклист принимает полное скругление без переменной
  - [ ] Приёмка
- PR 6: содержимое обрезается по умолчанию
  - [ ] Задача 11: `clip` по умолчанию `true`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по разделу «После завершения» — в открытом итоговом PR в `dev`, до слияния.

## PR 1: `Appearance` принимает скругление отдельных углов
**Объём:** контракты `Appearance` и `CornerRadius`, отрисовка углов в плагине, `render.md`, эталоны API; 19 файлов

### Задача 1: контракт принимает `full`, `all` и `corners`
- Создать: три файла в `contracts/core/appearance/definitions/plain/cornerRadius/`
- Изменить: `AppearancePlain.json:22`, `Appearance.json`, `CornerRadius.json`, `CornerRadiusScale.json`, README `Appearance` и `CornerRadius`
- Порождённые: `.idea/jsonSchemas.xml`, `kotlin/models/api/{android,desktop}/models.api`
- Тест: не применим — в контрактах нет логики, формат проверяет `validate.py`.

- [x] 1. Создать `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json`. Подсказка `sample` — в старой записи до PR 4, чтобы `…SampleMax.json` не менялись раньше времени
  ```json
  {
    "name": "AppearanceCornerRadius",
    "type": "oneOf",
    "description": "Скругление углов компонента: полное, одинаковое у всех углов или своё у каждого",
    "sample": "m",
    "oneOf": [
      {
        "$ref": "core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadiusMode",
        "inline": true
      },
      {
        "$ref": "foundation/corners/CornerRadius",
        "name": "all",
        "description": "Одинаковый радиус у всех углов"
      },
      {
        "$ref": "core/appearance/definitions/plain/cornerRadius/AppearanceCorners",
        "name": "corners"
      }
    ]
  }
  ```
- [x] 2. Создать `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadiusMode.json`
  ```json
  {
    "name": "AppearanceCornerRadiusMode",
    "type": "enum",
    "description": "Скругление без своего радиуса",
    "values": [
      {
        "name": "full",
        "description": "Полное скругление: радиус равен половине меньшей стороны компонента"
      },
      {
        "name": "zero",
        "description": "Прежняя запись `all` с `zero`, до перевода моделей"
      },
      {
        "name": "xs",
        "description": "Прежняя запись `all` с `xs`, до перевода моделей"
      },
      {
        "name": "s",
        "description": "Прежняя запись `all` с `s`, до перевода моделей"
      },
      {
        "name": "m",
        "description": "Прежняя запись `all` с `m`, до перевода моделей"
      },
      {
        "name": "l",
        "description": "Прежняя запись `all` с `l`, до перевода моделей"
      },
      {
        "name": "xl",
        "description": "Прежняя запись `all` с `xl`, до перевода моделей"
      }
    ]
  }
  ```
- [x] 3. Создать `contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCorners.json`
  ```json
  {
    "name": "AppearanceCorners",
    "type": "object",
    "description": "Свой радиус у каждого угла",
    "properties": [
      {
        "name": "topStart",
        "$ref": "foundation/corners/CornerRadius",
        "required": true,
        "description": "Верхний угол в начале строки"
      },
      {
        "name": "topEnd",
        "$ref": "foundation/corners/CornerRadius",
        "required": true,
        "description": "Верхний угол в конце строки"
      },
      {
        "name": "bottomStart",
        "$ref": "foundation/corners/CornerRadius",
        "required": true,
        "description": "Нижний угол в начале строки"
      },
      {
        "name": "bottomEnd",
        "$ref": "foundation/corners/CornerRadius",
        "required": true,
        "description": "Нижний угол в конце строки"
      }
    ]
  }
  ```
- [x] 4. Изменить существующие контракты
  `contracts/core/appearance/definitions/plain/AppearancePlain.json`, поле `cornerRadius`:
  ```diff
  -      "$ref": "foundation/corners/CornerRadius",
  +      "$ref": "core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius",
  ```
  `contracts/core/appearance/Appearance.json` и `contracts/foundation/corners/CornerRadius.json`, `releaseVersions`:
  ```diff
  -    "figma": "released",
  +    "figma": "notReleased",
  ```
  `contracts/foundation/corners/CornerRadius.json`, описание:
  ```diff
  -  "description": "Радиус скругления углов элемента. Значения задаются в условных единицах: dp на Android, pt на iOS, px в Figma. Какие углы скругляются, определяет компонент",
  +  "description": "Радиус скругления углов элемента. Значения задаются в условных единицах: dp на Android, pt на iOS, px в Figma",
  ```
  `contracts/foundation/corners/definitions/CornerRadiusScale.json`, конец списка `values`:
  ```diff
         "name": "xl",
         "description": "Очень большое скругление",
         "value": 24
  -    },
  -    {
  -      "name": "full",
  -      "description": "Полное скругление: радиус равен половине меньшей стороны элемента. Задаётся величиной, заведомо превышающей размеры элементов; платформы ограничивают радиус половиной меньшей стороны",
  -      "value": 9999
       }
  ```
- [x] 5. Изменить README
  `contracts/core/appearance/docs/README.md`:
  ```diff
   - Компоненту нужен фон, обводка, тень или скругление.
  +- Скруглена только часть углов, например верхние у нижнего листа, — `corners`.
  +- Кнопка-«таблетка» или круглый аватар — `full`.
   - Содержимое закрывает фон, например картинка в баннере: отклик на нажатие и приглушение выключенного задаёт `overlay`.
  ```
  ```diff
   Тень повторяет форму компонента и рисуется только снаружи: сквозь прозрачный или полупрозрачный фон её не видно.
   
  +### Полное скругление
  +
  +При `full` короткие стороны становятся полукругами. Круг получается, только если ширина и высота равны.
  +
   ### Форма наложения
  ```
  Последний пункт файла, сразу после пункта «Вариант определяет компонент, а не автор модели»:
  ```diff
  +- **`full` — не радиус из шкалы.** Он описывает форму всего компонента, поэтому у отдельного угла его задать нельзя.
  ```
  `contracts/foundation/corners/docs/README.md` целиком:
  ```markdown
  # CornerRadius

  Радиус скругления угла: одна шкала для всех компонентов.

  ## Когда использовать

  - Радиус задаётся у всех углов компонента или у каждого отдельно — значением шкалы.
  - `custom` — исключение: ни одно значение шкалы не подходит.

  Что взять вместо:

  - кнопка-«таблетка» или круглый аватар — `full` у `cornerRadius` в
    [`Appearance`](../../../core/appearance/docs/README.md): это форма всего компонента, а не радиус угла.
  ```
- [x] 6. Запустить `python3 tools/sync.py` — код выхода 0, изменён `.idea/jsonSchemas.xml`
- [x] 7. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 8. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `models.api`
- [x] 9. Коммит — контракты, README и порождённые файлы вместе

### Задача 2: плагин рисует радиус каждого угла
- Создать: `figma-plugin/src/render/core/corners.ts` — радиусы углов из записи
- Создать: `figma-plugin/src/render/core/corners.test.ts` — случаи записи
- Изменить: `scale.ts:4,52–57`, `base.ts:3,11–14`, `appearance.ts:2,5,15,33`, `model.ts:43`, `docs/project/figma/render.md`

- [x] 1. Тест `figma-plugin/src/render/core/corners.test.ts`: `full`, `all`, `custom`, `corners`, прежняя запись
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { cornerRadii } from "./corners.ts";

  test("full — у всех углов число больше любого слоя, без переменной шкалы", () => {
      const full = { custom: { value: 9999 } };
      assert.deepEqual(cornerRadii("full"), { topStart: full, topEnd: full, bottomStart: full, bottomEnd: full });
  });

  test("all — одинаковый радиус у всех углов", () => {
      assert.deepEqual(cornerRadii({ all: "m" }), { topStart: "m", topEnd: "m", bottomStart: "m", bottomEnd: "m" });
  });

  test("all — custom сохраняется", () => {
      const custom = { custom: { value: 6 } };
      assert.deepEqual(cornerRadii({ all: custom }), {
          topStart: custom,
          topEnd: custom,
          bottomStart: custom,
          bottomEnd: custom,
      });
  });

  test("corners — углы как заданы, custom сохраняется", () => {
      const corners = { topStart: "xl", topEnd: { custom: { value: 6 } }, bottomStart: "zero", bottomEnd: "s" };
      assert.deepEqual(cornerRadii({ corners }), corners);
  });

  test("прежняя запись — величина шкалы у всех углов", () => {
      assert.deepEqual(cornerRadii("m"), { topStart: "m", topEnd: "m", bottomStart: "m", bottomEnd: "m" });
  });
  ```
- [x] 2. Минимальный код
  `figma-plugin/src/render/core/corners.ts`:
  ```ts
  // Радиусы углов из записи `cornerRadius` (contracts/core/appearance/docs/README.md, «Полное скругление»).
  import type { Token } from "../foundation/token.ts";
  import type { CornerRadius } from "./model.ts";

  /** Радиусы по углам; `start` — левая сторона: Figma рисует только слева направо. */
  export type Corners = { topStart: Token; topEnd: Token; bottomStart: Token; bottomEnd: Token };

  /** Радиус заведомо больше половины меньшей стороны: Figma сама ограничивает его половиной. */
  const FULL_RADIUS: Token = { custom: { value: 9999 } };

  /** Радиусы углов: `full` — полное скругление, `all` — все одинаковые, `corners` — как заданы. */
  export function cornerRadii(cornerRadius: CornerRadius): Corners {
      if (cornerRadius === "full") return sameCorners(FULL_RADIUS);
      // Прежняя запись: величина шкалы без `all`.
      if (typeof cornerRadius === "string") return sameCorners(cornerRadius);
      return "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
  }

  function sameCorners(radius: Token): Corners {
      return { topStart: radius, topEnd: radius, bottomStart: radius, bottomEnd: radius };
  }
  ```
  `figma-plugin/src/render/core/model.ts` — тип перед `Plain` и поле в `Plain`:
  ```diff
  +/**
  + * Скругление углов (contracts/core/appearance/definitions/plain/cornerRadius/AppearanceCornerRadius.json); строка,
  + * кроме `full`, — прежняя запись величиной шкалы.
  + */
  +export type CornerRadius =
  +    | string
  +    | { all: Token }
  +    | { corners: { topStart: Token; topEnd: Token; bottomStart: Token; bottomEnd: Token } };
   /** Оформление одного состояния (contracts/core/appearance/definitions/plain/AppearancePlain.json). */
   export type Plain = {
       background?: Fill;
       shadow?: Shadow;
  -    cornerRadius?: Token;
  +    cornerRadius?: CornerRadius;
  ```
  `figma-plugin/src/render/foundation/scale.ts` — удалить импорт `CORNER_RADIUS`, функцию `assignRadius` заменить:
  ```diff
  -import { CORNER_RADIUS } from "../../ids.ts";
  ```
  ```diff
  -/** Скругление всех четырёх углов величиной `CornerRadius`. */
  -export function assignRadius(env: Env, node: Scaled, token: Token): void {
  -    for (const field of ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"] as const) {
  -        assignScale(env, node, field, CORNER_RADIUS, token);
  +/** Снимает привязки полей к переменным: прежнее число поля остаётся, новое задаёт модель. */
  +export function unbindScale(node: Scaled, fields: readonly ScaleField[]): void {
  +    for (const field of fields) {
  +        // oxlint-disable-next-line typescript/no-deprecated -- `null` снимает привязку, typings относят его к устаревшей перегрузке с id
  +        if (node.boundVariables?.[field] !== undefined) node.setBoundVariable(field, null);
       }
   }
  ```
  Подавление линтера не новое: строка переезжает из `base.ts` вместе с кодом.
  `figma-plugin/src/render/core/base.ts`:
  ```diff
  -import { SCALE_FIELDS } from "../foundation/scale.ts";
  +import { SCALE_FIELDS, unbindScale } from "../foundation/scale.ts";
  ```
  ```diff
  -    for (const field of SCALE_FIELDS) {
  -        // oxlint-disable-next-line typescript/no-deprecated -- `null` снимает привязку, typings относят его к устаревшей перегрузке с id
  -        if (frame.boundVariables?.[field] !== undefined) frame.setBoundVariable(field, null);
  -    }
  +    unbindScale(frame, SCALE_FIELDS);
  ```
  `figma-plugin/src/render/core/appearance.ts` — импорты:
  ```diff
  -import { BORDER_WIDTH } from "../../ids.ts";
  +import { BORDER_WIDTH, CORNER_RADIUS } from "../../ids.ts";
   import { paint } from "../foundation/color.ts";
   import { applyShadow } from "../foundation/elevation.ts";
  -import { assignRadius, assignScale } from "../foundation/scale.ts";
  +import { assignScale, type Scaled, unbindScale } from "../foundation/scale.ts";
   import type { Env } from "../foundation/tokens.ts";
  +import { cornerRadii } from "./corners.ts";
   import type { Box, LayoutEnv } from "./layout.ts";
  -import type { Plain } from "./model.ts";
  +import type { CornerRadius, Plain } from "./model.ts";
  ```
  Вызовы в `applyAppearance` и `styleOverlay`:
  ```diff
  -    if (plain.cornerRadius !== undefined) assignRadius(env, frame, plain.cornerRadius);
  +    if (plain.cornerRadius !== undefined) applyCornerRadius(env, frame, plain.cornerRadius);
  ```
  ```diff
  -    if (plain.cornerRadius !== undefined) assignRadius(env, layer, plain.cornerRadius);
  +    if (plain.cornerRadius !== undefined) applyCornerRadius(env, layer, plain.cornerRadius);
  ```
  Новая функция — между `applyAppearance` и `styleOverlay`:
  ```ts
  /**
   * Скругление углов; `start` — левая сторона. Прежние привязки снимаются: слой наложения переиспользуется, а угол без
   * переменной — число.
   */
  function applyCornerRadius(env: Env, node: Scaled, cornerRadius: CornerRadius): void {
      unbindScale(node, ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"]);
      const radii = cornerRadii(cornerRadius);
      assignScale(env, node, "topLeftRadius", CORNER_RADIUS, radii.topStart);
      assignScale(env, node, "topRightRadius", CORNER_RADIUS, radii.topEnd);
      assignScale(env, node, "bottomLeftRadius", CORNER_RADIUS, radii.bottomStart);
      assignScale(env, node, "bottomRightRadius", CORNER_RADIUS, radii.bottomEnd);
  }
  ```
- [x] 3. Запустить `node --test figma-plugin/src/render/core/corners.test.ts` — `pass 5`, `fail 0`
- [x] 4. Дописать `docs/project/figma/render.md`, «Базовая модель»: в строке таблицы `appearance` вместо `` `cornerRadius`, `` — «скругление углов (п. 7),»; в п. 3 вместо «`cornerRadius` корня» — «скруглением корня»; после п. 6 — новый п. 7:
  ```markdown
  7. **Скругление** задаётся четырьмя полями: `topStart` — `topLeftRadius`, `topEnd` — `topRightRadius`, `bottomStart` —
     `bottomLeftRadius`, `bottomEnd` — `bottomRightRadius`; `all` — одна величина во всех. Величина шкалы привязана к
     переменной `CornerRadius`, `custom` — число. `full` — число 9999 без переменной: Figma ограничивает радиус половиной
     меньшей стороны. Перед записью плагин снимает прежние привязки углов, в том числе у слоя наложения.
  ```
- [x] 5. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 6. Запустить `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0, «All matched files use the correct format»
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
- [x] Что даёт этот PR — проверено: `corners` проходит тест, модели со старой записью проходят `validate.py`
- [x] Крайние случаи обработаны: `custom` в `all` и у угла, `full` без переменной, прежняя запись

## PR 2: образцы компонентов показывают новую запись скругления
**Объём:** 17 именованных образцов, новый образец нижнего листа, README `Container`; 19 файлов

### Задача 3: именованные образцы переведены на `all`
- Изменить: 17 файлов `*Sample.json` из команды шага 2 — запись `all`; `…SampleMax.json` не трогаются
- Тест: не применим — данные без логики, формат проверяет `validate.py`.

- [ ] 1. Создать `<временная папка>/wrap_radius.py`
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
- [ ] 2. Запустить — код выхода 0, `git status --short` показывает ровно 17 изменённых файлов
  ```sh
  python3 <временная папка>/wrap_radius.py contracts/components/container/samples/ContainerProductCardSample.json contracts/components/container/samples/ContainerPromoBannerSample.json contracts/components/image/samples/ImageProductPhotoSample.json contracts/components/pressable/samples/PressableProductCardSample.json contracts/components/scrollList/samples/ScrollListCarouselSample.json contracts/components/scrollList/samples/ScrollListChatSample.json contracts/components/scrollList/samples/ScrollListGallerySample.json contracts/components/scrollList/samples/ScrollListOnboardingSample.json contracts/components/scrollList/samples/ScrollListSearchSample.json contracts/components/scrollList/samples/ScrollListShelfSample.json contracts/components/textField/samples/TextFieldAmountSample.json contracts/components/textField/samples/TextFieldDisabledFilledSample.json contracts/components/textField/samples/TextFieldEmailEmptySample.json contracts/components/textField/samples/TextFieldEmailSample.json contracts/components/textField/samples/TextFieldMessageSample.json contracts/components/textField/samples/TextFieldPasswordSample.json contracts/components/textField/samples/TextFieldSmsCodeSample.json
  ```
  В диффе каждая правка одного вида:
  ```diff
  -          "cornerRadius": "m"
  +          "cornerRadius": {
  +            "all": "m"
  +          }
  ```
- [ ] 3. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [ ] 4. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 5. Коммит

### Задача 4: образец нижнего листа
- Создать: `contracts/components/container/samples/ContainerBottomSheetSample.json` — лист со скруглённым верхом
- Изменить: `contracts/components/container/docs/README.md`, «Примеры» — ссылка на образец
- Тест: не применим — данные без логики; образец разбирают `validate.py` и порождённые тесты моделей Kotlin.

- [ ] 1. Создать `contracts/components/container/samples/ContainerBottomSheetSample.json`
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
- [ ] 2. Добавить ссылку в `contracts/components/container/docs/README.md`
  ```diff
   - [Промо-баннер](../samples/ContainerPromoBannerSample.json) — заголовок поверх картинки, углы скруглены у контейнера.
  +- [Нижний лист](../samples/ContainerBottomSheetSample.json) — скруглены только верхние углы.
  ```
- [ ] 3. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [ ] 4. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны не изменились
- [ ] 6. Коммит

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `pytest` — `525 passed`
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: нижний лист описан образцом, `corners` разбирается моделями Kotlin
- [ ] Крайние случаи обработаны: записи `"full"` в образцах не изменились

## PR 3: демонстрации и превью записаны по-новому
**Объём:** 13 демонстраций `core`, 4 превью `foundation`, таблица превью в документации; 18 файлов

### Задача 5: демонстрации и превью переведены на `all`
- Изменить: 17 файлов из команды шага 2 — запись `all`; `docs/project/figma/documentation.md:265`
- Тест: не применим — данные без логики, формат проверяет `validate.py`.

- [ ] 1. Создать `<временная папка>/wrap_radius.py` — код как в задаче 3, шаг 1
- [ ] 2. Запустить — код выхода 0, `git status --short` показывает ровно 17 изменённых файлов
  ```sh
  python3 <временная папка>/wrap_radius.py contracts/core/appearance/demos/controlStates.json contracts/core/appearance/demos/focusableStates.json contracts/core/appearance/demos/plainFields.json contracts/core/appearance/demos/selectableStates.json contracts/core/layout/demos/minMax.json contracts/core/layout/demos/pinnedContent.json contracts/core/layout/demos/pinnedCorners.json contracts/core/layout/demos/pinnedEdge.json contracts/core/layout/demos/pinnedStretch.json contracts/core/layout/demos/widthSizing.json contracts/core/padding/demos/all.json contracts/core/padding/demos/sides.json contracts/core/padding/demos/symmetric.json contracts/foundation/border/preview.json contracts/foundation/color/preview.json contracts/foundation/corners/preview.json contracts/foundation/elevation/preview.json
  ```
  В `contracts/foundation/corners/preview.json` получается `"cornerRadius": { "all": "$value" }`.
- [ ] 3. Изменить `docs/project/figma/documentation.md:265`
  ```diff
  -| `CornerRadius`   | `Container` `xl × xl`, фон `surface2`, скругление `$value`                                                 |
  +| `CornerRadius`   | `Container` `xl × xl`, фон `surface2`, скругление всех углов `$value`                                      |
  ```
- [ ] 4. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [ ] 5. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны не изменились
- [ ] 7. Коммит

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `pytest` — `525 passed`
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: в `contracts/core` и `contracts/foundation` нет величины шкалы без `all`, кроме подсказки `sample` у `AppearanceCornerRadius`
- [ ] Крайние случаи обработаны: шаблон `$value` в превью `CornerRadius` лежит внутри `all`

## PR 4: старая запись скругления отклоняется
**Объём:** 7 элементов документации, 2 типа скругления, 3 файла плагина, порождённые 6 `…SampleMax.json` и 2 эталона API; 20 файлов — ровно лимит, добавлять в блок нечего

### Задача 6: элементы документации переведены на `all`
- Изменить: 7 файлов из команды шага 2 — запись `all`
- Тест: не применим — данные без логики, формат проверяет `validate.py`.

- [ ] 1. Создать `<временная папка>/wrap_radius.py` — код как в задаче 3, шаг 1
- [ ] 2. Запустить — код выхода 0, `git status --short` показывает ровно 7 изменённых файлов
  ```sh
  python3 <временная папка>/wrap_radius.py figma/documentation/elements/axisRow.json figma/documentation/elements/checklistRow.json figma/documentation/elements/example.json figma/documentation/elements/exampleWide.json figma/documentation/elements/propertyRow.json figma/documentation/elements/releaseRow.json figma/documentation/elements/section.json
  ```
- [ ] 3. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 4. Коммит

### Задача 7: прежние величины удалены из контракта и плагина
- Изменить: `AppearanceCornerRadius.json` (`sample`), `AppearanceCornerRadiusMode.json` (только `full`)
- Изменить: `figma-plugin/src/render/core/corners.ts`, `corners.test.ts`, `model.ts` — без прежней записи
- Порождённые: 6 `…SampleMax.json`, `kotlin/models/api/{android,desktop}/models.api`

- [ ] 1. Создать модели, которые должны отклоняться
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
- [ ] 2. Запустить `python3 tools/validate_model.py <временная папка>/oldRadius.json` — код выхода 0: прежняя запись ещё принимается
- [ ] 3. Изменить контракт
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
- [ ] 4. Убрать прежнюю запись из плагина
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
- [ ] 5. Запустить `python3 tools/sync.py` — код выхода 0, изменены ровно 6 `…SampleMax.json`: `Container`, `Image`, `Pressable`, `ScrollList`, `Text`, `TextField`
- [ ] 6. Запустить `python3 tools/validate.py` — «Ошибок нет»: старой записи не осталось ни в одной модели
- [ ] 7. Запустить `python3 tools/validate_model.py <временная папка>/oldRadius.json` — код выхода 1: «`модель.Container.appearance.plain.cornerRadius: «m» — не вариант без данных AppearanceCornerRadius`»
- [ ] 8. Запустить `python3 tools/validate_model.py <временная папка>/fullCorner.json` — код выхода 1: «`модель.Container.appearance.plain.cornerRadius.corners.topStart: «full» — не вариант без данных CornerRadius`»
- [ ] 9. Запустить `node --test figma-plugin/src/render/core/corners.test.ts` — `pass 4`, `fail 0`
- [ ] 10. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] 11. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `models.api`
- [ ] 12. Коммит — контракт, плагин и порождённые файлы вместе

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `pytest` — `525 passed`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `npm --prefix figma-plugin run build` — «Done»
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: шаги 7 и 8 задачи 7 отклонили обе модели
- [ ] Крайние случаи обработаны: `"full"` у всего компонента по-прежнему принимается

## PR 5: тень и скругление всегда имеют значение
**Объём:** `AppearancePlain.json`, 6 файлов плагина, `render.md`, `documentation.md`, данные спеки Kotlin, 2 эталона API; 12 файлов

### Задача 8: значения по умолчанию в контракте и моделях Kotlin
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt:41` — ожидаемый JSON
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json:16,22` — `default` у `shadow` и `cornerRadius`
- Порождённые: `kotlin/models/api/{android,desktop}/models.api`

- [ ] 1. Падающий тест: запись модели содержит тень и скругление по умолчанию — `BANNER_EVENTS_WRITTEN_JSON`
  ```diff
  -    """"padding":{"all":"zero"},"appearance":{"plain":{"clip":false}},""" +
  +    """"padding":{"all":"zero"},""" +
  +    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":false}},""" +
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — падает на проверке: «Contents did not match exactly», в фактическом JSON `"appearance":{"plain":{"clip":false}}`
- [ ] 3. Минимальный код — `AppearancePlain.json`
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
- [ ] 4. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [ ] 5. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — `BUILD SUCCESSFUL`
- [ ] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `models.api`
- [ ] 8. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [ ] 9. Коммит — тест, контракт и эталоны вместе

### Задача 9: плагин рисует `zero` без стиля и привязок
- Изменить: `figma-plugin/src/render/core/corners.test.ts` — случаи `zero`
- Изменить: `figma-plugin/src/render/core/corners.ts` — `zero` числом 0
- Изменить: `figma-plugin/src/render/core/model.ts`, `appearance.ts`, `shown.test.ts` — обязательные поля
- Изменить: `docs/project/figma/render.md` — п. 6 и 7

- [ ] 1. Падающий тест: `zero` — число 0 без переменной. В `corners.test.ts` угол `bottomStart` прежнего теста становится `"m"`, в конец файла — два теста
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
- [ ] 2. Запустить `node --test figma-plugin/src/render/core/corners.test.ts` — `fail 2`: фактическое `'zero'`, ожидалось `{ custom: { value: 0 } }`
- [ ] 3. Минимальный код
  `corners.ts` — константа после `FULL_RADIUS`, тело `cornerRadii` и функция в конце файла:
  ```diff
   const FULL_RADIUS: Token = { custom: { value: 9999 } };
  +/** Прямой угол — число без переменной: скругления у него нет. */
  +const NO_RADIUS: Token = { custom: { value: 0 } };
  ```
  ```diff
       if (cornerRadius === "full") return sameCorners(FULL_RADIUS);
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
- [ ] 4. Запустить `npm --prefix figma-plugin test` — `pass 142`, `fail 0`
- [ ] 5. Изменить `docs/project/figma/render.md`, «Базовая модель»: п. 6 дополнить последним предложением «При `shadow: zero` стиля эффекта у слоя нет.»; п. 7 целиком:
  ```markdown
  7. **Скругление** задаётся четырьмя полями: `topStart` — `topLeftRadius`, `topEnd` — `topRightRadius`, `bottomStart` —
     `bottomLeftRadius`, `bottomEnd` — `bottomRightRadius`; `all` — одна величина во всех. Величина шкалы привязана к
     переменной `CornerRadius`, `custom` — число, `zero` — число 0 без переменной. `full` — число 9999 без переменной:
     Figma ограничивает радиус половиной меньшей стороны. Перед записью плагин снимает прежние привязки углов, в том
     числе у слоя наложения.
  ```
- [ ] 6. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] 7. Коммит — тест, код и `render.md` вместе

### Задача 10: чеклист принимает полное скругление без переменной
- Изменить: `figma-plugin/src/render/core/corners.test.ts` — случай `isFullRadius`
- Изменить: `figma-plugin/src/render/core/corners.ts` — `FULL_RADIUS` числом и функция `isFullRadius`
- Изменить: `figma-plugin/src/checklist.ts:7,259` — пропуск такого угла в `bound`
- Изменить: `docs/project/figma/documentation.md:165` — исключение в пункте 4
- Сам обход в `checklist.ts` тестом не покрыт: он работает с Figma API (TS-TEST-2). Условие вынесено в чистую функцию, обход проверяется в Figma.

- [ ] 1. Тест в `corners.test.ts`: импорт и новый случай в конце файла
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
- [ ] 2. Минимальный код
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
- [ ] 3. Запустить `npm --prefix figma-plugin test` — `pass 143`, `fail 0`
- [ ] 4. Изменить `docs/project/figma/documentation.md:165`, пункт 4: после «у текстов назначен стиль.» вставить «Полное скругление (`full`) — число без переменной, его пункт не проверяет.»
- [ ] 5. Запустить `npm --prefix figma-plugin run format`, `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] 6. Коммит — тест, код и `documentation.md` вместе

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `pytest` — `525 passed`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `npm --prefix figma-plugin run build` — «Done»
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: в `models.api` у `Appearance.Plain` поля `shadow` и `cornerRadius` идут до `clip`, то есть среди обязательных
- [ ] Крайние случаи обработаны: `zero` у всех углов и у части углов, тень `zero`

## PR 6: содержимое обрезается по умолчанию
**Объём:** `AppearancePlain.json`, README `Appearance`, `render.md`, данные спеки Kotlin, демонстрация и 7 элементов документации; 12 файлов

### Задача 11: `clip` по умолчанию `true`
- Изменить: `UiDesignJsonSpecData.kt` — ожидаемый JSON
- Изменить: `contracts/core/appearance/definitions/plain/AppearancePlain.json` — `default` у `clip`
- Изменить: `contracts/core/appearance/demos/plainFields.json` и `figma/documentation/elements/{valueRow,table,grid,section,page,example,exampleWide}.json` — `"clip": false`, чтобы тени и метки внутри не срезались
- Изменить: `contracts/core/appearance/docs/README.md`, `docs/project/figma/render.md`

- [ ] 1. Падающий тест: запись модели содержит `"clip":true` — `BANNER_EVENTS_WRITTEN_JSON`
  ```diff
  -    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":false}},""" +
  +    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":true}},""" +
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — падает на проверке: «Contents did not match exactly», в фактическом JSON `"clip":false`
- [ ] 3. Минимальный код — `AppearancePlain.json`, поле `clip`
  ```diff
  -      "default": false,
  +      "default": true,
  ```
- [ ] 4. Создать `<временная папка>/unclip.py`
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
- [ ] 5. Запустить — код выхода 0, в каждом из 8 файлов добавлено одно поле `"clip": false`
  ```sh
  python3 <временная папка>/unclip.py contracts/core/appearance/demos/plainFields.json figma/documentation/elements/valueRow.json figma/documentation/elements/table.json figma/documentation/elements/grid.json figma/documentation/elements/section.json figma/documentation/elements/page.json figma/documentation/elements/example.json figma/documentation/elements/exampleWide.json
  ```
- [ ] 6. Изменить `contracts/core/appearance/docs/README.md`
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
- [ ] 7. Изменить `docs/project/figma/render.md`, «Базовая модель», п. 6 целиком
  ```markdown
  6. Тень в Figma расходится с платформами в двух случаях. У компонента без фона Figma рисует тень от содержимого, а
     платформы — от формы компонента. `spread` у фрейма действует, только если у него есть фон и не выключен `clip` (по
     умолчанию включён). При `shadow: zero` стиля эффекта у слоя нет.
  ```
- [ ] 8. Запустить `python3 tools/sync.py` — код выхода 0, новых изменений нет
- [ ] 9. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] 10. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — `BUILD SUCCESSFUL`
- [ ] 11. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны не изменились
- [ ] 12. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [ ] 13. Коммит — тест, контракт, модели и документация вместе

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `pytest` — `525 passed`
- [ ] Запустить `ruff check` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `fail 0`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `npm --prefix figma-plugin run build` — «Done»
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: модель без `clip` записывается с `"clip":true`
- [ ] Крайние случаи обработаны: явные `"clip": true` в моделях не изменились
- [ ] Критерии цели из «Обзора»:
  - [ ] нижний лист описан `ContainerBottomSheetSample.json`; отрисовка — в «После завершения»
  - [ ] `shadow` и `cornerRadius` в Kotlin не nullable
  - [ ] `clip` по умолчанию `true`
  - [ ] старая запись и `full` внутри `corners` отклонены (задача 7, шаги 7 и 8)
  - [ ] все команды проекта зелёные
- [ ] Документация: README `Appearance`, `CornerRadius`, `Container`, `render.md`, `documentation.md` — обновлены в своих блоках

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
