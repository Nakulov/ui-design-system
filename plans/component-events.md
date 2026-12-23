# Компонент объявляет свои события

**Цель:** у каждого компонента — свой список событий в контракте и свой тип набора в Kotlin; событие не из списка
отклоняют валидатор деревьев, разбор JSON и компилятор; `TextField` объявляет, что его события возвращают.
**Архитектура:** список — `variants` уточнения `events` в `overrides`; `Event` становится открытым `oneOf`
(`"open": true`): генератор выпускает `interface Event` с интерфейсом на вариант, а у компонента — `sealed interface
<Компонент>Event : Event` и поле `Set<<Компонент>Event>?`. Результат события — `results` рядом с `variants`, по нему
генератор выпускает `<Компонент>Interaction`.
**Стек:** JSON-контракты и `schemas/contract.schema.json`; Python 3 (`tools/registry`, `tools/validation`,
`tools/generation`, pytest); Kotlin — генератор на KotlinPoet и модели KMP на kotlinx.serialization, тесты Kotest с
KotestKit.

---

## Ограничения
- Не трогать: `figma-plugin/` — другая зона; как плагин покажет пустой список событий `Badge` — «Открыто».
- Не трогать: запись JSON моделей — формат данных не меняется, меняются только контракты и типы в коде.
- Не трогать: поле `events` в `contracts/core/component/Component.json` и `contracts/core/event/definitions/EventData.json` —
  решения груминга: `Component.events` остаётся `Set<Event>?`, `EventData` — общие поля и класс `TextSpanText.click`.
- Свои настройки варианта открытого `oneOf` (порог `reachEnd`) — #414, не в этой задаче.
- Генераторов Swift и JS нет — меняется только генератор Kotlin.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: список событий компонента в контракте (`variants` уточнения `events`, пустой у `Badge`), открытый
  `oneOf` (`"open": true` в `Event.json`), наборы событий компонентов в Kotlin, набор события компонента продукта
  (`BannerEvent` с `Click` и своим `Swipe`), результат события (`results`) и `<Компонент>Interaction`.
- Какую проблему решает, что даёт: сейчас каждый компонент принимает любое событие (`Badge` — `click`, `Text` —
  `change`), и ни валидатор, ни Kotlin этого не ловят; что возвращает `TextField` с событием, в контрактах нет. #366
  получает готовые `<Компонент>Event` и `<Компонент>Interaction`.
- Как встраивается: контракт → `tools/registry` (`narrowed`) → валидатор деревьев и образцы; контракт → генератор →
  модели; продукт пишет свой набор по образцу сгенерированного.
- Критерии цели:
  - у семи компонентов список событий: `Container`, `Pressable`, `Text`, `Image` — `click`, `longPress`; `TextField` —
    `change`, `submit`, `focus`, `unfocus`; `ScrollList` — `reachEnd`; `Badge` — нет;
  - `validate.py` отклоняет событие не из списка компонента в дереве и события у `Badge`;
  - `validate.py` отклоняет поле открытого `oneOf` без уточнения, пустой `variants` у одиночного поля, `results` не из
    `variants` и у поля не открытого `oneOf`, открытый `oneOf` не с одним объектом элементов;
  - в Kotlin `Event` — интерфейс, у компонента — `<Компонент>Event`, `events: Set<<Компонент>Event>?`; `click` у
    `TextField` — ошибка разбора; `ContainerEvent.Click` — это `Event.Click`;
  - продукт пишет набор `BannerEvent` (`Click : Event.Click`, свой `Swipe`) — разбирается через `component<…>()`;
  - `TextField` возвращает `TextFieldValue` у четырёх событий: `TextFieldInteraction.Change(event, value)`;
  - JSON образцов и экранов не меняется, кроме `max.json` трёх компонентов (события из их списка).

## Контекст
- Задействованные файлы:
  - `contracts/core/event/Event.json`, `definitions/EventData.json`, `README.md` — контракт событий;
  - `contracts/components/*/<Имя>.json` — `overrides` компонентов (сейчас `layout` и `appearance`);
  - `docs/project/contracts/format.md` — «Структура контракта», «Компоненты и базовая модель» (`:405-482`),
    «Композиция типов» (`:516-588`), «Типы в коде» (`:591-628`);
  - `schemas/contract.schema.json` — корень (`:50-99`), блок `type == oneOf` (`:331-372`), `$defs/override` (`:634-672`);
  - `tools/registry/contracts.py:675-696` — `property_value_errors`: массив без проверки `variants`;
  - `tools/validation/check_contracts.py:335-368` — `_override_messages`, `_narrowed_variant_messages`;
  - `tools/generation/samples.py:67-70` — образец массива без `allowed`;
  - генератор: `reading/Constructs.kt`, `linking/{Declaration,ContractIndex,ContractGraph,FieldLinker,DeclarationLinker,Linker}.kt`,
    `emitting/{KotlinOutput,UnionEmitter,SerializerEmitter,SamplesSpecOutput,KotlinNames}.kt`;
  - модели: `runtime/json/{OneOfSerializer,OneOfVariant,UniqueVariantsSerializer}.kt`; тесты `desktopTest/.../{ProductBanner,UiDesignJsonSpec,UiDesignJsonSpecData}.kt`.
- Паттерны: сужение поля по `variants` — `FieldLinker.makeNarrowed` (`FieldLinker.kt:55-72`), проверка варианта —
  `variant_errors` (`contracts.py:233`); `sealed interface` и сериализатор oneOf — `UnionEmitter`, `SerializerEmitter`;
  абстрактные поля интерфейса — `FieldCode.getProperty(isAbstract = true)` (как `BaseEmitter`); тесты генератора —
  `withGivens` с `case(...)` и данными функциями `make…` в `<Имя>SpecData.kt`; тесты Python — `pytest.mark.parametrize`
  со списком сообщений.
- Зависимости: `SchemaCheck` сверяет разделы схемы с `Constructs.schema` — новое поле схемы без `Constructs`
  ломает `kotlin build` («генератор не знает …»); наследник `sealed` — только в его пакете, поэтому `Event` открытый.

## Структура файлов
Правило списка вариантов у массива — формат и проверки (PR 1):
- Изменить: `tools/registry/contracts.py:691-692` — элементы массива сверяются с `variants` уточнения
- Изменить: `tests/test_contracts.py` — случаи `variants` у массива в дереве
- Изменить: `tools/validation/check_contracts.py:359-368` — `variants` у массива, пустой только у массива; вход:
  `_field_target(registry, owner, prop) -> Contract | None`
- Изменить: `tests/test_check_contracts.py:230-261` — случаи уточнения массива и пустого `variants`
- Изменить: `schemas/contract.schema.json:647` — `variants` уточнения может быть пустым
- Изменить: `tests/test_load.py:253` — схема принимает пустой `variants`
- Изменить: `tools/generation/samples.py:67-70` — образец массива из `variants`, при `[]` поля нет
- Изменить: `tests/test_samples.py` — образец массива с `variants`
- Изменить: `docs/project/contracts/format.md:425-436` — `variants` у массива, пустой — только у массива
- Изменить: `.coveragerc:7` — порог покрытия по замеру, если вырос

Списки событий компонентов в контрактах (PR 2):
- Изменить: `tools/registry/contracts.py:208-213` — `takes_no_items`: массив с пустым `variants` уточнения
- Изменить: `tools/generation/samples.py:13,68` — пустой `variants` через `takes_no_items`
- Изменить: `tools/validation/check_samples.py:7,115` — проверка `max` пропускает массив без вариантов
- Изменить: `tests/test_check_samples.py` — `max` без массива с пустым `variants`
- Изменить: `docs/project/contracts/files.md:89` — правило `max.json`
- Изменить: `.coveragerc:8` — порог покрытия по замеру, если вырос
- Изменить: `contracts/components/{container,pressable,text,image,textField,scrollList,badge}/<Имя>.json` — уточнение `events`
- Изменить: `contracts/components/{badge,textField,scrollList}/samples/max.json` — порождены `sync.py`
- Изменить: `contracts/core/event/README.md:9-11,165-167` — набор событий задаёт контракт компонента
- Изменить: `contracts/components/textField/README.md:1546`, `contracts/components/pressable/README.md:741` — валидатор
  проверяет события

Генератор знает открытый `oneOf` (PR 3):
- Изменить: `docs/project/contracts/format.md` — поле `open`, правило 8 «Композиции типов», «Типы в коде»
- Изменить: `schemas/contract.schema.json` — поле `open` только у `oneOf`
- Изменить: `kotlin/generator/.../reading/Constructs.kt` — `OPEN` в `rootKeys`
- Изменить: `kotlin/generator/.../linking/Declaration.kt` — `OpenType`; `UnionType.parent`
- Создать: `kotlin/generator/.../emitting/OpenEmitter.kt` — `interface` открытого `oneOf`; вход: `getType(declaration: Declaration.OpenType): TypeSpec`
- Изменить: `kotlin/generator/.../emitting/UnionEmitter.kt` — набор наследует открытый `oneOf` и его варианты
- Изменить: `kotlin/generator/.../emitting/SerializerEmitter.kt` — сериализатор пустого набора
- Изменить: `kotlin/generator/.../emitting/KotlinOutput.kt:99-107` — вывод `OpenType`
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — открытый `oneOf`, набор, пустой набор
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt` — `findOpenItem`, `getSubsetName`
- Изменить: `kotlin/generator/.../linking/FieldLinker.kt:17-72` — поле открытого `oneOf` получает тип набора
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt` — `OpenType`, наборы реализации; вход: `findNarrowedTypes(source): List<Declaration>`
- Изменить: `kotlin/generator/.../linking/Linker.kt:31-34` — описания контракта и его наборы
- Изменить: `kotlin/generator/src/test/.../linking/LinkerSpec.kt`, `LinkerSpecData.kt` — случай открытого `oneOf`
- Изменить: `kotlin/generator/.../emitting/SamplesSpecOutput.kt:106-128` — образцы открытого `oneOf` не разбираются
- Изменить: `kotlin/generator/src/test/.../emitting/SamplesSpecOutputSpec.kt`, `SamplesSpecOutputSpecData.kt` — образец открытого `oneOf` пропущен

`Event` открытый — наборы событий компонентов в Kotlin (PR 4):
- Изменить: `contracts/core/event/Event.json` — `"open": true`
- Изменить: `contracts/core/event/README.md:122-151` — модель Kotlin и использование
- Изменить: `contracts/components/{badge,image,text,container}/README.md`, `textField/README.md:48` — тип `events`
- Изменить: `docs/project/contracts/format.md` — «Типы в коде»: наборы
- Изменить: `kotlin/models/src/desktopTest/.../UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt` — повтор, чужое событие, набор `Container`

Правила открытого `oneOf` в валидаторе и набор продукта (PR 5):
- Изменить: `tools/validation/check_contracts.py` — форма открытого `oneOf`, обязательное уточнение его поля
- Изменить: `tests/test_check_contracts.py` — случаи открытого `oneOf`
- Изменить: `docs/project/contracts/format.md` — поле открытого `oneOf` без уточнения — ошибка
- Изменить: `.coveragerc:7` — порог по замеру
- Создать: `kotlin/models/src/desktopTest/.../BannerEvent.kt` — набор событий компонента продукта
- Создать: `kotlin/models/src/desktopTest/.../BannerEventSerializer.kt` — его сериализатор на `OneOfSerializer`
- Изменить: `kotlin/models/src/desktopTest/.../ProductBanner.kt:35-36` — `events: Set<BannerEvent>?`
- Изменить: `kotlin/models/src/desktopTest/.../UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt` — набор продукта
  туда-обратно, повтор

Результат события и взаимодействие (PR 6):
- Изменить: `docs/project/contracts/format.md` — `results`, «Типы в коде»: `<Компонент>Interaction`
- Изменить: `schemas/contract.schema.json` — `results` в `$defs/override`
- Изменить: `kotlin/generator/.../reading/Constructs.kt` — `RESULTS` в `overrideKeys`
- Изменить: `tools/validation/check_contracts.py` — правила `results`
- Изменить: `tests/test_check_contracts.py` — случаи `results`
- Изменить: `.coveragerc:7` — порог по замеру
- Создать: `kotlin/models/src/commonMain/.../runtime/Interaction.kt` — общий интерфейс взаимодействия
- Изменить: `kotlin/generator/.../linking/Declaration.kt` — `InteractionType`
- Создать: `kotlin/generator/.../emitting/InteractionEmitter.kt` — `sealed interface <Компонент>Interaction`; вход: `getType(declaration: Declaration.InteractionType): TypeSpec`
- Изменить: `kotlin/generator/.../emitting/KotlinNames.kt` — `INTERACTION`
- Изменить: `kotlin/generator/.../emitting/KotlinOutput.kt` — вывод `InteractionType`
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — взаимодействие
- Изменить: `kotlin/generator/.../linking/ContractGraph.kt:70-80` — ссылки `results` достижимы
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt` — взаимодействие набора
- Изменить: `kotlin/generator/src/test/.../linking/LinkerSpec.kt`, `LinkerSpecData.kt` — взаимодействие с `value` и без
- Изменить: `contracts/components/textField/TextField.json` — `results` у `events`
- Изменить: `contracts/core/event/README.md:33-35` — что возвращают события `TextField`

`kotlin/generator/...` — `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator`; `src/test/...` —
`src/test/kotlin/io/github/nakulov/uidesign/generator`; `kotlin/models/src/desktopTest/...` —
`kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign`; `commonMain/...` —
`kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign`. Новые файлы — в существующих пакетах.

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — открытый `Event`, наборы компонентов `sealed`.
- Подход и архитектура: список событий — `variants` уточнения `events`, как у `appearance`; правило уточнения
  расширяется на массив элементов `enum`/`oneOf`. Открытый `oneOf` — интерфейс с общими полями объекта элементов
  (`payload`) и вложенным интерфейсом на вариант; набор реализации — `sealed`-наследник открытого `oneOf` в сущности
  компонента, его варианты реализуют интерфейсы вариантов. `results` — результат варианта набора; по нему —
  `<Компонент>Interaction`.
- Решения:
  - разбивка на 6 блоков PR (изменено при плане: груминг — один PR; деление PR 2 и PR 4 — по ревью плана) — правило
    и проверки раньше данных (PR 1, затем списки в контрактах — PR 2); генератор учится открытому `oneOf`, не меняя
    моделей (PR 3: без `"open": true` в `Event.json` вывод прежний); переключение `Event` — отдельно (PR 4); правила
    валидатора и набор продукта — PR 5, `results` — PR 6; каждый блок в лимите 20 файлов;
  - формат набора плагина (`bundleFormat`) не меняется: тип `Contract` в `figma-plugin/src/bundle.ts` принимает любые
    поля, `Override.variants` — массив (решение пользователя при плане);
  - `runtime.Interaction` ссылается на `core.event.Event`, а `Event` — на `runtime.Payload`: цикл пакетов против
    COM-PKG-3 банка; оставлен решением груминга (`Interaction` — в `runtime`, рядом с `Payload`) — отступление
    сообщить в итоге PR 6;
  - образцы `core/event/samples/*.json` `SamplesSpec` не разбирает: у открытого `Event` нет классов вариантов; их
    по-прежнему проверяет `validate.py` (решение пользователя при плане);
  - имя набора — `<Реализация><Открытый oneOf>` (`TextEvent`), взаимодействия — `<Реализация>Interaction`, поля —
    `event` и `value`, ключ контракта — `results`, общий интерфейс — `runtime.Interaction` (имена груминга
    подтверждены при плане);
  - генератор поддерживает открытый `oneOf` как тип элементов массива поля базовой модели — единственное
    использование (`Component.events`); одиночное поле с открытым `oneOf` — правило формата, генератор его не
    выпускает;
  - взаимодействие — одно на реализацию: второе поле открытого `oneOf` в `Component` потребует имени по полю;
  - «чужое событие не компилируется» — не автотест (тест, который не компилируется, сборку не проходит): ручная
    проверка в приёмке PR 4; разбор чужого события проверяет `UiDesignJsonSpec`; «вариант набора — вариант `Event`»
    закрепляет функция данных теста с типом результата `Event.Click`;
  - пустой набор (`Badge`) — пустой `sealed interface BadgeEvent : Event` и сериализатор с `emptyList()`;
  - проверка `max` пропускает массив с пустым `variants` уточнения (`Badge.events`): `"events": []` в `max.json`
    нарушает правило 5 «Записи значений», а модель Kotlin на `[]` бросает исключение (решение пользователя при
    выполнении PR 2, задача 4).
- Как вписывается в систему: JSON → `BaseSerializer` → сериализатор компонента →
  `UniqueVariantsSerializer(<Компонент>EventSerializer)`; запись прежняя; продукт регистрирует только
  `component<Banner>()`, сериализатор набора указан у поля.
- Обратная совместимость: JSON — нужна и сохраняется; Kotlin — не нужна: `Event.Click(payload)` в коде приложений
  становится `TextEvent.Click(payload)`, модели не выпущены (Android `notReleased`).
- Отклонено: закрытый `Event` — продукт не добавит свой триггер; триггер — поле компонента (`click`, `change`) — поля
  разрастаются с каждым триггером; без уточнения — `Set<Event>` — забытый список молча принимает чужие триггеры;
  `Set<Nothing>?` у `Badge` — особый случай, тип поля меняется с первым событием; отдельное поле `events` контракта —
  второй способ уточнять поле базовой модели; элемент `variants` объектом с `result` — две формы в одном списке
  (все — из груминга).

## Технические детали
- Структуры данных и изменения:
  - `Declaration.OpenType(name, variants: List<String>, fields: List<Field>)` — открытый `oneOf`;
  - `Declaration.UnionType(…, parent: Name? = null)` — `parent` у набора открытого `oneOf`;
  - `Declaration.InteractionType(name, variants: List<Variant.Data>)` — поля варианта: `event` (класс варианта набора,
    `override`) и `value` (по `results`, если есть);
  - Python: `prop["variants"]` у массива (после `narrowed`) — варианты элементов.
- Параметры и форматы:
  - `"open": true` — корень контракта `oneOf`; все элементы `{ "$ref": "<один объект>", "name": … }`;
  - `{ "name": "events", "variants": ["change", …], "results": { "change": { "$ref": "TextFieldValue" } } }`;
    `results` требует `variants`, значение — как `items` массива (`$ref` или `type`);
  - сообщения `validate.py`: `<путь>[i]: «<имя>» вне variants (<список>)`; `overrides «<поле>»: пустой variants только у
    массива (…)`; `overrides: поле «<поле>» не уточнено — перечисли варианты <oneOf> или [] (…)`; `открытый oneOf:
    элементы ссылаются на один объект, без type и inline (…)`; `overrides «<поле>»: results «<ключ>» — не из variants
    (…)`; `overrides «<поле>»: results только у поля открытого oneOf (…)`;
  - ошибки разбора: `components/textField/TextFieldEvent: незнакомый вариант «click»`,
    `components/container/ContainerEvent: варианты повторяются — Click`.
- Поток обработки: генератор — `FieldLinker.makeNarrowed` заменяет тип элементов поля открытого `oneOf` на набор,
  `DeclarationLinker.findNarrowedTypes` выпускает набор (и в PR 6 — взаимодействие) рядом с реализацией,
  `KotlinOutput` — `OpenEmitter`, `UnionEmitter` с `parent`, `InteractionEmitter`.
- Ожидаемые тексты KotlinPoet написаны по образцу соседних (`MARK_TEXT`, `SPACING_TEXT`, `FEED_TEXT`): если тест
  падает только на пробелах или переносе строки (несколько суперинтерфейсов, пустой интерфейс), ожидаемый текст
  выравнивается по фактическому выводу — смысл кода не меняется; падение по содержанию — разбор до кода.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: уточнение ограничивает варианты элементов массива
  - [x] Задача 1: Валидатор деревьев сверяет элементы массива с `variants`
  - [x] Задача 2: Уточнение массива и пустой `variants` в правилах контракта
  - [x] Задача 3: Образец массива — из `variants`
  - [x] Приёмка
- PR 2: события компонента — списком в его контракте
  - [x] ➕ Задача 4: Проверка `max` пропускает массив без вариантов
  - [x] Задача 5: Списки событий семи компонентов
  - [x] Приёмка
- PR 3: генератор выпускает открытый `oneOf` и наборы реализаций
  - [x] Задача 6: Поле `open` в формате и схеме
  - [x] Задача 7: Вывод открытого `oneOf` и наборов
  - [x] Задача 8: Связывание открытого `oneOf` и наборов реализаций
  - [x] Задача 9: Образцы открытого `oneOf` вне `SamplesSpec`
  - [x] Приёмка
- PR 4: у компонента в Kotlin — свой тип набора событий
  - [x] Задача 10: `Event` — открытый
  - [x] Приёмка
- PR 5: правила открытого `oneOf` соблюдают контракты и продукт
  - [x] Задача 11: Правила открытого `oneOf` в валидаторе
  - [x] Задача 12: Набор событий компонента продукта
  - [x] Приёмка
- PR 6: событие возвращает результат взаимодействием
  - [x] Задача 13: `results` в формате, схеме и валидаторе
  - [x] Задача 14: Вывод взаимодействия
  - [x] Задача 15: Связывание взаимодействия
  - [x] Задача 16: Результаты событий `TextField`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Ручная проверка в Figma: после `bundle.py` открыть документацию компонента `Badge` в плагине — строка «Базовая модель»
  показывает `events ()`; решить по «Открыто».
- #366: события в реализации — `<Компонент>Event` и `<Компонент>Interaction` (комментарий в #366 уже есть).

## PR 1: уточнение ограничивает варианты элементов массива
**Объём:** `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/generation/samples.py` и их
тесты — проверка и образец массива по `variants`; `schemas/contract.schema.json` — пустой `variants`; `format.md` —
правило; `.coveragerc`; ≈ 9 файлов. Контракты не меняются: уточнений массивов в них пока нет.

### Задача 1: Валидатор деревьев сверяет элементы массива с `variants`
- Изменить: `tools/registry/contracts.py:691-692` — проверка варианта элемента
- Изменить: `tests/test_contracts.py` — случаи после `test_overrides_narrow_base_fields` (`:239-244`)

- [x] 1. Падающий тест: элемент массива не из `variants` уточнения — ошибка с индексом; пустой `variants` — любой
  элемент ошибка, без поля — ошибок нет. В `tests/test_contracts.py` после `test_overrides_narrow_base_fields`:
  ```python
  MARKS_BASE = {
      "name": "Component",
      "type": "base",
      "properties": [{"name": "marks", "type": "array", "items": {"$ref": "Look"}, "required": False}],
  }
  MARKS_LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}


  def marked(variants: list[str]) -> Registry:
      folder = ROOT / "contracts/core/component"
      badge = {
          "name": "Badge",
          "type": "object",
          "extends": "core/component/Component",
          "overrides": [{"name": "marks", "variants": variants}],
      }
      return Registry(
          [
              Contract(folder / "Component.json", MARKS_BASE),
              Contract(folder / "definitions/Look.json", MARKS_LOOK),
              Contract(ROOT / "contracts/components/badge/Badge.json", badge),
          ]
      )


  @pytest.mark.parametrize(
      ("variants", "value", "messages"),
      [
          (["plain"], {"marks": ["plain"]}, []),
          (["plain"], {"marks": ["control"]}, ["badge.marks[0]: «control» вне variants (plain)"]),
          ([], {"marks": ["plain"]}, ["badge.marks[0]: «plain» вне variants ()"]),
          ([], {}, []),
      ],
  )
  def test_overrides_narrow_array_items(variants: list[str], value: dict, messages: list[str]) -> None:
      registry = marked(variants)

      assert list(registry.value_errors(value, registry.by_id["components/badge/Badge"], "badge")) == messages
  ```
- [x] 2. Запустить `pytest tests/test_contracts.py --no-cov` — падает: `assert [] == ['badge.marks[0]: «control» вне variants (plain)']`
  (и тот же вид у случая `[]` с `plain`).
- [x] 3. Минимальный код: в `property_value_errors` (`contracts.py:691-692`) цикл по элементам (строки `kind` выше
  не трогать) —
  ```python
          for i, item in enumerate(value):
              errors = list(self.value_errors(item, kind, f"{at}[{i}]"))
              yield from errors
              if not errors and "variants" in prop:
                  yield from variant_errors(item, prop["variants"], f"{at}[{i}]")
  ```
  Docstring `variant_errors` (`:233-245`): в `Args` строку `value:` дополнить — «…; у массива — его элемент».
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_contracts.py --no-cov` — зелёный.
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest` — зелёный (`ruff check` сообщает `C901` у
  `property_value_errors` — вынести цикл по элементам в метод `item_errors(self, prop, kind, value, at)` с тем же
  телом; правило в `noqa` не добавлять, PY-LINT-7).
- [x] 6. Коммит «Валидатор деревьев сверяет элементы массива с variants уточнения».

### Задача 2: Уточнение массива и пустой `variants` в правилах контракта
- Изменить: `tools/validation/check_contracts.py:359-368` — `_narrowed_variant_messages` по полю или элементам; новая `_field_target`
- Изменить: `tests/test_check_contracts.py:230-261` — случаи `test_overrides`
- Изменить: `schemas/contract.schema.json:644-652` — без `minItems` у `variants`
- Изменить: `tests/test_load.py:253` — случай `test_overrides_checked_by_schema` с пустым `variants`
- Изменить: `docs/project/contracts/format.md:425-436` — правило

- [x] 1. Падающий тест: в `test_overrides` (`tests/test_check_contracts.py`) в `extra` (`:258`) добавить поле-массив
  ```python
      extra = [
          prop("id", required=False, type="string"),
          prop("gap", required=True, type="integer", min=1),
          prop("marks", required=False, type="array", items={"$ref": "core/appearance/Appearance"}),
      ]
  ```
  и в `parametrize` (`:232-254`) — случаи
  ```python
          ([*appearance("plain"), {"name": "marks", "variants": ["plain"]}], []),
          ([*appearance("plain"), {"name": "marks", "variants": []}], []),
          (
              [*appearance("plain"), {"name": "marks", "variants": ["glass"]}],
              ["overrides «marks»: «glass» — не вариант Appearance"],
          ),
          (
              [{"name": "appearance", "variants": []}],
              [
                  f"overrides «appearance»: пустой variants только у массива {COMPONENTS}",
                  "при варианте selectable нужно обязательное свойство selected типа boolean",
              ],
          ),
  ```
  Второе сообщение последнего случая — прежнее правило: пустой `variants` у `appearance` `_appearance_variants`
  (`:371-375`) читает как «все варианты».
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает: у `marks` — `['overrides «marks»: variants
  только у поля типа enum или oneOf (…)']` вместо `[]`; у пустого `appearance` нет сообщения о пустом `variants`.
- [x] 3. Минимальный код: в `check_contracts.py` заменить `_narrowed_variant_messages` (`:359-368`) и добавить
  `_field_target` после неё:
  ```python
  def _narrowed_variant_messages(registry: Registry, base: Contract, prop: dict[str, Json], where: str) -> Iterator[str]:
      """`variants` — у поля `enum` или `oneOf` либо массива их элементов, из вариантов типа; пустой — у массива."""
      target = _field_target(registry, base, prop)
      if target is None or target.type not in ("enum", "oneOf"):
          yield f"overrides «{prop['name']}»: variants только у поля типа enum или oneOf {where}"
          return
      if not prop["variants"] and prop.get("type") != "array":
          yield f"overrides «{prop['name']}»: пустой variants только у массива {where}"
      known = {variant.name for variant in registry.variants(target)}
      for name in prop["variants"]:
          if name not in known:
              yield f"overrides «{prop['name']}»: «{name}» — не вариант {target.name}"


  def _field_target(registry: Registry, owner: Contract, prop: dict[str, Json]) -> Contract | None:
      """Контракт поля, у массива — его элементов (docs/project/contracts/format.md, «Массивы»)."""
      ref = prop["items"].get("$ref") if prop.get("type") == "array" else prop.get("$ref")
      return registry.resolve(owner, ref)
  ```
  В схеме (`schemas/contract.schema.json:644-652`) у `$defs/override/properties/variants` удалить `"minItems": 1,` и
  заменить `description`:
  ```json
          "description": "Варианты enum или oneOf, которые поле или элементы массива принимают в этом компоненте; что это варианты типа поля и что пустой список — только у массива, проверяет tools/validate.py.",
  ```
  `format.md`, «Компоненты и базовая модель», правило 5: строка таблицы `variants` (`:425`) — было
  `Варианты `enum` или `oneOf`, которые поле принимает в этом компоненте: непустой, без повторов.` → стало
  `Варианты `enum` или `oneOf`, которые поле или элементы массива принимают в этом компоненте, без повторов.`
  (ширину колонок таблицы выровнять). После абзаца «`name` обязательно…» (`:428-430`) — новый абзац:
  ```markdown
     У поля-массива `variants` перечисляют варианты элементов: элементы в данных компонента — только из них (`events`
     у `TextField` — `change`, `submit`, `focus`, `unfocus`). Пустой `variants` — только у массива: поле в компоненте
     элементов не принимает и в данных не указывается (`Badge` без событий); у одиночного поля пустой список —
     ошибка `validate.py`.
  ```
  В абзаце «Без уточнения…» (`:432`): «Если вариант в `variants` один» → «Если у одиночного поля вариант в `variants`
  один».
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_check_contracts.py --no-cov` — зелёный.
- [x] 5. В `test_overrides_checked_by_schema` (`tests/test_load.py:253`) — схема больше не отвергает пустой `variants`,
  запрет у одиночного поля проверяет `validate.py` (шаг 1): было
  ```python
          ({"name": "gap", "variants": []}, EXTENDS, ["overrides/0/variants: [] should be non-empty"]),
  ```
  → стало
  ```python
          ({"name": "gap", "variants": []}, EXTENDS, []),
  ```
- [x] 6. Запустить `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — зелёный, код выхода 0.
- [x] 7. Коммит «Уточнение overrides принимает массив и пустой variants у массива».

### Задача 3: Образец массива — из `variants`
- Изменить: `tools/generation/samples.py:67-70` — `allowed` у массива, пустой — без поля
- Изменить: `tests/test_samples.py` — после `test_overrides_in_component_sample` (`:50-55`)
- Изменить: `.coveragerc:7` — порог по замеру

- [x] 1. Падающий тест: в `tests/test_samples.py` после `test_overrides_in_component_sample`:
  ```python
  SHAPES = {
      "name": "Component",
      "type": "base",
      "properties": [{"name": "marks", "type": "array", "items": {"$ref": "Shape"}, "required": False}],
  }
  SHAPE = {
      "name": "Shape",
      "type": "oneOf",
      "oneOf": [{"name": "round", "type": "integer"}, {"name": "square", "type": "integer"}],
  }


  @pytest.mark.parametrize(("variants", "expected"), [(["square"], {"marks": [{"square": 1}]}), ([], {})])
  def test_array_variants_in_component_sample(variants: list[str], expected: dict) -> None:
      folder = ROOT / "contracts/core/component"
      badge = {
          "name": "Badge",
          "type": "object",
          "extends": "core/component/Component",
          "overrides": [{"name": "marks", "variants": variants}],
      }
      registry = Registry(
          [
              Contract(folder / "Component.json", SHAPES),
              Contract(folder / "definitions/Shape.json", SHAPE),
              Contract(ROOT / "contracts/components/badge/Badge.json", badge),
          ]
      )

      assert generate(registry, registry.by_id["components/badge/Badge"], "max") == {"Badge": expected}
  ```
  Импорт `pytest`, `ROOT`, `Contract`, `Registry` — добавить к импортам файла, если какого-то нет.
- [x] 2. Запустить `pytest tests/test_samples.py --no-cov` — падает: `{'Badge': {'marks': [{'round': 1}]}} == {'Badge':
  {'marks': [{'square': 1}]}}` и `{'Badge': {'marks': [{'round': 1}]}} == {'Badge': {}}`.
- [x] 3. Минимальный код: ветка массива в `samples.py:67-70` —
  ```python
                  elif prop.get("type") == "array":
                      if prop.get("variants") == []:
                          # Уточнение без вариантов: элементов нет, а пустой массив не используется
                          # (docs/project/contracts/format.md, «Запись значений», правило 5).
                          continue
                      items = prop["items"]
                      item = registry.resolve(owner, items["$ref"]) if "$ref" in items else items["type"]
                      result[prop["name"]] = [value(item, prop["name"], allowed=prop.get("variants"))]
  ```
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_samples.py --no-cov` — зелёный.
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest` — зелёный (`ruff check` сообщает у `value` правило
  сложности — вынести ветку массива во вложенную функцию `array_value(owner, prop)` с тем же телом, возврат `None` при
  `variants == []` и проверка `is not None` перед записью в `result`; `noqa` не пополнять, PY-LINT-7). По строке
  `TOTAL … N%` вывода `pytest`: если N (округлённое вниз) больше `fail_under = 94` в `.coveragerc` — поставить
  `fail_under = N`.
- [x] 6. Коммит «Образец массива берёт варианты из уточнения».

### Приёмка
- [x] Запустить `ruff format --check` — код выхода 0
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `pytest` — код выхода 0
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: тесты задач 1–3 — элемент массива вне `variants` отклонён, образец берёт вариант
  из `variants`
- [x] Крайние случаи обработаны: пустой `variants` у массива — без ошибок и без поля в образце; у одиночного поля —
  ошибка
- [x] Документация: `format.md` — обновлён в задаче 2

## PR 2: события компонента — списком в его контракте
**Объём:** `tools/registry/contracts.py`, `tools/generation/samples.py`, `tools/validation/check_samples.py` и его тест —
проверка `max` пропускает массив без вариантов; `files.md` — правило; `.coveragerc`; семь контрактов компонентов и три
`max.json` — списки событий; README события, `TextField` и `Pressable` — валидатор проверяет события; ≈ 19 файлов.
Kotlin не меняется: генератор у массива тип не сужает (`FieldLinker.kt:60`), `SamplesSpec` только разбирает и
записывает образцы — набор свойств `max` не проверяет.

### Задача 4: Проверка `max` пропускает массив без вариантов
- Изменить: `tools/registry/contracts.py:208-213` — новая `takes_no_items` после `has_default`
- Изменить: `tools/generation/samples.py:13,68` — пустой `variants` массива через `takes_no_items`
- Изменить: `tools/validation/check_samples.py:7,115` — в `missing` нет поля, которое не принимает элементов
- Изменить: `tests/test_check_samples.py` — после `test_generated_samples_stale`
- Изменить: `docs/project/contracts/files.md:89` — строка `max.json`
- Изменить: `.coveragerc:8` — порог по замеру

Задача — первым коммитом PR 2: `Badge` из задачи 5 (`variants: []`) без неё не проходит `validate.py` — `max.json:
модель.Badge: в max все свойства, нет: events`. `"events": []` в `max.json` не пишем: пустой массив не используется
(`format.md`, «Запись значений», правило 5), а модель Kotlin на `[]` бросает исключение (`require`, `RequireCode.kt:67`).
Решение пользователя: проверка `max` пропускает поле-массив с пустым `variants` уточнения — элементов у него нет.

- [x] 1. Падающий тест: в `tests/test_check_samples.py` после `test_generated_samples_stale`:
  ```python
  def test_max_without_array_of_empty_variants() -> None:
      folder = Path("contracts/components/badge")
      base = Contract(
          ROOT / "contracts/core/component/Component.json",
          {
              "name": "Component",
              "type": "base",
              "properties": [
                  {"name": "id", "type": "string", "required": True},
                  {"name": "marks", "type": "array", "items": {"$ref": "Look"}, "required": False},
              ],
          },
      )
      look = Contract(
          ROOT / "contracts/core/component/definitions/Look.json",
          {"name": "Look", "type": "enum", "values": [{"name": "plain"}]},
      )
      badge = Contract(
          ROOT / folder / "Badge.json",
          {
              "name": "Badge",
              "type": "object",
              "extends": "core/component/Component",
              "overrides": [{"name": "marks", "variants": []}],
          },
      )
      json = {folder / f"samples/{name}.json": {"Badge": {"id": "id"}} for name in ("min", "max")}
      repo = Repo(files=frozenset(json), registry=Registry([base, look, badge]), json=json)

      assert [str(problem) for problem in check_samples(repo)] == []
  ```
  `min` и `max` совпадают с генератором: `max` без `marks` (задача 3), поэтому сообщение «образец устарел» не
  появляется — тест ловит только проверку набора свойств.
- [x] 2. Запустить `pytest tests/test_check_samples.py --no-cov` — падает: `assert
  ['contracts/components/badge/samples/max.json: модель.Badge: в max все свойства, нет: marks'] == []`.
- [x] 3. Минимальный код. Пустой `variants` массива сейчас узнаёт только генератор образцов (`samples.py:68`, задача 3);
  правило выносится в `registry`, и генератор и проверка вызывают одну функцию. В `tools/registry/contracts.py` после
  `has_default` (`:208-213`):
  ```python
  def takes_no_items(prop: dict[str, Any]) -> bool:
      """Поле-массив, которому уточнение компонента не оставило вариантов: в данных его нет.

      Пустой массив не используется (docs/project/contracts/format.md, «Запись значений», правило 5; «Компоненты и
      базовая модель»).

      Args:
          prop: Свойство после `narrowed`.

      Returns:
          True, если у массива `variants` уточнения пустой.
      """
      return prop.get("type") == "array" and prop.get("variants") == []
  ```
  `tools/generation/samples.py`: импорт (`:13`) — `from registry.contracts import NAMED, has_default, takes_no_items`;
  условие (`:68`) — было `if prop.get("variants") == []:` → стало `if takes_no_items(prop):` (комментарий и `continue`
  под ним — прежние).
  `tools/validation/check_samples.py`: импорт (`:7`) — добавить `takes_no_items` после `has_default`; строка `missing`
  (`:115`) —
  ```python
          missing = [p["name"] for p in properties if p["name"] not in node and not takes_no_items(p)]
  ```
  `docs/project/contracts/files.md`, «Образцы», строка таблицы `max.json` (`:89`) — было «Во всех объектах значения все
  свойства.» → стало «Во всех объектах значения все свойства, кроме массива с пустым `variants` уточнения (пункт 4).»
  (ширину колонок таблицы выровнять). Пункт 4 уже говорит, что такое поле в образец не записывается (задача 3), а
  `format.md`, «Компоненты и базовая модель», — что оно в данных не указывается (задача 2): строка таблицы им больше не
  противоречит.
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_check_samples.py --no-cov` и
  `pytest tests/test_samples.py --no-cov` — зелёный.
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — зелёный, код выхода 0.
  `validate.py` проверяет рабочую папку, где уже лежат незакоммиченные изменения задачи 5 (`Badge.json` с
  `variants: []`, `badge/samples/max.json` без `events`): ошибка `в max все свойства, нет: events` уходит, других нет;
  без этих изменений уточнений с пустым `variants` нет, и вывод тот же. По строке `TOTAL … N%` вывода `pytest`: если N
  (округлённое вниз) больше `fail_under = 94` в `.coveragerc` — поставить `fail_under = N`.
- [x] 6. Коммит — только файлы этой задачи и отметки плана. Из корня рабочей папки `git add
  tools/registry/contracts.py tools/generation/samples.py tools/validation/check_samples.py tests/test_check_samples.py
  docs/project/contracts/files.md plans/component-events.md` (и `.coveragerc`, если менялся); `git diff --cached
  --stat` — только эти файлы. Коммит «Образец max не требует массив без вариантов».

### Задача 5: Списки событий семи компонентов
- Изменить: `contracts/components/{container,pressable,text,image,textField,scrollList,badge}/<Имя>.json` — уточнение `events`
- Изменить: `contracts/components/{badge,textField,scrollList}/samples/max.json` — порождены `sync.py`
- Изменить: `contracts/core/event/README.md:9-11,165-167` — набор событий задаёт контракт
- Изменить: `contracts/components/textField/README.md:1546`, `contracts/components/pressable/README.md:741` — запрет
  событий валидатором

Тест: не применим — правка контрактов и документации без логики; проверка — `validate.py` и `kotlin build`.
- [x] 1. В каждом контракте компонента — элемент `overrides` после элемента `appearance` (перед `]` массива
  `overrides`; у предыдущего элемента — запятая):
  - `Container.json`, `Pressable.json`, `Text.json`, `Image.json`:
    ```json
        {
          "name": "events",
          "variants": [
            "click",
            "longPress"
          ]
        }
    ```
  - `TextField.json`:
    ```json
        {
          "name": "events",
          "variants": [
            "change",
            "submit",
            "focus",
            "unfocus"
          ]
        }
    ```
  - `ScrollList.json`:
    ```json
        {
          "name": "events",
          "variants": [
            "reachEnd"
          ]
        }
    ```
  - `Badge.json`:
    ```json
        {
          "name": "events",
          "variants": []
        }
    ```
- [x] 2. Запустить `python3 tools/sync.py` — меняются `badge/samples/max.json` (без `events`),
  `textField/samples/max.json` (`change` вместо `click`), `scrollList/samples/max.json` (`reachEnd` вместо `click`);
  `git -C /Users/nakulov/projects/ui-design-system status --short` — других изменений `samples/` нет.
- [x] 3. README компонентов: `textField/README.md:1546` — было «События `change`, `submit`, `focus`, `unfocus` у других
  компонентов валидатор не отклоняет.» → стало «События `change`, `submit`, `focus`, `unfocus` у других компонентов
  валидатор отклоняет: их нет в `variants` уточнения `events`.»; `pressable/README.md:741` — было «Запретов валидатора
  на события нет: ни у `Pressable`, ни в деревьях.» → стало «События `Pressable` — `click` и `longPress` (`variants`
  уточнения `events`); другие валидатор отклоняет.» (перенос строк пункта — по ширине 120).
- [x] 4. `contracts/core/event/README.md`: абзац `:9-11` — было «Компонент получает набор событий в поле `events`
  базовой модели `Component` и обрабатывает те, которые поддерживает.» → стало «Компонент получает набор событий в
  поле `events` базовой модели `Component`; какие события он принимает, задаёт его контракт — `variants` уточнения
  `events` ([Компоненты и базовая модель](../../../docs/project/contracts/format.md#компоненты-и-базовая-модель)).»
  (остальные предложения абзаца — прежние). Первый пункт «Ограничения и открытые вопросы» (`:165-167`) — заменить:
  ```markdown
  - Событие не из набора компонента валидатор деревьев отклоняет: `change` у `Text`, `click` у `TextField`, любое
    событие у `Badge`.
  ```
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 6. Коммит «У каждого компонента — свой список событий».

### Приёмка
- [x] Запустить `ruff format --check` — код выхода 0
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `pytest` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `validate_model.py` на копии `contracts/components/text/samples/max.json` с
  `change` вместо `click` во временной папке — ошибка `«change» вне variants (click, longPress)`
- [x] Крайние случаи обработаны: у `Badge` событий в `max.json` нет, и проверка `max` его принимает (тест задачи 4,
  `validate.py` без `в max все свойства, нет: events`); его дерево с `click` — ошибка
- [x] Документация: `files.md` — строка `max.json` обновлена в задаче 4; README события, `TextField`, `Pressable` —
  обновлены в задаче 5

## PR 3: генератор выпускает открытый `oneOf` и наборы реализаций
**Объём:** `format.md`, схема, `Constructs.kt` — поле `open`; генератор (связывание, вывод, спека образцов) и его
тесты — открытый `oneOf` и наборы; ≈ 19 файлов. Модели не меняются: `"open": true` в контрактах появится в PR 4.

### Задача 6: Поле `open` в формате и схеме
- Изменить: `docs/project/contracts/format.md` — таблица полей, правило 8 «Композиции типов»
- Изменить: `schemas/contract.schema.json:50-99` — свойство `open`, условие «только у `oneOf`»
- Изменить: `kotlin/generator/.../reading/Constructs.kt` — `OPEN`

Тест: не применим — генератор поле пока не читает; согласованность схемы и `Constructs` проверяет `SchemaCheck` в
`kotlin build`.
- [x] 1. `format.md`, «Структура контракта»: строка таблицы полей после `oneOf` —
  `| `open` | Открытый `oneOf`: варианты дополняет продукт (для `oneOf`, [Композиция типов](#композиция-типов), правило 8). |`
  (ширину колонок выровнять); в абзаце «Поле `valueType` допустимо…» (`:51-52`) дописать «, поле `open` — только у
  `oneOf`».
- [x] 2. `format.md`, «Композиция типов», после правила 7 (`:552-554`):
  ```markdown
  8. `"open": true` делает `oneOf` открытым: варианты дополняет продукт — свой вариант у своего компонента (`swipe`
     у баннера продукта). Все элементы открытого `oneOf` ссылаются на один объект, без `type` и `inline`; свойства
     объекта — общие поля сущности. Открытый `oneOf` — тип элементов массива поля базовой модели (`Component.events`);
     каждая реализация уточняет это поле `variants`, и генераторы выпускают её набор — свой тип
     ([Типы в коде](#типы-в-коде)). Образцы открытого `oneOf` генераторы не разбирают: классов вариантов у него нет,
     их задают наборы. Запись значений не меняется.
  ```
- [x] 3. `schemas/contract.schema.json`: в корневые `properties` после `"oneOf"` (`:64-70`) —
  ```json
      "open": {
        "description": "Открытый oneOf: варианты дополняет продукт (docs/project/contracts/format.md, «Композиция типов», правило 8); форму элементов проверяет tools/validate.py.",
        "const": true
      },
  ```
  и в корневой `allOf` (после блока `type == role`, перед `]` на `:432`) —
  ```json
      {
        "if": {
          "required": [
            "open"
          ]
        },
        "then": {
          "properties": {
            "type": {
              "const": "oneOf"
            }
          }
        }
      }
  ```
  (у предыдущего элемента `allOf` — запятая).
- [x] 4. `Constructs.kt`: после `const val CUSTOM = "custom"` — `const val OPEN = "open"`; в `rootKeys` после
  `CUSTOM,` — `OPEN,`.
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
  (без «генератор не знает «open»»).
- [x] 6. Коммит «Открытый oneOf в формате и схеме».

### Задача 7: Вывод открытого `oneOf` и наборов
- Изменить: `kotlin/generator/.../linking/Declaration.kt` — `OpenType`, `UnionType.parent`
- Создать: `kotlin/generator/.../emitting/OpenEmitter.kt` — интерфейс открытого `oneOf`
- Изменить: `kotlin/generator/.../emitting/UnionEmitter.kt` — суперинтерфейсы набора и его вариантов
- Изменить: `kotlin/generator/.../emitting/SerializerEmitter.kt` — `emptyList()` у набора без вариантов
- Изменить: `kotlin/generator/.../emitting/KotlinOutput.kt:41-107` — `OpenEmitter` в выводе
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — два случая

- [x] 1. Тест: в `KotlinOutputSpec.kt` перед случаем «файлы — по пути…» —
  ```kotlin
          case(
              arg1 = "открытый oneOf — интерфейс с общими полями и интерфейсами вариантов, без сериализатора",
              arg2 = listOf(makeGestureDeclaration()),
              arg3 = listOf(makeEntryFile(), makeGestureFile()),
          ),
          case(
              arg1 = "набор открытого oneOf — sealed-наследник с вариантами-наследниками, пустой набор — без вариантов",
              arg2 = listOf(makeTileGestureDeclaration(), makeDotGestureDeclaration()),
              arg3 = listOf(
                  makeEntryFile(),
                  makeDotGestureFile(),
                  makeDotGestureSerializerFile(),
                  makeTileGestureFile(),
                  makeTileGestureSerializerFile(),
              ),
          ),
  ```
  В `KotlinOutputSpecData.kt` — константы (после `MARK_SERIALIZER_TEXT`):
  ```kotlin
  const val GESTURE_ENTITY = "core/gesture"
  const val GESTURE_TYPE = "Gesture"
  const val TILE_ENTITY = "components/tile"
  const val TILE_GESTURE_TYPE = "TileGesture"
  const val TAP = "tap"
  const val HOLD = "hold"
  const val GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.gesture

  import io.github.nakulov.uidesign.runtime.Payload

  public interface Gesture {
      public val payload: Payload

      public interface Tap : Gesture

      public interface Hold : Gesture
  }
  """
  const val TILE_GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.tile

  import io.github.nakulov.uidesign.core.gesture.Gesture
  import io.github.nakulov.uidesign.runtime.Payload
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable(with = TileGestureSerializer::class)
  public sealed interface TileGesture : Gesture {
      @Serializable
      public data class Tap(
          @SerialName("payload")
          override val payload: Payload,
      ) : TileGesture,
          Gesture.Tap
  }
  """
  const val TILE_GESTURE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.tile

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object TileGestureSerializer : OneOfSerializer<TileGesture>(
      serialName = "components/tile/TileGesture",
      variants = listOf(
          OneOfVariant.Data(
              name = "tap",
              type = TileGesture.Tap::class,
              serializer = serializer<TileGesture.Tap>(),
          ),
      ),
  )
  """
  const val DOT_GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.dot

  import io.github.nakulov.uidesign.core.gesture.Gesture
  import kotlinx.serialization.Serializable

  @Serializable(with = DotGestureSerializer::class)
  public sealed interface DotGesture : Gesture
  """
  const val DOT_GESTURE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.dot

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer

  public object DotGestureSerializer : OneOfSerializer<DotGesture>(
      serialName = "components/dot/DotGesture",
      variants = emptyList(),
  )
  """
  ```
  и функции (после `makeMarkSerializerFile`):
  ```kotlin
  internal fun makeGestureDeclaration(): Declaration {
      return Declaration.OpenType(
          name = makeGestureName(),
          variants = listOf(TAP, HOLD),
          fields = listOf(makePayloadField(isOverride = false)),
      )
  }

  internal fun makeTileGestureDeclaration(): Declaration {
      return Declaration.UnionType(
          name = Name(entity = TILE_ENTITY, simple = TILE_GESTURE_TYPE),
          variants = listOf(Variant.Data(name = TAP, fields = listOf(makePayloadField(isOverride = true)))),
          parent = makeGestureName(),
      )
  }

  internal fun makeDotGestureDeclaration(): Declaration {
      return Declaration.UnionType(
          name = Name(entity = "components/dot", simple = "DotGesture"),
          variants = emptyList(),
          parent = makeGestureName(),
      )
  }

  internal fun makeGestureFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/gesture/Gesture.kt", text = GESTURE_TEXT)
  }

  internal fun makeTileGestureFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/components/tile/TileGesture.kt", text = TILE_GESTURE_TEXT)
  }

  internal fun makeTileGestureSerializerFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/components/tile/TileGestureSerializer.kt",
          text = TILE_GESTURE_SERIALIZER_TEXT,
      )
  }

  internal fun makeDotGestureFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/components/dot/DotGesture.kt", text = DOT_GESTURE_TEXT)
  }

  internal fun makeDotGestureSerializerFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/components/dot/DotGestureSerializer.kt",
          text = DOT_GESTURE_SERIALIZER_TEXT,
      )
  }

  private fun makeGestureName(): Name {
      return Name(entity = GESTURE_ENTITY, simple = GESTURE_TYPE)
  }

  private fun makePayloadField(isOverride: Boolean): Field {
      return Field(
          name = Constructs.PAYLOAD,
          type = TypeUse.Primitive(kind = Constructs.PAYLOAD),
          isRequired = true,
          isOverride = isOverride,
      )
  }
  ```
- [x] 2. Минимальный код. `Declaration.kt` — в `UnionType` параметр и новый тип:
  ```kotlin
      // `shared` — тип общей величины шкалы (format.md, «Композиция типов», правило 7); `parent` — открытый `oneOf`,
      // набор которого описывает тип (`TextEvent` — набор `Event`, правило 8).
      data class UnionType(
          override val name: Name,
          val variants: List<Variant>,
          val shared: TypeUse? = null,
          val parent: Name? = null,
      ) : Declaration

      // Открытый `oneOf` (format.md, «Композиция типов», правило 8): имена вариантов и общие поля объекта элементов.
      data class OpenType(
          override val name: Name,
          val variants: List<String>,
          val fields: List<Field>,
      ) : Declaration
  ```
  `OpenEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // Открытый `oneOf` → `interface` с общими полями и вложенным интерфейсом на вариант (format.md, «Композиция типов»,
  // правило 8): классы вариантов задают наборы компонентов и продукта, поэтому своего сериализатора нет.
  internal class OpenEmitter(
      private val names: KotlinNames,
      private val fields: FieldCode,
  ) {

      fun getType(declaration: Declaration.OpenType): TypeSpec {
          val open = names.getClassName(declaration.name)
          val builder = TypeSpec.interfaceBuilder(open)
          declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
          declaration.variants.forEach { variant ->
              val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant))
                  .addSuperinterface(open)
                  .build()
              builder.addType(type)
          }
          return builder.build()
      }
  }
  ```
  `UnionEmitter.kt` — `getType` и `getVariant`:
  ```kotlin
      fun getType(declaration: Declaration.UnionType): TypeSpec {
          val union = names.getClassName(declaration.name)
          val parent = declaration.parent?.let { name -> names.getClassName(name) }
          val shared = declaration.shared
          val builder = TypeSpec.interfaceBuilder(union)
              .addModifiers(KModifier.SEALED)
              .addAnnotation(annotations.getSerializableWith(declaration.name))
          parent?.let { type -> builder.addSuperinterface(type) }
          shared?.let { type ->
              val property = PropertySpec.builder(Constructs.VALUE, types.getTypeName(type))
                  .build()
              builder.addProperty(property)
          }
          declaration.variants.forEach { variant ->
              builder.addType(
                  getVariant(
                      union = union,
                      parent = parent,
                      variant = variant,
                      shared = shared,
                  ),
              )
          }
          return builder.build()
      }

      // Вариант набора открытого `oneOf` реализует и интерфейс варианта (`TextEvent.Click : TextEvent, Event.Click`).
      private fun getVariant(
          union: ClassName,
          parent: ClassName?,
          variant: Variant,
          shared: TypeUse?,
      ): TypeSpec {
  ```
  — тело `getVariant` прежнее до `return`; `return` заменить на
  ```kotlin
          builder.addModifiers(KModifier.DATA)
              .addSuperinterface(union)
          parent?.let { type -> builder.addSuperinterface(type.nestedClass(KotlinNames.toPascal(variant.name))) }
          return builder.build()
  ```
  Комментарий класса (`:12-13`) дописать: «; набор открытого `oneOf` — его `sealed`-наследник (правило 8)».
  `SerializerEmitter.kt` — константа после `ONE_OF_FORMAT`:
  `private const val NO_VARIANTS_FORMAT = "\n⇥serialName·=·%S,\nvariants·=·emptyList(),\n⇤"` и в `getOneOf` вместо
  `.addSuperclassConstructorParameter(ONE_OF_FORMAT, …)`:
  ```kotlin
          // Набор без вариантов (`BadgeEvent`) — `emptyList()`: пустой `listOf(\n)` KotlinPoet печатает в две строки.
          val parameters = if (variants.isEmpty()) {
              CodeBlock.of(NO_VARIANTS_FORMAT, names.getSerialName(name = union))
          } else {
              CodeBlock.of(
                  ONE_OF_FORMAT,
                  names.getSerialName(union),
                  items.build(),
              )
          }
          return TypeSpec.objectBuilder(serializer)
              .superclass(
                  names.getJsonClass(ONE_OF_SERIALIZER)
                      .parameterizedBy(type),
              )
              .addSuperclassConstructorParameter(parameters)
              .build()
  ```
  `KotlinOutput.kt` — поле после `unions` (`:46-53`): `private val opens = OpenEmitter(names, fields)`; в `getTypes`
  (`:100-107`) ветка после `UnionType`: `is Declaration.OpenType -> listOf(opens.getType(declaration))`; комментарий
  `getTypes` (`:99`): «…у `oneOf` (кроме открытого), `base` и роли».
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — зелёный (расхождение
  только в пробелах и переносах — «Технические детали»).
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — зелёный.
- [x] 5. Коммит «Генератор выводит открытый oneOf и наборы его вариантов».

### Задача 8: Связывание открытого `oneOf` и наборов реализаций
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt` — `findOpenItem`, `getSubsetName`
- Изменить: `kotlin/generator/.../linking/FieldLinker.kt:17-72` — тип набора у поля открытого `oneOf`
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt` — `OpenType`, `findNarrowedTypes`
- Изменить: `kotlin/generator/.../linking/Linker.kt:31-34` — наборы в списке описаний
- Изменить: `kotlin/generator/src/test/.../linking/LinkerSpec.kt`, `LinkerSpecData.kt` — случай открытого `oneOf`

- [x] 1. Падающий тест: в `LinkerSpec.kt` после случая «роль, именованный тип…» —
  ```kotlin
          case(
              arg1 = "открытый oneOf — интерфейсы, набор реализации по variants уточнения, пустой набор",
              arg2 = makeGestureSources(),
              arg3 = Checked(value = makeGestureDeclarations(), problems = emptyList()),
          ),
  ```
  В `LinkerSpecData.kt` — константы (после `RIGHT_TYPE`):
  ```kotlin
  const val GESTURE_ENTITY = "core/gesture"
  const val GESTURE_TYPE = "Gesture"
  const val GESTURE_REF = "$GESTURE_ENTITY/$GESTURE_TYPE"
  const val GESTURE_DATA_TYPE = "GestureData"
  const val GESTURES_PROP = "gestures"
  const val TAP = "tap"
  const val HOLD = "hold"
  const val TILE_ENTITY = "components/tile"
  const val TILE_TYPE = "Tile"
  const val DOT_ENTITY = "components/dot"
  const val DOT_TYPE = "Dot"
  ```
  и функции в конце файла:
  ```kotlin
  internal fun makeGestureSources(): List<ContractSource> {
      return listOf(
          makeSource(id = COMPONENT_REF, isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.BASE)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(
                      makeProp(name = GESTURES_PROP) {
                          put(key = Constructs.TYPE, value = Constructs.ARRAY)
                          putJsonObject(key = Constructs.ITEMS) { put(key = Constructs.REF, value = GESTURE_REF) }
                          put(key = Constructs.UNIQUE_VARIANTS, value = true)
                          put(key = Constructs.REQUIRED, value = false)
                      },
                  )
              }
          },
          makeSource(id = GESTURE_REF, isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.ONE_OF)
              put(key = Constructs.OPEN, value = true)
              putJsonArray(key = Constructs.ONE_OF) {
                  add(makeElement(ref = GESTURE_DATA_TYPE, name = TAP))
                  add(makeElement(ref = GESTURE_DATA_TYPE, name = HOLD))
              }
          },
          makeSource(id = "$GESTURE_ENTITY/$GESTURE_DATA_TYPE") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(makeProp(name = Constructs.PAYLOAD) { put(key = Constructs.TYPE, value = Constructs.PAYLOAD) })
              }
          },
          makeGestureOwnerSource(id = "$TILE_ENTITY/$TILE_TYPE") { add(TAP) },
          makeGestureOwnerSource(id = "$DOT_ENTITY/$DOT_TYPE") {},
      )
  }

  // Объект элементов открытого `oneOf` своего класса не получает: на него не ссылается ни одно поле.
  internal fun makeGestureDeclarations(): List<Declaration> {
      val gesture = Name(entity = GESTURE_ENTITY, simple = GESTURE_TYPE)
      val payload = Field(
          name = Constructs.PAYLOAD,
          type = TypeUse.Primitive(kind = Constructs.PAYLOAD),
          isRequired = true,
      )
      return listOf(
          makeGestureOwnerDeclaration(entity = DOT_ENTITY, simple = DOT_TYPE),
          Declaration.UnionType(
              name = Name(entity = DOT_ENTITY, simple = "$DOT_TYPE$GESTURE_TYPE"),
              variants = emptyList(),
              parent = gesture,
          ),
          makeGestureOwnerDeclaration(entity = TILE_ENTITY, simple = TILE_TYPE),
          Declaration.UnionType(
              name = Name(entity = TILE_ENTITY, simple = "$TILE_TYPE$GESTURE_TYPE"),
              variants = listOf(Variant.Data(name = TAP, fields = listOf(payload.copy(isOverride = true)))),
              parent = gesture,
          ),
          Declaration.BaseType(
              name = makeComponentName(),
              fields = listOf(
                  Field(
                      name = GESTURES_PROP,
                      type = TypeUse.Items(item = TypeUse.Declared(name = gesture), isUnique = true),
                      isRequired = false,
                  ),
              ),
          ),
          Declaration.OpenType(
              name = gesture,
              variants = listOf(TAP, HOLD),
              fields = listOf(payload),
          ),
      )
  }

  private fun makeGestureOwnerSource(id: String, variantsConsumer: JsonArrayBuilder.() -> Unit): ContractSource {
      return makeSource(id = id, isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.OBJECT)
          put(key = Constructs.EXTENDS, value = COMPONENT_REF)
          putJsonArray(key = Constructs.OVERRIDES) {
              add(
                  buildJsonObject {
                      put(key = Constructs.NAME, value = GESTURES_PROP)
                      putJsonArray(key = Constructs.VARIANTS, builderAction = variantsConsumer)
                  },
              )
          }
      }
  }

  private fun makeGestureOwnerDeclaration(entity: String, simple: String): Declaration {
      val subset = TypeUse.Declared(name = Name(entity = entity, simple = "$simple$GESTURE_TYPE"))
      return Declaration.ObjectType(
          name = Name(entity = entity, simple = simple),
          fields = listOf(
              Field(
                  name = GESTURES_PROP,
                  type = TypeUse.Items(item = subset, isUnique = true),
                  isRequired = false,
                  isOverride = true,
              ),
          ),
          parent = makeComponentName(),
      )
  }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — падает на случае «открытый
  oneOf…»: в фактическом списке нет `UnionType` наборов, у `Tile` тип элементов — `Gesture`, вместо `OpenType` —
  `UnionType` с вариантами `tap`, `hold`.
- [x] 3. Минимальный код. `ContractIndex.kt` — функции после `isVariantObject`:
  ```kotlin
      // Элементы массива — открытый `oneOf` (format.md, «Композиция типов», правило 8): `events` с `Event`.
      fun findOpenItem(type: TypeUse): Name? = ((type as? TypeUse.Items)?.item as? TypeUse.Declared)
          ?.name
          ?.takeIf { name -> getSourceByName(name).root.isFlag(Constructs.OPEN) }

      // Набор открытого `oneOf` у реализации — тип в её сущности: `Event` у `Text` — `components/text/TextEvent`.
      fun getSubsetName(owner: ContractSource, open: Name): Name =
          Name(entity = owner.entity, simple = "${owner.name}${open.simple}")
  ```
  `FieldLinker.kt` — в `getFields` (`:23`) `makeNarrowed(source, field, overrides[field.name])`; `makeNarrowed`:
  ```kotlin
      // Поле базовой модели в реализации: `override`; элементы открытого `oneOf` — набор реализации (`TextEvent`),
      // один вариант `oneOf` сужает тип, `default` уточнения.
      private fun makeNarrowed(
          owner: ContractSource,
          field: Field,
          override: Node?,
      ): Field {
          if (override == null) {
              return field.copy(isOverride = true)
          }
          val only = (override.findElement(Constructs.VARIANTS) as? JsonArray)?.singleOrNull()
              .let { variant -> (variant as? JsonPrimitive)?.content }
          val type = field.type
          val open = index.findOpenItem(type)
          val narrowed = when {
              open != null && type is TypeUse.Items ->
                  type.copy(item = TypeUse.Declared(name = index.getSubsetName(owner, open)))

              only != null && type is TypeUse.Declared && isUnion(type) -> type.copy(variant = only)

              else -> type
          }
          return field.copy(
              type = narrowed,
              isOverride = true,
              default = findDefault(override, type) ?: field.default,
              isNarrowed = narrowed is TypeUse.Declared && narrowed != type,
          )
      }
  ```
  `DeclarationLinker.kt` — ветка `Constructs.ONE_OF` (`:28`):
  ```kotlin
              Constructs.ONE_OF -> if (root.isFlag(Constructs.OPEN)) {
                  makeOpen(source)
              } else {
                  makeUnion(source)
              }
  ```
  и функции (после `findDeclaration`; импорты `kotlinx.serialization.json.JsonArray`,
  `kotlinx.serialization.json.jsonPrimitive`):
  ```kotlin
      // Типы уточнений реализации: набор открытого `oneOf` на поле его элементов (format.md, «Композиция типов»,
      // правило 8) — `TextEvent` рядом с `Text`.
      fun findNarrowedTypes(source: ContractSource): List<Declaration> {
          val ref = source.root.findString(Constructs.EXTENDS)
          if (ref == null || !graph.isEmitted(source)) {
              return emptyList()
          }
          val baseFields = fields.getOwnFields(index.getSource(source, ref))
              .associateBy { field -> field.name }
          return source.root
              .getChildren(Constructs.OVERRIDES)
              .flatMap { override ->
                  val open = baseFields[override.getText(Constructs.NAME)]
                      ?.let { field -> index.findOpenItem(field.type) }
                  if (open == null) {
                      emptyList()
                  } else {
                      listOf(
                          makeSubset(
                              owner = source,
                              open = open,
                              override = override,
                          ),
                      )
                  }
              }
      }

      // Варианты набора — из `variants` уточнения, поля — общие поля открытого `oneOf` с `override`.
      private fun makeSubset(
          owner: ContractSource,
          open: Name,
          override: Node,
      ): Declaration.UnionType {
          val shared = getOpenFields(index.getSourceByName(open)).map { field -> field.copy(isOverride = true) }
          val variants = (override.findElement(Constructs.VARIANTS) as? JsonArray).orEmpty()
              .map { variant -> Variant.Data(name = variant.jsonPrimitive.content, fields = shared) }
          return Declaration.UnionType(
              name = index.getSubsetName(owner, open),
              variants = variants,
              parent = open,
          )
      }

      private fun makeOpen(open: ContractSource): Declaration.OpenType = Declaration.OpenType(
          name = index.getName(open),
          variants = open.root
              .getUnskippedChildren(Constructs.ONE_OF)
              .map { element -> index.getVariantName(open, element) },
          fields = getOpenFields(open),
      )

      // Все элементы открытого `oneOf` ссылаются на один объект: его поля — общие поля сущности.
      private fun getOpenFields(open: ContractSource): List<Field> {
          val element = open.root
              .getUnskippedChildren(Constructs.ONE_OF)
              .first()
          return fields.getFields(index.getSource(open, element.getText(Constructs.REF)))
      }
  ```
  `Linker.kt` (`:31-34`):
  ```kotlin
          return Checked(
              value = graph.getReachable()
                  .flatMap { source ->
                      listOfNotNull(declarations.findDeclaration(source)) + declarations.findNarrowedTypes(source)
                  },
              problems = emptyList(),
          )
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — зелёный.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — зелёный.
- [x] 6. Коммит «Генератор связывает открытый oneOf и наборы реализаций».

### Задача 9: Образцы открытого `oneOf` вне `SamplesSpec`
- Изменить: `kotlin/generator/.../emitting/SamplesSpecOutput.kt:106-128` — пропуск образцов открытого `oneOf`
- Изменить: `kotlin/generator/src/test/.../emitting/SamplesSpecOutputSpec.kt`, `SamplesSpecOutputSpecData.kt` — открытый `Gesture`

- [x] 1. Падающий тест: в `SamplesSpecOutputSpecData.kt` в `makeSampleDeclarations` перед `core/layout` —
  ```kotlin
          Declaration.OpenType(
              name = Name(entity = GESTURE_ENTITY, simple = GESTURE_TYPE),
              variants = listOf(TAP),
              fields = emptyList(),
          ),
  ```
  в `makeSampleContractPaths` после `"core/event/samples/click.json",` — `"core/gesture/Gesture.json",` и
  `"core/gesture/samples/tap.json",`; комментарий над `makeSampleDeclarations` дописать: «образец открытого `oneOf`
  `Gesture` не проверяется: классов вариантов у него нет». `SAMPLES_SPEC_TEXT` не меняется. В
  `SamplesSpecOutputSpec.kt` имя теста: «…, образец — shouldRoundTripTest типа сущности, образец открытого oneOf —
  без проверки».
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*SamplesSpecOutputSpec*'` — падает: в
  фактическом тексте лишние `import io.github.nakulov.uidesign.core.gesture.Gesture` и
  `shouldRoundTripTest<Gesture>(resource = "core/gesture/samples/tap.json")`.
- [x] 3. Минимальный код: `getSamples` (`SamplesSpecOutput.kt:106-119`):
  ```kotlin
      // Образец — `<слой>/<сущность>/samples/<имя>.json`; путь ресурса — путь образца от contracts/. Образец открытого
      // `oneOf` не разбирается: классы вариантов задают наборы (format.md, «Композиция типов», правило 8).
      private fun getSamples(): List<Pair<String, Name>> {
          val types = declarations.filter { declaration -> isEntityType(declaration) }
              .associateBy { declaration -> declaration.name.entity }
          return contractPaths.map { path -> path.split(PATH_SEPARATOR) }
              .filter { parts -> parts.size == SAMPLE_DEPTH && parts[SAMPLES_INDEX] == SAMPLES }
              .map { parts -> parts.joinToString(separator = PATH_SEPARATOR) to types.getValue(getEntity(parts)) }
              .filterNot { (_, declaration) -> declaration is Declaration.OpenType }
              .map { (path, declaration) -> path to getRoot(declaration) }
      }

      private fun getEntity(parts: List<String>): String = parts.take(n = SAMPLES_INDEX)
          .joinToString(separator = PATH_SEPARATOR)
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*SamplesSpecOutputSpec*'` — зелёный.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — зелёный.
- [x] 6. Коммит «Спека образцов пропускает образцы открытого oneOf».

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `KotlinOutputSpec`, `LinkerSpec`, `SamplesSpecOutputSpec` — случаи открытого
  `oneOf` зелёные; `git -C /Users/nakulov/projects/ui-design-system diff --stat dev -- contracts kotlin/models` — пусто
  (модели и контракты не меняются)
- [x] Крайние случаи обработаны: пустой набор — `emptyList()`; объект элементов без поля-ссылки — без своего класса
- [x] Документация: `format.md` — поле `open`, правило 8 (задача 6)

## PR 4: у компонента в Kotlin — свой тип набора событий
**Объём:** `Event.json` — `"open": true`; README события и компонентов, `format.md` — модель; `UiDesignJsonSpec` и
его данные — разбор наборов; ≈ 10 файлов.

### Задача 10: `Event` — открытый
- Изменить: `contracts/core/event/Event.json` — `"open": true`
- Изменить: `contracts/core/event/README.md:122-151` — модель и использование
- Изменить: `contracts/components/{badge,image,text,container}/README.md`, `textField/README.md:48` — тип `events`
- Изменить: `docs/project/contracts/format.md:602` и «Типы в коде» — наборы в коде
- Изменить: `kotlin/models/src/desktopTest/.../UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt` — разбор наборов

- [x] 1. Падающий тест: в `UiDesignJsonSpecData.kt` заменить `REPEATED_EVENT_MESSAGE` и добавить константы:
  ```kotlin
  const val REPEATED_EVENT_MESSAGE = "components/container/ContainerEvent: варианты повторяются — Click"
  const val FIRST_PAYLOAD = 1
  const val SECOND_PAYLOAD = 2
  const val CONTAINER_CLICK_JSON = """{"Container":{"arrangement":{"horizontal":{"alignment":"center",""" +
      """"distribution":"spaceBetween"}},"events":[{"click":{"payload":1}}]}}"""
  const val TEXT_FIELD_CLICK_JSON = """{"TextField":{"events":[{"click":{"payload":1}}]}}"""
  const val TEXT_FIELD_CLICK_MESSAGE = "components/textField/TextFieldEvent: незнакомый вариант «click»"
  ```
  в `UiDesignJsonSpec.kt` после теста «два события одного варианта — ошибка»:
  ```kotlin
      shouldThrowWithMessageTest<SerializationException>(
          message = TEXT_FIELD_CLICK_MESSAGE,
          options = TestOptions(name = "событие не из набора компонента — ошибка"),
      ) {
          UiDesignJson { payload<JsonPayload>() }
              .decodeFromString(serializer<Component>(), TEXT_FIELD_CLICK_JSON)
      }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — падает: сообщение
  `core/event/Event: варианты повторяются — Click` вместо `components/container/ContainerEvent: …`; у `TextField` с
  `click` — сообщение об отсутствующих обязательных полях (`MissingFieldException`: `value`, `typography`, …) вместо
  `components/textField/TextFieldEvent: незнакомый вариант «click»` — на старом коде `click` разбирается, и разбор
  доходит до проверки полей.
- [x] 3. Минимальный код: в `Event.json` после `"type": "oneOf",` — `"open": true,`.
  `contracts/core/event/README.md` — блок «Ожидаемая модель на Kotlin» (`:124-137`):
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
  перед ним абзац:
  ```markdown
  `Event` — открытый `oneOf` (`"open": true`,
  [Композиция типов](../../../docs/project/contracts/format.md#композиция-типов), правило 8): у каждого компонента —
  свой набор событий, а компонент продукта пишет свой набор так же и добавляет свои триггеры — вариант, которого в
  `Event` нет (`BannerEvent.Swipe`).
  ```
  Блок использования (`:141-151`) — `Event.Click(payload = …)` → `TextEvent.Click(payload = …)`,
  `Event.LongPress(…)` → `TextEvent.LongPress(…)`, после `)` блока — строки
  ```kotlin

  // Любое нажатие, у какого бы компонента оно ни было
  fun isClick(event: Event): Boolean = event is Event.Click
  ```
  README компонентов: `override val events: Set<Event>? = null,` → `Set<BadgeEvent>?` (`badge/README.md:71`),
  `Set<ImageEvent>?` (`image/README.md:75`), `Set<TextEvent>?` (`text/README.md:206`), `Set<ContainerEvent>?`
  (`container/README.md:688`); `textField/README.md:48` — `Set<Event>` → `Set<TextFieldEvent>` (выравнивание колонки
  `—` сохранить). `format.md`, «Типы в коде»: в строке таблицы `:602` пример → `` `EventData` в `TextSpanText.click` ``;
  после таблицы и абзаца «Второй вариант у объекта…» (`:604-605`):
  ````markdown
  Открытый `oneOf` ([Композиция типов](#композиция-типов), правило 8) становится интерфейсом с общими полями, вариант —
  вложенным интерфейсом. Набор реализации — `sealed`-тип `<Реализация><Открытый oneOf>` в её пакете, его варианты
  реализуют интерфейсы вариантов; поле — набор:

  ```kotlin
  interface Event {
      val payload: Payload

      interface Click : Event
  }

  sealed interface TextEvent : Event {
      data class Click(override val payload: Payload) : TextEvent, Event.Click
  }

  data class Text(…, override val events: Set<TextEvent>? = null) : Component
  ```

  «Любое нажатие» — `event is Event.Click`. Набор без вариантов (`Badge`) — пустой `sealed interface BadgeEvent : Event`.
  Продукт пишет набор своего компонента так же; сериализатор набора — наследник `OneOfSerializer` из `runtime.json`,
  как у сгенерированных.
  ````
- [x] 4. Запустить `python3 tools/sync.py` — `samples/` не меняются (`open` в образец не попадает).
- [x] 5. Тест набора компонента — после кода, он ссылается на `ContainerEvent`: в `UiDesignJsonSpecData.kt` (импорты
  `io.github.nakulov.uidesign.components.container.Container`, `ContainerArrangement`, `ContainerEvent`,
  `ContainerHorizontalDistribution`, `ContainerRowAlignment`, `io.github.nakulov.uidesign.core.event.Event`,
  `io.github.nakulov.uidesign.runtime.JsonPayload`, `kotlinx.serialization.json.JsonPrimitive`):
  ```kotlin
  fun makeClickedContainer(): Container {
      return Container(
          arrangement = ContainerArrangement.Horizontal(
              alignment = ContainerRowAlignment.Center,
              distribution = ContainerHorizontalDistribution.SpaceBetween,
          ),
          events = setOf(makeContainerClick()),
      )
  }

  fun makeContainerClick(): ContainerEvent.Click {
      return ContainerEvent.Click(payload = JsonPayload(json = JsonPrimitive(value = FIRST_PAYLOAD)))
  }

  // Тип результата — интерфейс варианта `Event`: функция компилируется, только если `ContainerEvent.Click : Event.Click`.
  fun makeAnyClick(): Event.Click {
      return makeContainerClick()
  }
  ```
  в `UiDesignJsonSpec.kt` после теста «событие не из набора компонента — ошибка»:
  ```kotlin
      shouldReturnTest(
          makeClickedContainer(),
          options = TestOptions(name = "событие компонента разбирается в его набор"),
      ) {
          UiDesignJson { payload<JsonPayload>() }
              .decodeFromString(serializer<Component>(), CONTAINER_CLICK_JSON)
      }

      shouldReturnTest(
          makeContainerClick(),
          options = TestOptions(name = "вариант набора компонента — вариант открытого Event"),
      ) {
          makeAnyClick()
      }
  ```
  Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — зелёный.
- [x] 6. Запустить `kotlin/gradlew -p kotlin :models:check` — зелёный; `kotlin/gradlew -p kotlin build` —
  `BUILD SUCCESSFUL`; `python3 tools/validate.py` — код выхода 0.
- [x] 7. Коммит «Event — открытый oneOf, у компонентов — свои наборы событий».

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `pytest` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: в `kotlin/models/build/generated/contracts/commonMain/.../components/text/Text.kt`
  — `override val events: Set<TextEvent>?`, рядом `TextEvent.kt` и `TextEventSerializer.kt`; `core/event/Event.kt` —
  `public interface Event`, `EventSerializer.kt` нет
- [x] Чужое событие не компилируется — вручную: временный тест в `kotlin/models/src/desktopTest` с
  `Text(…, events = setOf(TextFieldEvent.Change(payload = JsonPayload(json = JsonPrimitive(value = 1)))))`;
  `kotlin/gradlew -p kotlin :models:compileTestKotlinDesktop` падает с `Argument type mismatch` (или `Type mismatch`);
  временный тест удалить, не коммитить
- [x] Крайние случаи обработаны: `BadgeEvent.kt` — пустой `sealed interface`, сериализатор с `emptyList()`; образцы
  `core/event/samples/` в `SamplesSpec.kt` нет
- [x] Документация: `format.md`, README события и компонентов — обновлены в задаче 10

## PR 5: правила открытого `oneOf` соблюдают контракты и продукт
**Объём:** `tools/validation/check_contracts.py` и его тест — форма открытого `oneOf` и обязательное уточнение;
`format.md` — правило; `.coveragerc`; `desktopTest` — набор событий компонента продукта; ≈ 9 файлов.

### Задача 11: Правила открытого `oneOf` в валидаторе
- Изменить: `tools/validation/check_contracts.py` — `_open_messages`, `_open_field_messages`
- Изменить: `tests/test_check_contracts.py` — два теста
- Изменить: `docs/project/contracts/format.md` — правило 8 и «Компоненты и базовая модель»
- Изменить: `.coveragerc:7` — порог

- [x] 1. Падающий тест: в `tests/test_check_contracts.py` после `test_overrides`:
  ```python
  EVENT = (
      "contracts/core/event/Event.json",
      {
          "type": "oneOf",
          "open": True,
          "oneOf": [{"$ref": "EventData", "name": "click"}, {"$ref": "EventData", "name": "swipe"}],
      },
  )
  EVENT_DATA = (
      "contracts/core/event/definitions/EventData.json",
      {"type": "object", "properties": [prop("payload", type="payload")]},
  )
  LEVEL = ("contracts/core/event/definitions/Level.json", {"type": "enum", "values": [{"name": "low"}]})
  COMPOSITION = "(docs/project/contracts/format.md, «Композиция типов»)"


  def with_events() -> tuple[str, dict]:
      path, base = COMPONENT
      events = prop("events", required=False, type="array", items={"$ref": "core/event/Event"}, uniqueVariants=True)
      return path, base | {"properties": [*base["properties"], events]}


  @pytest.mark.parametrize(
      ("overrides", "messages"),
      [
          (
              appearance("plain"),
              [f"overrides: поле «events» не уточнено — перечисли варианты Event или [] {COMPONENTS}"],
          ),
          ([*appearance("plain"), {"name": "events", "variants": []}], []),
          ([*appearance("plain"), {"name": "events", "variants": ["click"]}], []),
      ],
  )
  def test_open_field_overrides(overrides: list[dict], messages: list[str]) -> None:
      assert report(with_events(), APPEARANCE, EVENT, EVENT_DATA, image(overrides=overrides)) == messages


  @pytest.mark.parametrize(
      ("elements", "helpers"),
      [
          ([{"$ref": "EventData", "name": "click"}, {"$ref": "Level", "name": "swipe"}], (EVENT_DATA, LEVEL)),
          ([{"$ref": "Level", "name": "click"}, {"$ref": "Level", "name": "swipe"}], (LEVEL,)),
          (
              [{"$ref": "EventData", "name": "click"}, {"name": "swipe", "type": "string", "sample": "a"}],
              (EVENT_DATA,),
          ),
          ([{"$ref": "EventData", "name": "click"}, {"$ref": "Level", "inline": True}], (EVENT_DATA, LEVEL)),
      ],
  )
  def test_open_one_of_shape(elements: list[dict], helpers: tuple[tuple[str, dict], ...]) -> None:
      path, data = EVENT

      assert report((path, data | {"oneOf": elements}), *helpers) == [
          f"открытый oneOf: элементы ссылаются на один объект, без type и inline {COMPOSITION}"
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает: `assert [] == ['overrides: поле «events» не
  уточнено …']` и `assert [] == ['открытый oneOf: …']`.
- [x] 3. Минимальный код: в `check_contracts` (`:94-102`) после `*_variant_messages(repo.registry, contract),` —
  `*_open_messages(repo.registry, contract),`; в `_component_messages` после `yield from _override_messages(registry,
  contract, base)` (`:328`) — `yield from _open_field_messages(registry, contract, base)`; функции после
  `_variant_messages`:
  ```python
  def _open_messages(registry: Registry, contract: Contract) -> Iterator[str]:
      """Открытый `oneOf`: элементы ссылаются на один объект, без `type` и `inline` (правило 8 «Композиции»)."""
      if not contract.data.get("open"):
          return
      elements = contract.data["oneOf"]
      targets = [registry.resolve(contract, element.get("$ref")) for element in elements]
      first = targets[0]
      shaped = all("$ref" in element and not element.get("inline") for element in elements)
      if not shaped or first is None or first.type != "object" or any(target is not first for target in targets):
          yield f"открытый oneOf: элементы ссылаются на один объект, без type и inline {COMPOSITION}"
  ```
  и после `_override_messages`:
  ```python
  def _open_field_messages(registry: Registry, contract: Contract, base: Contract) -> Iterator[str]:
      """Поле базовой модели с открытым `oneOf` каждый компонент уточняет `variants`."""
      narrowed = {item["name"] for item in contract.data.get("overrides", []) if "variants" in item}
      for prop in base.data["properties"]:
          target = _field_target(registry, base, prop)
          if target is not None and target.data.get("open") and prop["name"] not in narrowed:
              yield (
                  f"overrides: поле «{prop['name']}» не уточнено — перечисли варианты {target.name} или [] "
                  "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"
              )
  ```
  `format.md`: в правило 8 «Композиции типов» после «…без `type` и `inline`» — « (иначе — ошибка `validate.py`)»; в
  «Компоненты и базовая модель», правило 5, после абзаца о поле-массиве (задача 2):
  ```markdown
     Поле со ссылкой на открытый `oneOf` ([Композиция типов](#композиция-типов), правило 8) каждый компонент
     уточняет `variants` — списком или `[]`; без уточнения — ошибка `validate.py`: забытый список не принимает все
     варианты молча.
  ```
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_check_contracts.py --no-cov` — зелёный.
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — зелёный, код выхода 0;
  по строке `TOTAL … N%` — `fail_under` в `.coveragerc`, если N больше текущего.
- [x] 6. Коммит «Валидатор проверяет открытый oneOf и уточнение его поля».

### Задача 12: Набор событий компонента продукта
- Создать: `kotlin/models/src/desktopTest/.../BannerEvent.kt` — набор `ProductBanner`
- Создать: `kotlin/models/src/desktopTest/.../BannerEventSerializer.kt` — его сериализатор
- Изменить: `kotlin/models/src/desktopTest/.../ProductBanner.kt:35-36` — поле `events`
- Изменить: `kotlin/models/src/desktopTest/.../UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt` — три теста

- [x] 1. Тест: в `UiDesignJsonSpecData.kt` (`FIRST_PAYLOAD`, `SECOND_PAYLOAD`, импорты `JsonPayload` и `JsonPrimitive`
  — из задачи 10; новый импорт `io.github.nakulov.uidesign.core.component.component`, `kotlinx.serialization.json.Json`):
  ```kotlin
  const val BANNER_EVENTS_JSON = """{"ProductBanner":{"title":"Скидка","events":[{"click":{"payload":1}},""" +
      """{"swipe":{"payload":2}}]}}"""
  const val REPEATED_SWIPE_JSON = """{"ProductBanner":{"title":"Скидка","events":[{"swipe":{"payload":1}},""" +
      """{"swipe":{"payload":2}}]}}"""
  const val REPEATED_SWIPE_MESSAGE = "ProductBanner/BannerEvent: варианты повторяются — Swipe"

  fun makeBannerWithEvents(): ProductBanner {
      return ProductBanner(
          title = SALE,
          events = setOf(
              BannerEvent.Click(payload = JsonPayload(json = JsonPrimitive(value = FIRST_PAYLOAD))),
              BannerEvent.Swipe(payload = JsonPayload(json = JsonPrimitive(value = SECOND_PAYLOAD))),
          ),
      )
  }

  fun makeBannerJson(): Json {
      return UiDesignJson {
          component<ProductBanner>()
          payload<JsonPayload>()
      }
  }
  ```
  в `UiDesignJsonSpec.kt` после теста «компонент продукта без регистрации — ошибка»:
  ```kotlin
      shouldReturnTest(
          makeBannerWithEvents(),
          options = TestOptions(name = "набор событий продукта: вариант Event и свой триггер"),
      ) {
          makeBannerJson().decodeFromString(serializer<Component>(), BANNER_EVENTS_JSON)
      }

      // Туда-обратно: запись набора продукта (`OneOfSerializer.serialize`) читается в тот же баннер.
      shouldReturnTest(
          makeBannerWithEvents(),
          options = TestOptions(name = "набор событий продукта записывается и читается обратно"),
      ) {
          val json = makeBannerJson()
          val text = json.encodeToString(serializer<Component>(), makeBannerWithEvents())
          json.decodeFromString(serializer<Component>(), text)
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = REPEATED_SWIPE_MESSAGE,
          options = TestOptions(name = "повтор события продукта — ошибка"),
      ) {
          makeBannerJson().decodeFromString(serializer<Component>(), REPEATED_SWIPE_JSON)
      }
  ```
- [x] 2. Минимальный код. `BannerEvent.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.core.event.Event
  import io.github.nakulov.uidesign.runtime.Payload
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  // Набор событий компонента продукта (docs/project/contracts/format.md, «Типы в коде»): вариант `Event` и свой
  // триггер `swipe`, которого в `Event` нет.
  @Serializable(with = BannerEventSerializer::class)
  sealed interface BannerEvent : Event {

      @Serializable
      data class Click(
          @SerialName("payload")
          override val payload: Payload,
      ) : BannerEvent,
          Event.Click

      @Serializable
      data class Swipe(
          @SerialName("payload")
          override val payload: Payload,
      ) : BannerEvent
  }
  ```
  `BannerEventSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  // Сериализатор набора продукта — наследник `OneOfSerializer`, как у сгенерированных наборов.
  object BannerEventSerializer : OneOfSerializer<BannerEvent>(
      serialName = "ProductBanner/BannerEvent",
      variants = listOf(
          OneOfVariant.Data(
              name = "click",
              type = BannerEvent.Click::class,
              serializer = serializer<BannerEvent.Click>(),
          ),
          OneOfVariant.Data(
              name = "swipe",
              type = BannerEvent.Swipe::class,
              serializer = serializer<BannerEvent.Swipe>(),
          ),
      ),
  )
  ```
  `ProductBanner.kt` (`:35-36`; импорт `io.github.nakulov.uidesign.core.event.Event` → удалить, добавить
  `io.github.nakulov.uidesign.runtime.json.UniqueVariantsSerializer`):
  ```kotlin
      @SerialName("events")
      @Serializable(with = UniqueVariantsSerializer::class)
      override val events: Set<BannerEvent>? = null,
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — зелёный.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — зелёный.
- [x] 5. Коммит «Компонент продукта пишет свой набор событий».

### Приёмка
- [x] Запустить `ruff format --check` — код выхода 0
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `pytest` — код выхода 0
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: контракт компонента без уточнения `events` и открытый `oneOf` с разными объектами
  — ошибки `validate.py` (тесты задачи 11); продукт разбирает свой набор (задача 12)
- [x] Крайние случаи обработаны: `[]` — уточнение принято; повтор события продукта — ошибка разбора
- [x] Документация: `format.md` — обновлён в задаче 11

## PR 6: событие возвращает результат взаимодействием
**Объём:** `format.md`, схема, `Constructs.kt`, валидатор и его тест — `results`; `runtime/Interaction.kt` и генератор
с тестами — `<Компонент>Interaction`; `TextField.json`, README события — результаты `TextField`; `.coveragerc`;
≈ 19 файлов.

### Задача 13: `results` в формате, схеме и валидаторе
- Изменить: `docs/project/contracts/format.md` — строка `results`, абзац
- Изменить: `schemas/contract.schema.json:634-672` — `results` в `$defs/override`
- Изменить: `kotlin/generator/.../reading/Constructs.kt` — `RESULTS`
- Изменить: `tools/validation/check_contracts.py` — `_result_messages`
- Изменить: `tests/test_check_contracts.py` — случаи `test_open_field_overrides`
- Изменить: `.coveragerc:7` — порог

- [x] 1. Падающий тест: в `parametrize` `test_open_field_overrides` (задача 11) — случаи
  ```python
          (
              [*appearance("plain"), {"name": "events", "variants": ["click"], "results": {"click": {"type": "string"}}}],
              [],
          ),
          (
              [*appearance("plain"), {"name": "events", "variants": ["click"], "results": {"swipe": {"type": "string"}}}],
              [f"overrides «events»: results «swipe» — не из variants {COMPONENTS}"],
          ),
          (
              [
                  {"name": "appearance", "variants": ["plain"], "results": {"plain": {"type": "string"}}},
                  {"name": "events", "variants": []},
              ],
              [f"overrides «appearance»: results только у поля открытого oneOf {COMPONENTS}"],
          ),
  ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает: `assert [] == ['overrides «events»: results
  «swipe» — не из variants …']` и `assert [] == ['overrides «appearance»: results только у поля открытого oneOf …']`.
- [x] 3. Минимальный код: в `_override_messages` (`check_contracts.py:347-348`) после ветки `variants` —
  ```python
          if "results" in item:
              yield from _result_messages(registry, base, prop, item, where)
  ```
  и функция после `_narrowed_variant_messages`:
  ```python
  def _result_messages(
      registry: Registry, base: Contract, prop: dict[str, Json], item: dict[str, Json], where: str
  ) -> Iterator[str]:
      """`results` — у поля открытого `oneOf`, ключи — из `variants` уточнения."""
      target = _field_target(registry, base, prop)
      if target is None or not target.data.get("open"):
          yield f"overrides «{prop['name']}»: results только у поля открытого oneOf {where}"
          return
      for name in item["results"]:
          if name not in item.get("variants", []):
              yield f"overrides «{prop['name']}»: results «{name}» — не из variants {where}"
  ```
  (`ruff check` сообщает `C901` у `_override_messages` — перенести вызов `_result_messages` в `_component_messages`
  циклом по `overrides` с тем же условием). Схема — в `$defs/override/properties` после `variants`:
  ```json
          "results": {
            "description": "Результат вариантов поля открытого oneOf: ключ — вариант из variants, значение — тип, как у элемента массива (docs/project/contracts/format.md, «Компоненты и базовая модель»); поле и ключи проверяет tools/validate.py.",
            "type": "object",
            "minProperties": 1,
            "propertyNames": {
              "$ref": "#/$defs/lowerCamelCaseName"
            },
            "additionalProperties": {
              "$ref": "#/$defs/arrayItems"
            }
          },
  ```
  и в `$defs/override` после `"additionalProperties": false,` —
  ```json
        "dependentRequired": {
          "results": [
            "variants"
          ]
        },
  ```
  `Constructs.kt`: `const val RESULTS = "results"` после `VARIANTS`; в `overrideKeys` — `RESULTS,`. `format.md`,
  «Компоненты и базовая модель», правило 5 — строка таблицы после `variants`:
  `| `results` | Результат вариантов поля открытого `oneOf`: ключ — вариант из `variants`, значение — `$ref` или `type`, как у `items`. |`
  (ширину колонок выровнять); в абзаце «`name` обязательно…» после «`variants`, `default` или оба» — «; `results` —
  только вместе с `variants`»; после абзаца об открытом `oneOf` (задача 11):
  ```markdown
     `results` — только у поля открытого `oneOf`: что событие возвращает приложению вместе с `payload` (у `TextField`
     — текущее значение `TextFieldValue`). Варианта нет в `results` — результата нет. Генераторы выпускают по нему
     взаимодействие ([Типы в коде](#типы-в-коде)).
  ```
- [x] 4. Запустить `ruff format`, затем `pytest tests/test_check_contracts.py --no-cov` — зелёный.
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — код выхода 0;
  `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL` (без «генератор не знает «results»»); `fail_under` — по замеру.
- [x] 6. Коммит «Уточнение открытого oneOf записывает результат событий».

### Задача 14: Вывод взаимодействия
- Создать: `kotlin/models/src/commonMain/.../runtime/Interaction.kt` — общий интерфейс
- Изменить: `kotlin/generator/.../linking/Declaration.kt` — `InteractionType`
- Создать: `kotlin/generator/.../emitting/InteractionEmitter.kt` — `sealed interface` взаимодействия
- Изменить: `kotlin/generator/.../emitting/KotlinNames.kt:28-36` — `INTERACTION`
- Изменить: `kotlin/generator/.../emitting/KotlinOutput.kt` — вывод `InteractionType`
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — случай

- [x] 1. Тест: в `KotlinOutputSpec.kt` после случаев задачи 7 —
  ```kotlin
          case(
              arg1 = "взаимодействие — вариант на событие набора, value по results",
              arg2 = listOf(makeTileInteractionDeclaration()),
              arg3 = listOf(makeEntryFile(), makeTileInteractionFile()),
          ),
  ```
  в `KotlinOutputSpecData.kt`:
  ```kotlin
  const val TILE_INTERACTION_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.tile

  import io.github.nakulov.uidesign.runtime.Interaction

  public sealed interface TileInteraction : Interaction {
      public data class Tap(
          override val event: TileGesture.Tap,
          public val `value`: String,
      ) : TileInteraction

      public data class Hold(
          override val event: TileGesture.Hold,
      ) : TileInteraction
  }
  """

  internal fun makeTileInteractionDeclaration(): Declaration {
      val gesture = Name(entity = TILE_ENTITY, simple = TILE_GESTURE_TYPE)
      val value = Field(
          name = Constructs.VALUE,
          type = TypeUse.Primitive(kind = Constructs.STRING),
          isRequired = true,
      )
      return Declaration.InteractionType(
          name = Name(entity = TILE_ENTITY, simple = "TileInteraction"),
          variants = listOf(
              Variant.Data(name = TAP, fields = listOf(makeEventField(gesture, TAP), value)),
              Variant.Data(name = HOLD, fields = listOf(makeEventField(gesture, HOLD))),
          ),
      )
  }

  internal fun makeTileInteractionFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/components/tile/TileInteraction.kt",
          text = TILE_INTERACTION_TEXT,
      )
  }

  private fun makeEventField(gesture: Name, variant: String): Field {
      return Field(
          name = "event",
          type = TypeUse.Declared(name = gesture, variant = variant),
          isRequired = true,
          isOverride = true,
      )
  }
  ```
- [x] 2. Минимальный код. `runtime/Interaction.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.uidesign.core.event.Event

  /**
   * Взаимодействие пользователя с компонентом (docs/project/contracts/format.md, «Типы в коде»): событие из набора
   * компонента и результат по `results`. Генератор выпускает `sealed`-наследника на компонент с событиями; реализация
   * компонента отправляет его приложению.
   */
  interface Interaction {
      val event: Event
  }
  ```
  `Declaration.kt` — после `OpenType`:
  ```kotlin
      // Взаимодействие с реализацией (format.md, «Типы в коде»): вариант на вариант набора, поля `event` и `value`.
      data class InteractionType(
          override val name: Name,
          val variants: List<Variant.Data>,
      ) : Declaration
  ```
  `KotlinNames.kt` — в `companion object` после `CUSTOM_CLASS`: `const val INTERACTION = "Interaction"`.
  `InteractionEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Variant

  // Взаимодействие → `sealed interface <Реализация>Interaction : Interaction` с вариантом на событие набора
  // (format.md, «Типы в коде»): в JSON не записывается — без сериализатора и `@SerialName`.
  internal class InteractionEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
      private val fields: FieldCode,
  ) {

      fun getType(declaration: Declaration.InteractionType): TypeSpec {
          val interaction = names.getClassName(declaration.name)
          val builder = TypeSpec.interfaceBuilder(interaction)
              .addModifiers(KModifier.SEALED)
              .addSuperinterface(names.getRuntimeClass(KotlinNames.INTERACTION))
          declaration.variants.forEach { variant -> builder.addType(getVariant(interaction, variant)) }
          return builder.build()
      }

      private fun getVariant(interaction: ClassName, variant: Variant.Data): TypeSpec {
          val constructor = FunSpec.constructorBuilder()
          val builder = TypeSpec.classBuilder(KotlinNames.toPascal(variant.name))
              .addModifiers(KModifier.DATA)
              .addSuperinterface(interaction)
          variant.fields.forEach { field ->
              constructor.addParameter(fields.getParameter(field))
              val property = PropertySpec.builder(field.name, types.getFieldType(field))
                  .initializer(KotlinNames.NAME_FORMAT, field.name)
              if (field.isOverride) {
                  property.addModifiers(KModifier.OVERRIDE)
              }
              builder.addProperty(property.build())
          }
          return builder.primaryConstructor(constructor.build())
              .build()
      }
  }
  ```
  `KotlinOutput.kt` — поле после `opens`:
  ```kotlin
      private val interactions = InteractionEmitter(
          names = names,
          types = types,
          fields = fields,
      )
  ```
  в `getTypes` — `is Declaration.InteractionType -> listOf(interactions.getType(declaration))`.
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — зелёный.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check`, `kotlin/gradlew -p kotlin :models:check` — зелёный.
- [x] 5. Коммит «Генератор выводит взаимодействие компонента».

### Задача 15: Связывание взаимодействия
- Изменить: `kotlin/generator/.../linking/ContractGraph.kt:70-80` — ссылки `results` в графе
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt` — `makeSubsetTypes`, `makeInteraction`
- Изменить: `kotlin/generator/src/test/.../linking/LinkerSpec.kt`, `LinkerSpecData.kt` — `results` у `Tile`

- [x] 1. Падающий тест: в `LinkerSpecData.kt` константа `const val TILE_OFFSET_TYPE = "TileOffset"`. В
  `makeGestureSources` источник `Tile` убран из `listOf(…)`, список склеивается через `+` (без spread — detekt
  `SpreadOperator`): `listOf(…) + makeTileSources() + makeGestureOwnerSource(id = "$DOT_ENTITY/$DOT_TYPE", variantsConsumer = {})`.
  В `makeGestureDeclarations` список делится после `UnionType` набора `Tile`:
  `listOf(…) + makeTileInteractionDeclarations() + listOf(…)`, порядок объявлений прежний.
  Новые функции (функции данных — до 40 строк, KT-FUN-7):
  ```kotlin
  // `Tile` с `results` и `TileOffset`, достижимый только через `results`.
  private fun makeTileSources(): List<ContractSource> {
      return listOf(
          makeGestureOwnerSource(
              id = "$TILE_ENTITY/$TILE_TYPE",
              variantsConsumer = { add(TAP) },
              overrideConsumer = {
                  putJsonObject(key = Constructs.RESULTS) {
                      putJsonObject(key = TAP) { put(key = Constructs.REF, value = TILE_OFFSET_TYPE) }
                  }
              },
          ),
          makeSource(id = "$TILE_ENTITY/$TILE_OFFSET_TYPE") { put(key = Constructs.TYPE, value = Constructs.INTEGER) },
      )
  }

  // Взаимодействие `Tile` с `value` по `results` и его тип; у пустого набора `Dot` взаимодействия нет.
  private fun makeTileInteractionDeclarations(): List<Declaration> {
      val offset = Name(entity = TILE_ENTITY, simple = TILE_OFFSET_TYPE)
      return listOf(
          Declaration.InteractionType(
              name = Name(entity = TILE_ENTITY, simple = "${TILE_TYPE}Interaction"),
              variants = listOf(
                  Variant.Data(
                      name = TAP,
                      fields = listOf(
                          makeTileEventField(),
                          Field(
                              name = Constructs.VALUE,
                              type = TypeUse.Declared(name = offset),
                              isRequired = true,
                          ),
                      ),
                  ),
              ),
          ),
          Declaration.NamedType(
              name = offset,
              kind = Constructs.INTEGER,
              bounds = Bounds(),
          ),
      )
  }

  private fun makeTileEventField(): Field {
      val subset = Name(entity = TILE_ENTITY, simple = "$TILE_TYPE$GESTURE_TYPE")
      return Field(
          name = "event",
          type = TypeUse.Declared(name = subset, variant = TAP),
          isRequired = true,
          isOverride = true,
      )
  }
  ```
  `makeGestureOwnerSource` — параметр `overrideConsumer: JsonObjectBuilder.() -> Unit = {}` (импорт
  `kotlinx.serialization.json.JsonObjectBuilder`), вызов `overrideConsumer()` в `buildJsonObject` после
  `putJsonArray(…VARIANTS…)`. В `LinkerSpec.kt` имя случая: «…, пустой набор, взаимодействие с value по results».
  Порядок в `makeGestureDeclarations` — по идентификаторам: `Dot`, `DotGesture`, `Tile`, `TileGesture`,
  `TileInteraction`, `TileOffset`, `Component`, `Gesture`.
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — падает: в фактическом списке нет
  `InteractionType` и `NamedType` `TileOffset`.
- [x] 3. Минимальный код. `ContractGraph.kt` — в `findRefs` (`:74`):
  ```kotlin
          val nodes = findFieldNodes(source) +
              findResultNodes(source) +
              listOfNotNull(root.findChild(Constructs.VALUE_TYPE)) +
              elements
  ```
  и функция после `findFieldNodes`:
  ```kotlin
      // Тип результата в `results` уточнения: достижим, как тип поля (format.md, «Компоненты и базовая модель»).
      private fun findResultNodes(source: ContractSource): List<Node> = source.root
          .getChildren(Constructs.OVERRIDES)
          .mapNotNull { item -> item.findChild(Constructs.RESULTS) }
          .flatMap { results -> results.keys.mapNotNull { variant -> results.findChild(variant) } }
  ```
  `DeclarationLinker.kt` — константы файла `private const val INTERACTION_SUFFIX = "Interaction"`,
  `private const val EVENT_FIELD = "event"`. В `findNarrowedTypes` (задача 8) ветку `else` — вызов
  `makeSubsetTypes(owner = source, open = open, override = override)` вместо `listOf(makeSubset(…))`; новые функции:
  ```kotlin
      // У набора с вариантами — взаимодействие; у пустого (`BadgeEvent`) — нет.
      private fun makeSubsetTypes(
          owner: ContractSource,
          open: Name,
          override: Node,
      ): List<Declaration> {
          val subset = makeSubset(
              owner = owner,
              open = open,
              override = override,
          )
          val interaction = subset.variants
              .takeIf { variants -> variants.isNotEmpty() }
              ?.let { variants ->
                  makeInteraction(
                      owner = owner,
                      subset = subset.name,
                      override = override,
                      variants = variants.map { variant -> variant.name },
                  )
              }
          return listOfNotNull(subset, interaction)
      }

      // Взаимодействие (format.md, «Типы в коде»): вариант на событие набора — поле `event`, по `results` — `value`.
      private fun makeInteraction(
          owner: ContractSource,
          subset: Name,
          override: Node,
          variants: List<String>,
      ): Declaration.InteractionType {
          val results = override.findChild(Constructs.RESULTS)
          return Declaration.InteractionType(
              name = Name(entity = owner.entity, simple = "${owner.name}$INTERACTION_SUFFIX"),
              variants = variants.map { variant ->
                  val event = Field(
                      name = EVENT_FIELD,
                      type = TypeUse.Declared(name = subset, variant = variant),
                      isRequired = true,
                      isOverride = true,
                  )
                  val value = results?.findChild(variant)
                      ?.let { result ->
                          Field(
                              name = Constructs.VALUE,
                              type = resolver.getType(owner, result),
                              isRequired = true,
                          )
                      }
                  Variant.Data(name = variant, fields = listOfNotNull(event, value))
              },
          )
      }
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — зелёный.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — зелёный.
- [x] 6. Коммит «Генератор связывает взаимодействие с результатами событий».

### Задача 16: Результаты событий `TextField`
- Изменить: `contracts/components/textField/TextField.json` — `results` у уточнения `events`
- Изменить: `contracts/core/event/README.md:33-35` — что возвращают события `TextField`
- Изменить: `docs/project/contracts/format.md` — «Типы в коде»: взаимодействие `Interaction`

Тест: не применим — правка контракта и документации; проверка — `validate.py` и `kotlin build` (компилируется
`TextFieldInteraction`).
- [x] 1. В уточнении `events` контракта `TextField.json` (задача 5) после `variants` —
  ```json
        "results": {
          "change": {
            "$ref": "TextFieldValue"
          },
          "submit": {
            "$ref": "TextFieldValue"
          },
          "focus": {
            "$ref": "TextFieldValue"
          },
          "unfocus": {
            "$ref": "TextFieldValue"
          }
        }
  ```
  (у `variants` — запятая после `]`).
- [x] 2. `contracts/core/event/README.md:33-35` — заменить абзац:
  ```markdown
  `change`, `submit`, `focus` и `unfocus` поддерживает только `TextField`. Вместе с `payload` обработчик получает текущее
  значение поля (`TextFieldValue`): его задаёт `results` уточнения `events` в контракте `TextField`, а генератор
  выпускает взаимодействие `TextFieldInteraction.Change(event, value)`
  ([Типы в коде](../../../docs/project/contracts/format.md#типы-в-коде)). У остальных событий результата нет: данные — в
  `payload`.
  ```
  и `format.md`, «Типы в коде», после абзаца о наборах (задача 10):
  ````markdown
  У реализации с непустым набором — взаимодействие `sealed interface <Реализация>Interaction : Interaction`
  (`Interaction` — в `runtime`): вариант на вариант набора, поле `event` — событие набора, `value` — результат по
  `results`. Реализация компонента отправляет взаимодействие приложению.

  ```kotlin
  sealed interface TextFieldInteraction : Interaction {
      data class Change(override val event: TextFieldEvent.Change, val value: TextFieldValue) : TextFieldInteraction
  }

  sealed interface TextInteraction : Interaction {
      data class Click(override val event: TextEvent.Click) : TextInteraction
  }
  ```
  ````
- [x] 3. Запустить `python3 tools/sync.py` — `samples/` не меняются (`results` в образец не попадает);
  `python3 tools/validate.py` — код выхода 0.
- [x] 4. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; в
  `kotlin/models/build/generated/contracts/commonMain/.../components/textfield/TextFieldInteraction.kt` — четыре
  варианта с `value: TextFieldValue`.
- [x] 5. Коммит «TextField возвращает значение поля с событиями».

### Приёмка
- [x] Запустить `ruff format --check` — код выхода 0
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `pytest` — код выхода 0
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `TextFieldInteraction` с `value`, `TextInteraction.Click` без `value`, у `Badge`
  взаимодействия нет
- [x] Крайние случаи обработаны: `results` не из `variants` и у поля не открытого `oneOf` — ошибки (задача 13); тип
  только из `results` достижим (задача 15)
- [x] Последний блок: критерии цели из «Обзора» — по пунктам
- [x] Документация: `format.md`, `contracts/core/event/README.md` — обновлены в задачах 13 и 16

## Открыто
- Документация плагина (`figma-plugin/src/documentation.ts:190`) у `Badge` покажет `events ()`, у остальных — список
  событий в строке «Базовая модель»: оставить или завести задачу на плагин — пользователь, после PR 2 (плагин в этой
  задаче не трогаем).
<!-- Дошёл до этого места — остановись и спроси. -->

## После завершения
- Ручная проверка в Figma: `python3 tools/bundle.py`, плагин — документация `Badge` и `TextField`: строка «Базовая
  модель» с событиями; решение — по «Открыто».
