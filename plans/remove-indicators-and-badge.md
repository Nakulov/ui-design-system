# Индикаторы, `Badge` и пресет `ImageIndicator` удалены

**Цель:** удалить из репозитория поле `indicators`, компонент `Badge`, пресет `ImageIndicator` и все упоминания о них, без обратной совместимости.
**Архитектура:** сначала от индикаторов и `Badge` освобождаются их пользователи (образцы, экран, пресеты), затем удаляется поле базовой модели, затем код плагина и проверок, затем примеры в правилах и тестах, последним — сам `Badge`. После каждого PR сборка и проверки зелёные.
**Стек:** JSON-контракты, Python (`tools/`, pytest, ruff), TypeScript (`figma-plugin/`, node --test, oxlint, oxfmt), Kotlin (генератор, эталоны ABI).

---

## Ограничения
- Не трогать: `contracts/foundation/border/` — там «индикаторы» означает толщину линии.
- Не трогать: поддержку пустого `"variants": []` в инструментах, схемах и генераторе Kotlin — это возможность формата, а не часть `Badge`.
- `SampleMin` и `SampleMax`, `.idea/jsonSchemas.xml` и эталоны ABI (`kotlin/*/api/`) меняют только команды `sync.py` и `updateKotlinAbi`, не руками.
- Нет обратной совместимости, переходного кода, новых сообщений плагина и новых тестов.
- `bundleFormat` в `spec-versions.json` не меняется.
- `fail_under = 95` в `.coveragerc` не снижается. До правок покрытие 95.18 % — запас мал: `pytest` упал по порогу — остановись и сообщи.
- Пункты 12–15 чеклиста `figma/releaseChecklist.json` сохраняют номера: ручные отметки привязаны к номеру (`figma-plugin/src/checklist.ts:304`), пропуск номера валидатор допускает (`tools/validation/check_releases.py`).
- В тестах, где `Badge` — имя вымышленного компонента, меняется только имя.
- JSON — канонический формат: отступ 2, каждое поле на своей строке, перевод строки в конце файла. Его проверяет `validate.py`.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: удаление индикаторов, `Badge` и пресета `ImageIndicator` из контрактов, образцов, инструментов, плагина, тестов Kotlin и документации.
- Какую проблему решает, что даёт: индикаторы проектируются заново; пока старые вшиты в базовую модель, новое решение пришлось бы подстраивать под них.
- Как встраивается: счётчики и метки, которые не были индикаторами, собираются из `Container` с `Text`.
- Критерии цели:
  - поиск `indicator`, `Badge`, «бейдж», «вырез» без учёта регистра пуст везде, кроме `plans/`;
  - «индикатор» находится только в `contracts/foundation/border/`;
  - проверки из `docs/project/README.md` зелёные, порог покрытия не снижен;
  - вручную в PluginTest: при первой сборке предупреждения только об удалённых вариантах `ImageIndicator`, повторная сборка того же набора — без предупреждений; аватар без точки, счётчик «3» круглый, метки `ContainerTagCloudSample` переносятся, страницы документации `Badge` нет.

## Контекст
- Задействованные файлы:
  - `contracts/core/component/Component.json:47` — поле `indicators`; `definitions/indicator/`, `demos/` — его типы и демонстрации;
  - `tools/generation/presets.py:105` — генератор `ImageIndicator`;
  - `figma-plugin/src/render/drawing/node.ts:88` — ветка индикаторов; `indicators.ts`, `cutout.ts`, `corners.ts` — их отрисовка;
  - `figma-plugin/src/render/components/image/image.ts:195` — `drawSource`, вторым пользователем был `Badge`;
  - `tools/validation/check_figma.py:213` — проверка «сэмпл с индикаторами»;
  - `screens/androidMessages.json` — индикатор (строка 224) и четыре `Badge` (447, 740, 1031, 1322).
- Паттерны: `Container` без `children` и `Container` с `Text` — обычные модели образцов; круглый счётчик даёт `width.min`, равный высоте.
- Зависимости: мастера `Badge` и `ImageIndicator` плагин удаляет сам при сборке (`figma-plugin/src/components.ts:98`, `presets.ts:101`), старая обёртка индикаторов заменяется при перерисовке (`drawing/body.ts:20`) — по журналу груминга.
- Проверено при плане: модель счётчика ниже проходит `validate_model.py`; на чистом `dev` `validate.py` — «Ошибок нет», `pytest` — 525 passed.

## Структура файлов

PR 1 — пользователи индикаторов и `Badge`:
- Изменить: `screens/androidMessages.json:224` — без индикатора, точки и галочки; два счётчика — `Container` с `Text`
- Изменить: `contracts/components/container/samples/ContainerTagCloudSample.json:39` — шесть меток — `Container` с `Text`
- Изменить: `figma/documentation/elements/example.json:5` — счётчик-пример — `Container` с `Text`
- Изменить: `figma/documentation/elements/exampleWide.json:43` — шесть меток — `Container` с `Text`
- Изменить: `contracts/components/image/docs/README.md:33` — без ссылок на удалённые образцы
- Изменить: `contracts/components/container/docs/README.md:17` — подпись образца меток
- Изменить: `assets/images/README.md:7` — где используется `avatar.jpg`
- Удалить: `contracts/components/image/samples/ImageAvatarOnlineSample.json`, `ImageAppIconSample.json`
- Изменить: `tools/generation/presets.py:11` — без генератора `ImageIndicator`
- Изменить: `figma-plugin/src/render/components/container/containerForm.test.ts:107` — имя пресета в примере
- Изменить: `docs/project/figma/presets.md:37`, `docs/project/architecture/bundle.md:44`, `docs/project/figma/update.md:109` — примеры пресета
- Удалить: `figma/presets/ImageIndicator.json`

PR 2 — базовая модель:
- Изменить: `contracts/core/component/Component.json:6` — статус и поле
- Изменить: `contracts/core/component/docs.json:13` — без секции `indicators`
- Изменить: `contracts/core/component/docs/README.md:9` — без индикаторов
- Изменить: `contracts/components/container/Container.json:36`, `contracts/components/image/Image.json:36` — статус `figma`
- Изменить: `docs/project/figma/manifest.md:117` — список полей базовой модели
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/ProductBanner.kt:7`, `components/pressable/PressableSpecData.kt:8`, `components/pressable/definitions/PressableStatesSpecData.kt:7` — без поля `indicators`
- Порождаются: семь `*SampleMax.json`, `.idea/jsonSchemas.xml`, `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`
- Удалить: `contracts/core/component/definitions/indicator/`, `contracts/core/component/demos/`

PR 3 — плагин и проверки:
- Изменить: `figma-plugin/src/render/drawing/node.ts:88` — без ветки индикаторов
- Изменить: `figma-plugin/src/render/core/model.ts:56` — без типов индикатора
- Изменить: `figma-plugin/src/render/components/image/imageForm.ts:3` — тип `Size` объявлен здесь
- Изменить: `figma-plugin/src/render/components/image/image.ts:7` — импорт `Size`
- Удалить: `figma-plugin/src/render/drawing/indicators.ts`, `cutout.ts`, `corners.ts`, `corners.test.ts`
- Изменить: `docs/project/figma/render.md:58`, `docs/project/architecture/figma-plugin.md:16`, `docs/project/figma/update.md:35` — без индикаторов
- Изменить: `tools/validation/check_figma.py:200`, `tests/test_check_figma.py:214` — без проверки индикаторов
- Изменить: `figma/releaseChecklist.json:101`, `docs/project/figma/checklist.md:34`, `docs/project/figma/figma-json.md:89` — без индикаторов

PR 4 — примеры в правилах и тестах:
- Изменить: `tests/conftest.py`, `test_collect.py`, `test_contracts.py`, `test_dangling.py`, `test_samples.py`, `test_check_readmes.py` — `Badge` → `Image`
- Изменить: `tests/test_check_samples.py`, `test_check_documentation.py`, `test_check_figma.py` — `Badge` → `Text`: `Image` там уже занят
- Изменить: `figma-plugin/src/sampleCards.test.ts` — `Badge` → `Image`
- Изменить: `tools/generation/samples.py:38` — пример в докстринге
- Изменить: `docs/project/contracts/layout.md:47`, `docs/project/figma/check.md:28`, `docs/project/architecture/bundle.md:14`, `docs/project/figma/manifest.md:11`, `schemas/docs.schema.json:68` — примеры на `Image`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SerializerEmitter.kt:71`, `linking/DeclarationLinker.kt:87` — комментарии

PR 5 — компонент `Badge`:
- Удалить: `contracts/components/badge/`, `figma-plugin/src/render/components/badge/`
- Изменить: `figma-plugin/src/render/index.ts:3` — реестр без `badge`
- Изменить: `figma-plugin/src/render/components/image/image.ts:1` — `drawSource` только для `Image`
- Изменить: `figma-plugin/src/render/components/textField/textField.ts:2` — номер пункта в ссылке
- Порождаются: `.idea/jsonSchemas.xml`, `kotlin/models/api/*/models.api`, `kotlin/renderers/api/*/renderers.api`
- Изменить: `docs/project/figma/render.md:16`, `mapping.md:277`, `figma-json.md:26`, `docs/project/contracts/format.md:443`, `model.md:80` — без `Badge`
- Изменить: `contracts/core/event/docs/README.md:13`, `contracts/core/layout/docs/README.md:29`, `contracts/core/padding/docs/README.md:7`, `contracts/foundation/typography/docs/README.md:8` — без бейджа

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — образцы `ImageAvatarOnlineSample` и `ImageAppIconSample` удаляются, `Badge` удаляется целиком.
- Решения:
  - счётчик — `Container` с `Text`, `width.min` равен высоте — один знак остаётся кругом, как у `Badge`;
  - точка «непрочитано» и галочка с экрана `androidMessages` убираются — в них нет текста, `Container` с `Text` их не заменяет (решение пользователя при плане, 2027-01-01, изменяет груминг: счётчиков на экране два, а не четыре);
  - `Component`, `Container` и `Image` получают `figma: notReleased` — удаление поля ломает контракт (`docs/project/figma/checklist.md`, «Сброс статуса»; решение пользователя при плане, 2027-01-01);
  - тип `Size` переезжает из `corners.ts` в `imageForm.ts` — других пользователей у него не остаётся;
  - `fixed()` в `presets.py` и `drawSource()` в `image.ts` теряют параметры, которые передавали только индикатор и `Badge` — иначе останется мёртвый код.
  - критерий «импорт без предупреждений» уточнён (ревью плана, 2027-01-01, изменяет груминг) — плагин предупреждает о каждом удалённом варианте пресета (`figma-plugin/src/components.ts:53`), поэтому без предупреждений проходит только повторная сборка;
  - проверка в Figma — в каждом PR, который меняет плагин, контракты, образцы или пресеты, до слияния — так требует `docs/project/figma/check.md`.
- Как вписывается в систему: контракты, набор плагина и модели Kotlin собираются теми же командами, формат набора прежний.
- Обратная совместимость: не нужна — решение груминга.
- Запасной: нет.
- Отклонено: оставить образцы без индикатора — без индикатора они не нужны; оставить `Badge` для меток и счётчиков в строке — он относится к индикаторам; заменить точку и галочку на `Container` без детей и `Image` — пользователь выбрал убрать их с экрана.

## Технические детали

Счётчик (`<значение>`: «3» и «99+») — запись в `children`, отступ по месту:

```json
{
  "Container": {
    "layout": {
      "width": {
        "sizing": "hug",
        "min": "xs"
      },
      "height": {
        "sizing": {
          "fixed": "xs"
        }
      },
      "position": "flow"
    },
    "padding": {
      "symmetric": {
        "horizontal": "xs",
        "vertical": "zero"
      }
    },
    "appearance": {
      "plain": {
        "background": {
          "solid": "error"
        },
        "cornerRadius": "full"
      }
    },
    "arrangement": {
      "horizontal": {
        "alignment": "center",
        "distribution": {
          "packed": {
            "gap": "zero",
            "position": "center"
          }
        }
      }
    },
    "children": [
      {
        "Text": {
          "layout": {
            "width": {
              "sizing": "hug"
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
            "plain": "<значение>"
          },
          "typography": "labelSmall",
          "color": {
            "solid": "onError"
          },
          "alignment": "center"
        }
      }
    ]
  }
}
```

Метка (`<значение>`: «Новинка», «Хит продаж», «Бесплатная доставка», «Скидка 20%», «Керамика», «Ручная работа») — без `min`: в метке всегда слово.

```json
{
  "Container": {
    "layout": {
      "width": {
        "sizing": "hug"
      },
      "height": {
        "sizing": {
          "fixed": "s"
        }
      },
      "position": "flow"
    },
    "padding": {
      "symmetric": {
        "horizontal": "s",
        "vertical": "zero"
      }
    },
    "appearance": {
      "plain": {
        "background": {
          "solid": "secondaryContainer"
        },
        "cornerRadius": "full"
      }
    },
    "arrangement": {
      "horizontal": {
        "alignment": "center",
        "distribution": {
          "packed": {
            "gap": "zero",
            "position": "center"
          }
        }
      }
    },
    "children": [
      {
        "Text": {
          "layout": {
            "width": {
              "sizing": "hug"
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
            "plain": "<значение>"
          },
          "typography": "labelMedium",
          "color": {
            "solid": "onSecondaryContainer"
          },
          "alignment": "center"
        }
      }
    ]
  }
}
```

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: образцы, экран и пресеты обходятся без индикаторов и `Badge`
  - [x] Задача 1: Счётчики и метки собраны из `Container` и `Text`
  - [x] Задача 2: Пресет `ImageIndicator` удалён
  - [x] Приёмка
- PR 2: у `Component` нет поля `indicators`
  - [x] Задача 3: Поле `indicators` удалено из базовой модели
  - [x] Приёмка
- PR 3: плагин и проверки не знают об индикаторах
  - [x] Задача 4: Плагин рисует без индикаторов
  - [x] Задача 5: Проверка и чеклист без индикаторов
  - [x] Приёмка
- PR 4: примеры в правилах и тестах называют остающиеся компоненты
  - [x] Задача 6: Тесты без имени `Badge`
  - [x] Задача 7: Правила, схема и комментарии без `Badge`
  - [x] Приёмка
- PR 5: компонент `Badge` удалён
  - [x] Задача 8: Контракт и отрисовщик `Badge` удалены
  - [x] Задача 9: Документация без `Badge`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- удаление страницы документации `Badge` в Figma

## PR 1: образцы, экран и пресеты обходятся без индикаторов и `Badge`
**Объём:** данные, README и генератор пресетов; ≈ 12 файлов, ещё 3 удаляются

### Задача 1: Счётчики и метки собраны из `Container` и `Text`
- Изменить: `screens/androidMessages.json:224` — индикатор, точка, галочка, два счётчика
- Изменить: `contracts/components/container/samples/ContainerTagCloudSample.json:39` — шесть меток
- Изменить: `figma/documentation/elements/example.json:5` — счётчик
- Изменить: `figma/documentation/elements/exampleWide.json:43` — шесть меток
- Изменить: `contracts/components/image/docs/README.md:33`, `contracts/components/container/docs/README.md:17`, `assets/images/README.md:7`
- Удалить: `contracts/components/image/samples/ImageAvatarOnlineSample.json`, `ImageAppIconSample.json`

Тест: не применим — данные и тексты без логики; их проверяет `validate.py`.

- [x] 1. `screens/androidMessages.json`, снизу вверх, чтобы номера строк не сдвигались:
  - строки 1321–1356 (`Badge` с «99+») — заменить записью «Счётчик» из «Технических деталей», `<значение>` = `99+`;
  - строки 1030–1063 (`Badge` с галочкой) — удалить вместе с запятой в конце строки 1029; последним ребёнком остаётся `Text`;
  - строки 739–766 (`Badge` без содержимого) — удалить вместе с запятой в конце строки 738; последним ребёнком остаётся `Text`;
  - запись `Badge` со значением «3» (начинается на строке 446, `Badge` — 447) — заменить записью «Счётчик», `<значение>` = `3`;
  - строки 224–257 (`"indicators": [ … ],` у аватара) — удалить; после `appearance` сразу идёт `source`.
- [x] 2. `ContainerTagCloudSample.json`, строки 39–254 — шесть записей `Badge` заменить шестью записями «Метка» в порядке: «Новинка», «Хит продаж», «Бесплатная доставка», «Скидка 20%», «Керамика», «Ручная работа».
- [x] 3. `exampleWide.json`, строки 43–258 — те же шесть записей «Метка» в том же порядке.
- [x] 4. `example.json`, строки 5–40 — значение `holes.preview.sample` заменить записью «Счётчик», `<значение>` = `99+`. `caption` и `model` не меняются.
- [x] 5. Запустить `git rm contracts/components/image/samples/ImageAvatarOnlineSample.json contracts/components/image/samples/ImageAppIconSample.json` — оба файла удалены.
- [x] 6. README:
  - `contracts/components/image/docs/README.md` — удалить строки 33–34 («Аватар „в сети“» и «Иконка приложения»);
  - `contracts/components/container/docs/README.md:17`:
    ```markdown
    - [Метки товара](../samples/ContainerTagCloudSample.json) — `Container` с `Text` на каждую метку, в строку с переносом.
    ```
  - `assets/images/README.md:7` — во втором столбце вместо `image/samples/ImageAvatarOnlineSample.json`:
    ```markdown
    | `avatar.jpg` | `screens/androidMessages.json` | [Unsplash](https://images.unsplash.com/photo-1494790108377-be9c29b29330), лицензия Unsplash |
    ```
- [x] 7. Запустить `python3 tools/sync.py` — код выхода 0, порождённые файлы не изменились.
- [x] 8. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны ABI не изменились.
- [x] 9. Запустить `python3 tools/validate.py` — `Ошибок нет`.
- [x] 10. Коммит.

### Задача 2: Пресет `ImageIndicator` удалён
- Изменить: `tools/generation/presets.py:11` — без генератора и его таблиц
- Удалить: `figma/presets/ImageIndicator.json`
- Изменить: `figma-plugin/src/render/components/container/containerForm.test.ts:107`
- Изменить: `docs/project/figma/presets.md:37`, `docs/project/architecture/bundle.md:44`, `docs/project/figma/update.md:109`

Тест: новых нет — удаление; описания оставшихся пресетов с генератором сверяет `validate.py`.

- [x] 1. `tools/generation/presets.py`:
  - удалить строки 11–41 (`AVATAR` … `CARRIER_PADDING`) и 52–162 (`indicator`, `remote`, `image_indicator`);
  - `fixed` — без параметра высоты и `hug`: их передавал только счётчик индикатора:
    ```python
    def fixed(side):  # noqa: ANN001, ANN201, D103
        return {
            "width": {"sizing": {"fixed": side}},
            "height": {"sizing": {"fixed": side}},
            "position": "flow",
        }
    ```
  - реестр генераторов:
    ```python
    GENERATORS = {"Button": button, "IconButton": icon_button}
    ```
- [x] 2. Запустить `git rm figma/presets/ImageIndicator.json` — файл удалён.
- [x] 3. Запустить `python3 tools/presets.py`, затем `git status --short figma/presets` — изменён только удалённый `ImageIndicator.json`: описания `Button` и `IconButton` прежние.
- [x] 4. `containerForm.test.ts:107`:
  ```ts
      assert.equal(inFlow(layoutOf({ preset: { ref: "figma/presets/IconButton", axes: {} } })), true);
  ```
- [x] 5. Документация:
  - `docs/project/figma/presets.md:37`:
    ```json
        "leading": ["components/image/Image", "figma/presets/IconButton"]
    ```
  - `docs/project/figma/presets.md`, «Правила пресета», п. 3 — целиком:
    ```markdown
    3. **Оси — только то, что меняет устройство слоёв самого пресета** (состав, места, расположение частей) **или его
       типовой набор умолчаний** — значения по умолчанию, которые меняются вместе. Например, ось `level` у `Button`:
       у уровней разные фон, обводка и цвет подписи. Свойства вложенных экземпляров (состояния, `content`,
       `source` и т. п.) осями не становятся: экземпляр пресета показывает их в панели свойств через выставленные
       вложенные экземпляры («Тело читаемо» ниже). Исключение — ось `state` у пресета с корнем `Pressable`
       ([Описание пресета](#описание-пресета), «Ось `state`»): от состояния зависит дерево слоёв.
    ```
  - `docs/project/architecture/bundle.md:44`:
    ```json
      "presets": { "figma/presets/IconButton": { "name": "IconButton", "root": "components/pressable/Pressable", "…": "…" } },
    ```
  - `docs/project/architecture/bundle.md:178` — `figma/presets/ImageIndicator` → `figma/presets/IconButton`;
  - `docs/project/figma/update.md:109` — `figma/presets/ImageIndicator` → `figma/presets/IconButton`.
- [x] 6. Запустить `ruff format` — код выхода 0.
- [x] 7. Запустить `ruff check` — `All checks passed!`; `pytest` — `525 passed`, порог покрытия пройден; `python3 tools/validate.py` — `Ошибок нет`.
- [x] 8. Запустить `npm --prefix figma-plugin run format`, затем `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin test` — код выхода 0, `ℹ fail 0`.
- [x] 9. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `525 passed`, порог покрытия пройден
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, набор собран
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `! git grep -n "ImageIndicator" -- ":!plans"` — ничего не найдено
- [x] Запустить `! git grep -n "Badge" -- screens figma contracts/components/container/samples/ContainerTagCloudSample.json` — ничего не найдено
- [x] Что даёт этот PR — проверено: на `Badge` и индикаторы не ссылаются экран, именованные образцы других компонентов, элементы документации и пресеты
- [x] Проверка в Figma до слияния, вместе с пользователем, по `docs/project/figma/check.md`; сценарий — в «Вручную» PR — ✋ вручную: не автоматизируется, проверяет человек:
  - собрать компоненты — Component Set `ImageIndicator` удалён, предупреждения только о его вариантах; собрать ещё раз — без предупреждений;
  - экран `androidMessages`: у аватара нет точки; «3» — круг, «99+» — таблетка; у второго и третьего чата справа от сообщения ничего нет;
  - страница `Samples`: шесть меток `ContainerTagCloudSample` переносятся на следующую строку;
  - документация: примеры в карточках рисуются, как раньше

## PR 2: у `Component` нет поля `indicators`
**Объём:** контракт, его документация, порождённые файлы, тесты Kotlin; ≈ 19 файлов, ещё 4 удаляются

### Задача 3: Поле `indicators` удалено из базовой модели
- Изменить: `contracts/core/component/Component.json:6`, `docs.json:13`, `docs/README.md:9`
- Изменить: `contracts/components/container/Container.json:36`, `contracts/components/image/Image.json:36`
- Изменить: `docs/project/figma/manifest.md:117`
- Изменить: `ProductBanner.kt:7`, `PressableSpecData.kt:8`, `PressableStatesSpecData.kt:7`
- Удалить: `contracts/core/component/definitions/indicator/`, `contracts/core/component/demos/`
- Порождаются: `*SampleMax.json`, `.idea/jsonSchemas.xml`, `kotlin/models/api/*/models.api`

Одна задача, а не несколько: модели Kotlin генерируются из контрактов, и без правки тестов Kotlin сборка между коммитами не проходит. Новых тестов нет — удаление.

- [x] 1. `Component.json`:
  - строка 6: `"figma": "notReleased",`
  - удалить объект поля `indicators` (строки 47–55); после `appearance` идёт `events`.
- [x] 2. `Container.json:36` и `Image.json:36`: `"figma": "notReleased",`
- [x] 3. Запустить `git rm -r contracts/core/component/definitions/indicator contracts/core/component/demos` — удалены `ComponentIndicator.json`, `ComponentIndicatorAnchor.json`, `indicatorAnchors.json`, `indicatorCutout.json`.
- [x] 4. `contracts/core/component/docs.json` — удалить секцию `indicators` (строки 13–29). Остаются `overview`, `properties`, `usage`, `platformSupport`.
- [x] 5. `contracts/core/component/docs/README.md` — целиком:
  ```markdown
  # Component

  Общая часть всех компонентов: поля, которые есть у каждого. Экран — дерево компонентов.

  ## Когда использовать

  Сам по себе `Component` в модели не встречается: на его месте всегда конкретный компонент, например `Text` или
  `Container`.

  ## Поведение

  ### Поле `id`

  Повторять `id` можно только в деревьях состояний одного `Pressable` или одного края `TextField`: там он означает один и
  тот же элемент.

  ## Почему так

  - **В модели только данные, без кода отрисовки.** Модели приходят и с сервера.
  - **Метка теста — отдельно от `id`.** `id` меняют ради событий или ключа в списке, и тест от этого не ломается. Метка
    может повторяться у строк одного списка, а `id` — уникальный ключ.
  ```
- [x] 6. `docs/project/figma/manifest.md`:
  - строка 117: `«Базовая модель: id, layout, padding, appearance (plain, control), events». Поля базовой модели`
  - строки 162–163:
    ```markdown
    Демонстрация — готовая модель компонента, которая показывает поведение сущности core: `hug` против `fill`, закрепление,
    вид состояний. Её рисует ядро отрисовки ([Отрисовка модели](render.md)), а не инстанс Figma-компонента.
    ```
- [x] 7. Тесты Kotlin в `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/` — удалить строки:
  - во всех трёх файлах — `import io.github.nakulov.uidesign.core.component.definitions.indicator.ComponentIndicator`;
  - `ProductBanner.kt` — `@SerialName("indicators")` и `override val indicators: List<ComponentIndicator>? = null,`;
  - `components/pressable/PressableSpecData.kt` — `override val indicators: List<ComponentIndicator>? = null` в `makeLeaf` и `indicators = null,` в `makePressable`;
  - `components/pressable/definitions/PressableStatesSpecData.kt` — `override val indicators: List<ComponentIndicator>? = null` в `makeLeaf` и в `makeOtherLeaf`.
- [x] 8. Запустить `python3 tools/sync.py`, затем `git status --short` — изменены семь `*SampleMax.json` (Badge, Container, Image, Pressable, ScrollList, Text, TextField) и `.idea/jsonSchemas.xml`.
- [x] 9. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены оба `kotlin/models/api/*/models.api`.
- [x] 10. Запустить `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 11. Коммит — контракт, порождённые файлы и тесты вместе.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `pytest` — `525 passed`, порог покрытия пройден
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `! git grep -n -i "indicator" -- contracts kotlin screens .idea ":!contracts/components/badge/docs"` — ничего не найдено; README `Badge` удаляется в PR 5
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, набор собран
- [x] Что даёт этот PR — проверено: модель с `indicators` больше не проходит контракт
- [x] Проверка в Figma до слияния, вместе с пользователем, по `docs/project/figma/check.md`; сценарий — в «Вручную» PR — ✋ вручную: не автоматизируется, проверяет человек:
  - собрать документацию — без предупреждений; на странице `Component` нет секции Indicators и поля `indicators` в таблице свойств;
  - страница `Samples`: образцы `SampleMax` рисуются без индикатора у угла

## PR 3: плагин и проверки не знают об индикаторах
**Объём:** отрисовка, проверка `figma.json`, чеклист и их документы; ≈ 12 файлов, ещё 4 удаляются

### Задача 4: Плагин рисует без индикаторов
- Изменить: `figma-plugin/src/render/drawing/node.ts:7,88`
- Изменить: `figma-plugin/src/render/core/model.ts:56`
- Изменить: `figma-plugin/src/render/components/image/imageForm.ts:3`, `image.ts:7`
- Удалить: `figma-plugin/src/render/drawing/indicators.ts`, `cutout.ts`, `corners.ts`, `corners.test.ts`
- Изменить: `docs/project/figma/render.md:58`, `docs/project/architecture/figma-plugin.md:16`, `docs/project/figma/update.md:35`

Тест: новых нет — удаление ветки, которой после PR 2 не соответствует ни одна модель; `corners.test.ts` удаляется вместе с `corners.ts`.

- [x] 1. `node.ts` — удалить строку 7 (`import { drawIndicated } from "./indicators.ts";`), конец `drawNode` после вычисления `at`:
  ```ts
      if (name === "preset") return drawPreset(data, spot, run, at);
      const node = registered(name, data, at, spot, run);
      if (node === undefined) return undefined;
      const drawn = await drawComponent(node, run);
      return drawn;
  }
  ```
- [x] 2. `model.ts` — удалить строки 56–62 (типы `Anchor` и `Indicator` с комментариями) и поле `indicators?: Indicator[];` у `Base`.
- [x] 3. `imageForm.ts` — вместо строки 3 (`import type { Size } …`):
  ```ts

  /** Размер слоя или картинки. */
  export type Size = { width: number; height: number };
  ```
  После шапки файла — одна пустая строка, затем `Size`, затем `Axes`.
- [x] 4. `image.ts` — удалить строку 7 (`import type { Size } from "../../drawing/corners.ts";`), импорт из `./imageForm.ts`:
  ```ts
  import {
      iconFit,
      imageTransform,
      isUnreachable,
      type Axes,
      type ImageAlignment,
      type ImageScale,
      type Size,
  } from "./imageForm.ts";
  ```
- [x] 5. Запустить `git rm figma-plugin/src/render/drawing/indicators.ts figma-plugin/src/render/drawing/cutout.ts figma-plugin/src/render/drawing/corners.ts figma-plugin/src/render/drawing/corners.test.ts` — четыре файла удалены.
- [x] 6. Документация:
  - `docs/project/figma/render.md:58` — убрать последнее предложение ячейки («У модели с индикаторами…»):
    ```markdown
    | `id` | `sharedPluginData`, пространство имён `uiContracts`, ключ `id`, и имя слоя `<Компонент> · <id>` (без `id` — `<Компонент>`), в том числе экземпляра. |
    ```
  - `render.md:65` — удалить строку таблицы `indicators`;
  - `render.md:85–116` — удалить раздел «Слои индикаторов» целиком; после п. 5 «Базовой модели» идёт «## Контейнер»;
  - `docs/project/architecture/figma-plugin.md:16` — «обход дерева, экземпляр или тело, индикаторы» → «обход дерева, экземпляр или тело»;
  - `docs/project/figma/update.md:35`:
    ```markdown
    ребёнка (`children[1]`) или часть тела (`text`, `icon`, `image`, `overlay`);
    ```
- [x] 7. Запустить `npm --prefix figma-plugin run format` — код выхода 0.
- [x] 8. Запустить `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin test`, `npm --prefix figma-plugin run build` — код выхода 0, `ℹ fail 0`.
- [x] 9. Коммит.

### Задача 5: Проверка и чеклист без индикаторов
- Изменить: `tools/validation/check_figma.py:200`, `tests/test_check_figma.py:214`
- Изменить: `figma/releaseChecklist.json:101`, `docs/project/figma/checklist.md:34`, `docs/project/figma/figma-json.md:89`

Тест: новых нет — проверка и её тест удаляются вместе: поле `indicators` в сэмпле теперь отклоняет сам контракт.

- [x] 1. `tests/test_check_figma.py` — удалить `test_sample_with_indicators` (строки 214–220) с пустыми строками после него.
- [x] 2. `check_figma.py`, `_sample_messages` — целиком; `_model` остаётся, его вызывают `_variant_value` и `_filled`:
  ```python
  def _sample_messages(component: _Component, reference: str, at: str) -> Iterator[str]:
      """Сэмпл — файл из samples/ этого компонента.

      Правило — docs/project/figma/figma-json.md, «Сэмплы».
      """
      folder = _samples_folder(component)
      if Path(reference).parent != folder:
          yield (
              f"{at}: «{reference}» — не сэмпл {component.contract.name}: "
              f"ожидается путь {folder.as_posix()}/<имя>.json (docs/project/figma/figma-json.md, «Сэмплы»)"
          )
      elif Path(reference) not in component.repo.files:
          yield f"{at}: нет сэмпла {reference}"
  ```
- [x] 3. `figma/releaseChecklist.json` — удалить пункт 11 (строки 101–108). Номера 12–15 не меняются.
- [x] 4. `docs/project/figma/checklist.md:34`:
  ```markdown
  - У `Container`, `Pressable` и `ScrollList` нет пунктов об экземплярах и панели свойств: они всегда рисуются фреймом, Figma-компонента у них нет.
  ```
- [x] 5. `docs/project/figma/figma-json.md:89–90` — вместо двух строк одна, нумерация списка прежняя:
  ```markdown
  1. Корень сэмпла — модель этого компонента.
  ```
- [x] 6. Запустить `ruff format` — код выхода 0.
- [x] 7. Запустить `ruff check` — `All checks passed!`; `pytest` — `524 passed`, порог покрытия пройден; `python3 tools/validate.py` — `Ошибок нет`.
- [x] 8. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `524 passed`, порог покрытия пройден
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `! git grep -n -i "indicator" -- ":!plans" ":!contracts/components/badge/docs"` — ничего не найдено; README `Badge` удаляется в PR 5
- [x] Запустить `! git grep -n -i "индикатор" -- ":!plans" ":!contracts/foundation/border"` — ничего не найдено
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, набор собран
- [x] Что даёт этот PR — проверено: об индикаторах упоминает только README `Badge`
- [x] Проверка в Figma до слияния, вместе с пользователем, по `docs/project/figma/check.md`; сценарий — в «Вручную» PR: — ✋ вручную: не автоматизируется, проверяет человек
  - собрать компоненты, образцы и экраны — без предупреждений; экран `androidMessages` и страница `Samples` выглядят, как после PR 2;
  - собрать документацию — в Release Checklist компонента нет пункта об индикаторах, ручные отметки пунктов 12–15 на месте

## PR 4: примеры в правилах и тестах называют остающиеся компоненты
**Объём:** тесты, правила, схема и комментарии; ≈ 18 файлов

### Задача 6: Тесты без имени `Badge`
- Изменить: `tests/conftest.py`, `tests/test_collect.py`, `tests/test_contracts.py`, `tests/test_dangling.py`, `tests/test_samples.py`, `tests/test_check_readmes.py`
- Изменить: `tests/test_check_samples.py`, `tests/test_check_documentation.py`, `tests/test_check_figma.py`
- Изменить: `figma-plugin/src/sampleCards.test.ts`
- Изменить: `tools/generation/samples.py:38`

Рефакторинг без изменения поведения: меняется только имя вымышленного компонента, проверки прежние.

- [x] 1. `conftest.py`, `test_collect.py`, `test_contracts.py`, `test_dangling.py`, `test_samples.py`, `test_check_readmes.py`, `sampleCards.test.ts` — в каждом файле три замены всех вхождений с учётом регистра: `Badge` → `Image`, `badge` → `image`, `BADGE` → `IMAGE`. Имени `Image` в этих файлах нет, длина слова та же, порядок `image` < `text` сохраняется. Тексты «Метка на углу», «Счётчик», «Метка» не меняются.
- [x] 2. `test_check_samples.py` — те же три замены на `Text`: `Badge` → `Text`, `badge` → `text`, `BADGE` → `TEXT` (`Image` и `IMAGE` в файле заняты). Функция становится `text_samples`, константа — `TEXT = Path("contracts/components/text")`.
- [x] 3. `test_check_documentation.py:155–156`:
  ```python
      assert manifest(IMAGE, usage, usage, name="Text") == [
          "$ref «Text»: ожидается «Image» — контракт рядом с манифестом",
  ```
- [x] 4. `test_check_figma.py`, `test_component_fields`:
  ```python
      assert component({"$ref": "Text", "iconSample": path("lost")}) == [
          f"{FIGMA}: $ref «Text», ожидается «Image»",
  ```
- [x] 5. `tools/generation/samples.py:38` — `{"min": "BadgeSampleMin.json"}` → `{"min": "ImageSampleMin.json"}`.
- [x] 6. Запустить `ruff format` и `npm --prefix figma-plugin run format` — код выхода 0.
- [x] 7. Запустить `ruff check` — `All checks passed!`; `pytest` — `524 passed`, порог покрытия пройден; `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin test` — код выхода 0, `ℹ fail 0`.
- [x] 8. Коммит.

### Задача 7: Правила, схема и комментарии без `Badge`
- Изменить: `docs/project/contracts/layout.md:47`, `docs/project/figma/check.md:28`, `docs/project/architecture/bundle.md:14`, `docs/project/figma/manifest.md:11`, `schemas/docs.schema.json:68`
- Изменить: `SerializerEmitter.kt:71`, `DeclarationLinker.kt:87`

Тест: не применим — тексты и комментарии.

- [x] 1. `docs/project/contracts/layout.md`:
  - строки 45–58:
    ````markdown
    ```text
    // Запрещено — README в корне, ссылка на образец от корня
    image/
      Image.json
      README.md          [Символ](samples/ImageIconSample.json)

    // Разрешено
    image/
      Image.json
      docs/
        README.md        [Символ](../samples/ImageIconSample.json)
      samples/
        ImageIconSample.json
    ```
    ````
  - строка 63: `contracts/components/badge/samples/BadgeCountSample.json` → `contracts/components/image/samples/ImageIconSample.json`;
  - строки 65–77:
    ````markdown
    ```text
    // Запрещено — имя повторяется в других сущностях, префикс — каталог
    image/samples/
      icon.json
      max.json
      imageIcon.json

    // Разрешено
    image/samples/
      ImageIconSample.json
      ImageSampleMin.json
      ImageSampleMax.json
    ```
    ````
  - строка 83: `badge/definitions/`, `spacing/definitions/` → `padding/definitions/`, `spacing/definitions/`.
- [x] 2. `docs/project/figma/check.md:28` — `BadgeCountSample` → `ImageIconSample`.
- [x] 3. `docs/project/architecture/bundle.md`:
  - строка 14: `components/badge/Badge` → `components/image/Image`; строка 15: `components/badge/definitions/BadgeContent` → `components/image/definitions/ImageSource`;
  - строки 20 и 96: `contracts/components/badge/samples/BadgeCountSample.json` → `contracts/components/image/samples/ImageIconSample.json`;
  - строки 30, 42 и 46:
    ```json
        "components/image/Image": { "name": "Image", "extends": "core/component/Component", "…": "…" }
      "samples": { "contracts/components/image/samples/ImageIconSample.json": { "owner": "components/image/Image", "model": { "Image": { "…": "…" } } } },
      "texts": { "components/image/Image": { "Когда использовать": "…", "Поведение": "…" } },
    ```
- [x] 4. `docs/project/figma/manifest.md`:
  - строки 11–23 примера:
    ```json
      "$ref": "Image",
      "sections": [
        { "id": "overview", "type": "overview", "examples": [ { "id": "main", "sample": "contracts/components/image/samples/ImageProductPhotoSample.json", "caption": "remote" } ] },
        { "id": "properties", "type": "properties", "title": "Properties" },
        {
          "id": "variants",
          "type": "variants",
          "title": "Variants",
          "examples": [
            { "id": "icon", "sample": "contracts/components/image/samples/ImageIconSample.json", "caption": "resource" },
            { "id": "productPhoto", "sample": "contracts/components/image/samples/ImageProductPhotoSample.json", "caption": "remote" }
          ]
        },
    ```
  - строка 142:
    ```json
    { "id": "icon", "sample": "contracts/components/image/samples/ImageIconSample.json", "caption": "resource" }
    ```
- [x] 5. `schemas/docs.schema.json:68` — в `description` путь `contracts/components/badge/samples/BadgeCountSample.json` → `contracts/components/image/samples/ImageIconSample.json`.
- [x] 6. Комментарии генератора Kotlin:
  - `SerializerEmitter.kt:71`:
    ```kotlin
            // Набор без вариантов — `emptyList()`: пустой `listOf(\n)` KotlinPoet печатает в две строки.
    ```
  - `DeclarationLinker.kt:87`:
    ```kotlin
        // У набора с вариантами — взаимодействие; у пустого — нет.
    ```
- [x] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, эталоны ABI не изменились.
- [x] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 9. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `524 passed`, порог покрытия пройден
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `! git grep -n -i "badge" -- tests tools schemas kotlin/generator figma-plugin/src/sampleCards.test.ts` — ничего не найдено
- [x] Что даёт этот PR — проверено: примеры в тестах и правилах указывают на файлы, которые остаются

## PR 5: компонент `Badge` удалён
**Объём:** контракт, отрисовщик, порождённые файлы, документация; ≈ 17 файлов, ещё 14 удаляются

### Задача 8: Контракт и отрисовщик `Badge` удалены
- Удалить: `contracts/components/badge/`, `figma-plugin/src/render/components/badge/`
- Изменить: `figma-plugin/src/render/index.ts:3,15`
- Изменить: `figma-plugin/src/render/components/image/image.ts:1`
- Порождаются: `.idea/jsonSchemas.xml`, `kotlin/models/api/*/models.api`, `kotlin/renderers/api/*/renderers.api`

Тест: новых нет — удаление; `badgeForm.test.ts` удаляется вместе с кодом.

- [x] 1. Запустить `git rm -r contracts/components/badge figma-plugin/src/render/components/badge` — оба каталога удалены.
- [x] 2. `figma-plugin/src/render/index.ts` — удалить `import { badge } from "./components/badge/badge.ts";`, реестр:
  ```ts
  const REGISTRY: readonly ComponentRenderer[] = [text, image, pressable, container, textField, scrollList];
  ```
- [x] 3. `image.ts` — источник рисует только `Image`, символ всегда вписывается в корень:
  - шапка файла:
    ```ts
    // Отрисовка `Image` (docs/project/figma/render.md, «Изображение»; docs/project/figma/mapping.md,
    // «Правила отображения», п. 12).
    ```
  - `export type ImageSource` → `type ImageSource`;
  - `drawSource` и его вызов:
    ```ts
    /** Источник в корне `root`: символ `resource`, вписанный в размер корня по `layout` (п. 2), или картинка `remote`. */
    async function drawSource(
        root: Box,
        source: ImageSource,
        layout: Layout,
        kept: Kept,
        ctx: RenderContext,
    ): Promise<void> {
        if ("resource" in source) await drawResource(root, source.resource, layout, kept, ctx);
        else await drawRemote(root, source.remote, layout, kept, ctx);
    }
    ```
    ```ts
            await drawSource(root, model.source, model.layout, kept, ctx);
    ```
  Параметр `fitTo` у `drawResource` остаётся необязательным: без него символ рисует `drawFailed`.
- [x] 4. Запустить `python3 tools/sync.py` — в `.idea/jsonSchemas.xml` нет трёх путей `badge`, образцы не изменились.
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, изменены четыре эталона ABI.
- [x] 6. Запустить `npm --prefix figma-plugin run format` — код выхода 0.
- [x] 7. Запустить `python3 tools/validate.py` — `Ошибок нет`; `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin test`, `npm --prefix figma-plugin run build` — код выхода 0, `ℹ fail 0`; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 8. Коммит.

### Задача 9: Документация без `Badge`
- Изменить: `docs/project/figma/render.md`, `mapping.md`, `figma-json.md`, `docs/project/contracts/format.md`, `model.md`
- Изменить: `figma-plugin/src/render/components/textField/textField.ts:2`
- Изменить: README `event`, `layout`, `padding`, `typography`

Тест: не применим — тексты и ссылка в комментарии.

- [x] 1. `docs/project/figma/render.md`:
  - «Общие правила», п. 1, `instance` — «(наложение у компонента без слоя наложения, картинка по адресу в `Badge`)» → «(наложение у компонента без слоя наложения)»;
  - «Сборка макетов в Figma» — «`Container`, `Text`, `Badge`» → «`Container`, `Text`, `Image`».
- [x] 2. `docs/project/figma/mapping.md`, «Правила отображения» — удалить п. 13 «Содержимое бейджа» (строки 277–284), п. 14 «Вложенный объект» становится п. 13.
- [x] 3. `figma-plugin/src/render/components/textField/textField.ts:2` — ссылка на тот же пункт:
  ```ts
  // «Правила отображения», п. 13).
  ```
- [x] 4. `docs/project/figma/figma-json.md`:
  - строки 26–39:
    ````markdown
    **Пример** — `image/figma.json`:

    ```json
    {
      "$ref": "Image",
      "variants": {
        "source": {
          "resource": "contracts/components/image/samples/ImageIconSample.json",
          "remote": "contracts/components/image/samples/ImageProductPhotoSample.json"
        }
      }
    }
    ```
    ````
  - «Сэмплы», вводный абзац — `contracts/components/badge/samples/BadgeCountSample.json` → `contracts/components/image/samples/ImageIconSample.json`;
  - «Сэмплы», п. 2 — «(например, `Badge.content`: пустая точка, текст, символ)» → «(например, `Image.source`: символ, картинка по адресу)»;
  - «Сэмплы», п. 4 — конец «`<имя> (<значения variant>)`, например `icon (image)`.» → «`<имя> (<значения variant>)`.»: пример был про `Badge`.
- [x] 5. `docs/project/contracts/format.md`:
  - строка 443 — убрать «(`Badge` без событий)»: «…элементов не принимает и в данных не указывается; у одиночного поля пустой список —»;
  - строка 677 — «Набор без вариантов — пустой `sealed interface <Компонент>Event : Event`.» вместо «Набор без вариантов (`Badge`) — пустой `sealed interface BadgeEvent : Event`.»
- [x] 6. `docs/project/contracts/model.md:80`:
  ```markdown
  `Text`, `Image` и `TextField` названы до этого правила, их не переименовываем.
  ```
- [x] 7. README сущностей:
  - `contracts/core/event/docs/README.md:13`:
    ```markdown
    Если у компонента нет нужного нажатия, он кладётся в `Pressable`.
    ```
  - `contracts/core/layout/docs/README.md:29`:
    ```markdown
    - **Нет общего размера по умолчанию.** Тексту нужна вся ширина, символу — ширина по содержимому.
    ```
  - `contracts/core/padding/docs/README.md:7` — «бейджа с текстом» → «метки с текстом»;
  - `contracts/foundation/typography/docs/README.md:8`:
    ```markdown
    Для любого текста в модели: содержимого `Text`, ввода и подсказки `TextField`.
    ```
- [x] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`; `npm --prefix figma-plugin run format:check` — код выхода 0.
- [x] 9. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, набор собран
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `524 passed`, порог покрытия пройден
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `! git grep -n -i -E "indicator|badge|бейдж|вырез" -- ":!plans"` — ничего не найдено
- [x] Запустить `! git grep -n -i "индикатор" -- ":!plans" ":!contracts/foundation/border"` — ничего не найдено
- [x] Проверка в Figma до слияния, вместе с пользователем, по `docs/project/figma/check.md`; сценарий — в «Вручную» PR: — ✋ вручную: не автоматизируется, проверяет человек
  - собрать все пять разделов — без предупреждений; Component Set `Badge` на странице `Components` удалён;
  - `Image` с символом и с картинкой рисуется, как раньше: символ вписан в размер;
  - экран `androidMessages` и метки `ContainerTagCloudSample` выглядят, как после PR 1
- [x] Критерии цели из «Обзора» — по пунктам; страница документации `Badge` удаляется после слияния — поиски и проверки выполнены; критерий о PluginTest — ✋ вручную: не автоматизируется, проверяет человек

## Открыто
- Нет.

## После завершения
- Ручная проверка: в PluginTest удалить страницу документации `Badge`, собрать документацию — страница не появляется снова, предупреждений нет. Остальные проверки в Figma — в приёмке PR 1, 2, 3 и 5.
- `Component`, `Container` и `Image` снова получают `figma: released` после чеклиста — отдельным решением пользователя.
- Связанные задачи, которых касается удаление: #304, #417, #439, #189, #190, #229, #174 — обновить их описания.
