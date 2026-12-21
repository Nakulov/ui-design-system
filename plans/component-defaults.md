# Значения по умолчанию у общих полей

**Цель:** простой компонент описывается без `layout`, `padding` и `appearance`: значения по умолчанию заданы в контрактах, плагин Figma дополняет ими модели.
**Архитектура:** значения по умолчанию — существующими средствами формата: `default` у `Component.padding` и `Layout.position`, `overrides.default` у `layout` и `appearance` компонентов. Плагин один раз при загрузке набора дополняет модели набора по контрактам (`defaults.ts`), и все читатели модели — отрисовка, сборка компонентов, документация — получают полную модель. Схема, валидатор и Python не меняются.
**Стек:** JSON-контракты, `tools/sync.py` и `tools/validate.py` (Python), плагин Figma на TypeScript (esbuild).

---

## Ограничения
- Не трогать: `schemas/contract.schema.json`, `tools/` — формат и валидатор уже поддерживают `default` и `overrides.default` (#378); `tools/registry/contracts.py:187` `narrowed` и `tests/test_samples.py:44,54` — генератор образцов уже пропускает `default` из `overrides` в `min.json`.
- Не трогать: явные `layout`, `padding`, `appearance` в пресетах, демонстрациях, именованных образцах и документации — решение груминга, не чистим.
- Не заводить модульные тесты плагина — своя инфраструктура, задача #379.
- Не ставить статус `released` — CTR-FILE-2.
- Не трогать прочие запасные значения в `render.ts` (`axis.gap ?? "zero"`, `grid.rowGap ?? "zero"`, `pager.initialPage ?? 0`, `model.lines ?? "single"` и др.) — на груминге в задачу взяты только `contentPadding`, `clip`, `pressed`; остальное — отдельной задачей с согласия.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: значения по умолчанию у полей базовой модели в контрактах и дополнение моделей по контрактам в плагине Figma.
- Какую проблему решает, что даёт: `Text` и другие простые компоненты не повторяют одинаковые `layout`, `padding`, `appearance` ни в JSON, ни в будущем коде платформ (`override val padding: Padding = …`).
- Как встраивается: контракт → `sync.py` → `min.json` без полей с `default` → `validate.py` → `bundle.py` (модели как в файлах) → `withDefaults` при загрузке набора в плагине (полная модель только в памяти) → `render.ts`, `components.ts`, `documentation.ts`.
- Критерии цели:
  - `Component.padding` по умолчанию `{ "all": "zero" }`, `Layout.position` — `flow`;
  - `layout` по умолчанию: `Badge`, `Container`, `Image`, `Pressable` — `hug` × `hug`; `ScrollList` — `fill` × `fill`; `Text`, `TextField` — `fill` × `hug`;
  - `appearance` по умолчанию `{ "plain": {} }` у `Badge`, `Container`, `Image`, `ScrollList`, `Text`; у `Pressable` и `TextField` — без значения;
  - `min.json` семи компонентов и `Layout` — без полей со значением по умолчанию; `validate.py` проходит;
  - плагин дополняет модели набора по контрактам; точечные значения по умолчанию `contentPadding`, `clip`, `pressed`/`disabled` из `render.ts` убраны;
  - в Figma: `Text` — `fill` × `hug` без отступов и фона, `ScrollList` — `fill` × `fill`, `Pressable` — `hug` × `hug`, `TextField` — `fill` × `hug`; страницы собираются без новых предупреждений, существующие макеты не изменились;
  - `bundleFormat` повышен: старый плагин не открывает набор с неполными моделями, а просит обновиться.

## Контекст
- Задействованные файлы:
  - `contracts/core/component/Component.json` — поля базовой модели, `padding` без `default`;
  - `contracts/core/layout/Layout.json` — `position` без `default`;
  - `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/<Имя>.json` — `overrides` только с `variants` у `appearance`;
  - `figma-plugin/src/code.ts:93` — единственная точка загрузки набора в основном потоке;
  - `figma-plugin/src/render.ts:17-24` (`Plain`), `:54` (`States`), `:706` (`clip`), `:966`, `:1603` (`pressed`/`disabled` → `default`), `:1013`, `:1075`, `:1145` (`contentPadding ?? { all: "zero" }`);
  - `figma-plugin/src/components.ts:128` — `Object.entries(body.appearance)` образца, `:217` — `layout.width.sizing` образца; `figma-plugin/src/documentation.ts:177` — `layout.width.sizing` примера: без дополнения при загрузке упали бы или выбрали неверную ширину;
  - `figma-plugin/src/bundle.ts:18` — тип `Override` уже с `default`, `:21` — `Contract`, `:50` — `Bundle`, `:89` `Preset.variants`, `:109` `Element`;
  - `contracts/core/component/README.md:116`, `contracts/core/layout/README.md:101,107` — тексты об обязательности.
- Паттерны: модели записаны по «Запись значений» (`docs/project/contracts/format.md`): компонент — обёртка `{ "<Имя>": { … } }`, ссылка на `base` — обёртка реализации, ссылка на конкретный компонент — без обёртки, `oneOf` — строка или объект с одним ключом. В наборе `$ref` и `extends` — идентификаторы (`tools/bundling/collect.py:43`).
- Зависимости: банка для TypeScript нет — код плагина по образцам `render.ts` (комментарии `/** … */` по-русски со ссылкой на документ, `type` вместо `interface`, двойные кавычки). JSON — по `docs/project/contracts/format.md`, отступ 2, массивы и объекты развёрнуты, как в соседних контрактах.

## Структура файлов
PR 1 — плагин дополняет модели набора:
- Создать: `figma-plugin/src/defaults.ts` — дополнение моделей набора значениями по умолчанию из контрактов; вход: `withDefaults(bundle: Bundle): Bundle`
- Изменить: `figma-plugin/src/code.ts:93` — набор дополняется при загрузке
- Изменить: `figma-plugin/src/render.ts:17-24,54,706,959-967,1013,1075,1145,1603` — без точечных значений по умолчанию
- Изменить: `figma-plugin/src/render.ts:1478` — `fieldFits`: своё состояние кнопки очистки — только отличное от `default`
- Изменить: `docs/project/figma/render.md` — правило «Значения по умолчанию» в «Общих правилах»
- Изменить: `docs/project/architecture/figma-plugin.md` — строка `defaults.ts` в таблице файлов

PR 2 — общие значения по умолчанию в базовой модели (≈ 14 файлов):
- Изменить: `contracts/core/component/Component.json:23-28` — `padding` по умолчанию `{ "all": "zero" }`
- Изменить: `contracts/core/layout/Layout.json:23-28` — `position` по умолчанию `flow`
- Изменить: `contracts/core/component/README.md:116`, `contracts/core/layout/README.md:107`, `contracts/core/padding/README.md:52` — тексты об обязательности
- Изменить (порождённые `sync.py`): `contracts/core/layout/samples/min.json`, `contracts/components/*/samples/min.json` семи компонентов — без `padding` и `position`
- Изменить: `spec-versions.json` — `bundleFormat` 0.17 → 0.18: с этого блока `min.json` без обязательных прежде полей

PR 3 — значения по умолчанию компонентов (≈ 16 файлов):
- Изменить: `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/<Имя>.json:5-12` — `overrides`: `layout`, у пяти — `appearance` по умолчанию
- Изменить: `contracts/core/layout/README.md:101`, `contracts/core/appearance/README.md:113` — где заданы значения по умолчанию
- Изменить (порождённые `sync.py`): `contracts/components/*/samples/min.json` семи компонентов — без `layout`, у пяти — без `appearance`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — значения по умолчанию в контрактах через `default` и `overrides.default`, плагин дополняет модель по контракту. Изменено при плане: дополнение — один раз при загрузке набора (`code.ts:93`), а не на входе отрисовки: модели образцов читают и до отрисовки — `components.ts:128,217`, `documentation.ts:177` (решение пользователя, 2026-12-21).
- Решения:
  - размеры — `overrides.default` у всего `layout`: передан `layout` — обе оси указываются явно (груминг);
  - `position` — `default` у `Layout.position`, а не в `Component`: поля `position` в `Component` нет, а `default` у `Component.layout` без `width`/`height` невозможен (`format.md:253-255`);
  - PR 1 — плагин раньше контрактов: дополнение уже работает на существующих `default` (`contentPadding`, `clip`, `gap`, `defaultsTo` у `pressed`/`disabled`), и после PR 2 и PR 3 плагин сразу рисует модели без общих полей;
  - читатель, который различает «поле передано» и «поле взяло значение по умолчанию», после дополнения видит все поля: `fieldFits` (`render.ts:1478`) считает своим состоянием кнопки очистки только дерево, отличное от `default` (ревью плана); других таких мест в `render.ts`, `components.ts`, `documentation.ts`, `presets.ts`, `samples.ts` нет;
  - контракты — двумя блоками по смыслу: общее в базовой модели (PR 2), затем значения компонентов (PR 3); одним блоком — 22 файла, сверх лимита (ревью плана);
  - `bundleFormat` повышается в PR 2 — первом блоке, после которого в `min.json` нет прежде обязательных полей (`docs/project/architecture/bundle.md`, «Совместимость»): старый плагин на `min.json` без `padding` и `layout` упал бы, новая версия даёт ему сообщение «обновите плагин»; типы `bundle.ts` не меняются — `Override.default` уже есть.
- Как вписывается в систему: набор в памяти плагина — полные модели; файлы и `bundle.json` — как в репозитории. Компонент не из набора, `preset`, чужой вариант и значение не того вида остаются как есть; обязательное поле без значения по умолчанию не трогается — его ловит `validate.py`.
- Обратная совместимость: нужна для моделей — прежние модели с явными полями валидны и рисуются как раньше; для набора — нет: `bundleFormat` 0.18, старый плагин просит обновиться.
- Запасной: дополнение на входе отрисовки (`Renderer.draw`) и вызовы в `components.ts:127`, `documentation.ts:176` — переходим, если дополнение всего набора при загрузке заметно замедляет открытие набора.
- Отклонено:
  - уточнение вложенных полей `layout` в `overrides` — в Kotlin общий `Layout` не держит разные значения по умолчанию, нужен класс на компонент (груминг);
  - значения по умолчанию у `width`/`height` в `Layout` — одно на всех, `Text` с `layout: { height }` молча получил бы `hug` (груминг);
  - дополнение моделей в `bundle.py` — модель не из набора пришлось бы дополнять заново (груминг);
  - дополнение только на входе отрисовки — три точки вызова, каждый новый читатель модели должен помнить о дополнении (при плане).

## Технические детали
- Структуры данных и изменения: в наборе `Contract.properties` — массив свойств `{ name, type?, $ref?, items?, required, default?, defaultsTo? }`, `Contract.oneOf` — элементы `{ $ref?, type?, name?, inline? }`; `extends` — идентификатор базовой модели, `overrides` — `Override[]`.
- Параметры и форматы: значение по умолчанию копируется (`JSON.parse(JSON.stringify(…))`), чтобы модели не делили объекты с контрактом; `defaultsTo` — копия уже дополненного соседнего значения.
- Поток обработки `withDefaults`:
  - модели: `samples`, `screens`, `presets[*].variants[*].model`, `documentation[*].model` и `documentation[*].holes[*].sample`;
  - обёртка `{ "<Имя>": … }` с одним ключом — компонент по имени среди контрактов с `extends`; иначе как есть (образец `Layout` — объект без обёртки — тоже как есть);
  - компонент: свойства базовой модели (`default` из `overrides` заменяет `default` поля), затем собственные;
  - объект: сначала каждое свойство — переданное дополняется вглубь, отсутствующее с `default` получает копию `default`, тоже дополненную; затем отсутствующее с `defaultsTo` — копию соседа;
  - значение: `array` — по `items`; `$ref` на `base` — обёртка реализации; на `object` с `extends` — компонент без обёртки; на `object` — объект; на `oneOf` — вариант (объект с одним ключом — данные по типу элемента; имя элемента — `name`, без него — имя контракта; элементы `inline` — строки, не дополняются); остальное как есть.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин дополняет модели набора значениями по умолчанию из контрактов
  - [x] Задача 1: Дополнение моделей набора при загрузке
  - [x] Задача 2: Отрисовка без точечных значений по умолчанию
  - [x] Приёмка
- PR 2: общие значения по умолчанию в базовой модели
  - [x] Задача 3: Общие значения по умолчанию в `Component` и `Layout`
  - [x] Задача 4: Версия формата набора
  - [x] Приёмка
- PR 3: значения по умолчанию компонентов
  - [x] Задача 5: Значения по умолчанию компонентов в `overrides`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` — сценарий в «После завершения» в конце плана.

## PR 1: плагин дополняет модели набора значениями по умолчанию из контрактов
**Объём:** `figma-plugin/src/defaults.ts`, `code.ts`, `render.ts`, `docs/project/figma/render.md`, `docs/project/architecture/figma-plugin.md`; ≈ 5 файлов

### Задача 1: Дополнение моделей набора при загрузке
- Создать: `figma-plugin/src/defaults.ts` — дополнение моделей набора значениями по умолчанию из контрактов
- Изменить: `figma-plugin/src/code.ts:2,93` — импорт и вызов `withDefaults`
- Изменить: `docs/project/figma/render.md:36-43` — правило 8 «Значения по умолчанию»
- Изменить: `docs/project/architecture/figma-plugin.md:15` — строка `defaults.ts`

Тест: не применим — модульных тестов плагина нет (#379); проверка — `typecheck`, `build` и сборка в Figma (приёмка, «После завершения»).

- [x] 1. Создать `figma-plugin/src/defaults.ts`:
  ```ts
  // Дополнение моделей набора значениями по умолчанию из контрактов (docs/project/figma/render.md, «Общие правила»).
  import type { Bundle, Contract, Element, Id, Preset } from "./bundle";

  /** Тип значения: свойство, элемент массива (`items`) или элемент `oneOf` (docs/project/contracts/format.md, «Свойства»). */
  type TypeRef = { type?: string; $ref?: Id; items?: TypeRef };
  /** Свойство объекта (docs/project/contracts/format.md, «Свойства»). */
  type Property = TypeRef & { name: string; required: boolean; default?: unknown; defaultsTo?: string };
  /** Элемент `oneOf` (docs/project/contracts/format.md, «Композиция типов»). */
  type Variant = TypeRef & { name?: string; inline?: boolean };
  type Json = Record<string, unknown>;

  /**
   * Набор, в моделях которого — образцах, демо-экранах, вариантах пресетов и элементах документации — отсутствующие поля
   * взяли `default` и `defaultsTo` своих контрактов, поля базовой модели — `default` из `overrides` компонента
   * (docs/project/contracts/format.md, «Свойства» и «Компоненты и базовая модель»). Исходный набор не меняется.
   */
  export function withDefaults(bundle: Bundle): Bundle {
    const filler = new Filler(bundle.contracts);
    const each = <T>(items: Record<string, T>, fill: (item: T) => T): Record<string, T> =>
      Object.fromEntries(Object.entries(items).map(([key, item]) => [key, fill(item)]));
    return {
      ...bundle,
      samples: each(bundle.samples, (model) => filler.entry(model)),
      screens: each(bundle.screens, (model) => filler.entry(model)),
      presets: each(bundle.presets, (preset: Preset) => ({
        ...preset,
        variants: preset.variants.map((item) => ({ ...item, model: filler.entry(item.model) })),
      })),
      documentation: each(bundle.documentation, (element: Element) => ({
        holes: each(element.holes, (hole) => ({ ...hole, sample: filler.entry(hole.sample) })),
        model: filler.entry(element.model),
      })),
    };
  }

  /**
   * Дополняет значения по контрактам набора. Незнакомое — обёртка без контракта (в том числе `preset`), чужой вариант,
   * значение не того вида — остаётся как есть; обязательное поле без значения по умолчанию не трогается: его ловит
   * `validate.py`.
   */
  class Filler {
    /** Компоненты — реализации базовой модели — по имени: имя — ключ обёртки в модели. */
    private readonly components: Map<string, Contract>;

    constructor(private readonly contracts: Record<Id, Contract>) {
      this.components = new Map(Object.values(contracts).filter((contract) => contract.extends).map((contract) => [contract.name, contract]));
    }

    /** Обёртка компонента `{ "<Имя>": { … } }` (docs/project/contracts/format.md, «Запись значений»). */
    entry(value: unknown): unknown {
      if (!isObject(value)) return value;
      const keys = Object.keys(value);
      const contract = keys.length === 1 ? this.components.get(keys[0]) : undefined;
      return contract ? { [keys[0]]: this.component(value[keys[0]], contract) } : value;
    }

    /** Модель компонента без обёртки: поля базовой модели с `default` из `overrides`, затем собственные свойства. */
    private component(value: unknown, contract: Contract): unknown {
      const base = contract.extends ? this.contracts[contract.extends] : undefined;
      const overrides = new Map((contract.overrides ?? []).map((item) => [item.name, item]));
      const inherited = ((base?.properties as Property[] | undefined) ?? []).map((prop) => {
        const override = overrides.get(prop.name);
        return override && "default" in override ? { ...prop, default: override.default } : prop;
      });
      return this.object(value, [...inherited, ...((contract.properties as Property[] | undefined) ?? [])]);
    }

    /** Объект: отсутствующее свойство берёт копию `default`, затем `defaultsTo` — копию соседа; значения дополняются вглубь. */
    private object(value: unknown, properties: Property[]): unknown {
      if (!isObject(value)) return value;
      const result: Json = { ...value };
      for (const prop of properties) {
        if (prop.name in result) result[prop.name] = this.value(result[prop.name], prop);
        else if ("default" in prop) result[prop.name] = this.value(copy(prop.default), prop);
      }
      for (const prop of properties) {
        if (!(prop.name in result) && prop.defaultsTo !== undefined && prop.defaultsTo in result) {
          result[prop.name] = copy(result[prop.defaultsTo]);
        }
      }
      return result;
    }

    /** Значение по типу: массив — по `items`, ссылка — по виду контракта; примитив и перечисление — как есть. */
    private value(value: unknown, type: TypeRef): unknown {
      const items = type.items;
      if (type.type === "array") return Array.isArray(value) && items ? value.map((item) => this.value(item, items)) : value;
      const contract = type.$ref ? this.contracts[type.$ref] : undefined;
      if (!contract) return value;
      if (contract.type === "base") return this.entry(value);
      if (contract.type === "object") {
        return contract.extends ? this.component(value, contract) : this.object(value, (contract.properties as Property[] | undefined) ?? []);
      }
      if (contract.type === "oneOf") return this.variant(value, contract);
      return value;
    }

    /** Вариант `oneOf`: строка — вариант без данных; объект с одним ключом — данные по типу элемента (docs/project/contracts/format.md, «Композиция типов»). */
    private variant(value: unknown, contract: Contract): unknown {
      if (!isObject(value) || Object.keys(value).length !== 1) return value;
      const [name, inner] = Object.entries(value)[0];
      const item = ((contract.oneOf as Variant[] | undefined) ?? []).find((element) =>
        !element.inline && (element.name ?? (element.$ref ? this.contracts[element.$ref]?.name : undefined)) === name);
      return item ? { [name]: this.value(inner, item) } : value;
    }
  }

  function isObject(value: unknown): value is Json {
    return typeof value === "object" && value !== null && !Array.isArray(value);
  }

  /** Копия значения JSON: подставленное значение не делит объекты с контрактом и соседним свойством. */
  function copy<T>(value: T): T {
    return JSON.parse(JSON.stringify(value)) as T;
  }
  ```
- [x] 2. В `figma-plugin/src/code.ts` подключить дополнение при загрузке:
  - строка 2 — после неё добавить импорт:
    ```ts
    import { withDefaults } from "./defaults";
    ```
  - строка 93 `bundle = result.bundle;` заменить на:
    ```ts
    // Модели набора — полные: отсутствующие поля взяли значения по умолчанию (docs/project/figma/render.md, «Общие правила»).
    bundle = withDefaults(result.bundle);
    ```
- [x] 3. В `docs/project/figma/render.md` после правила 7 «Значения экземпляра» (строки 38-43) добавить правило 8:
  ```md
  8. **Значения по умолчанию.** При загрузке набора плагин дополняет его модели — образцы, демо-экраны, варианты
     пресетов и элементы документации — по контрактам набора: отсутствующее поле берёт `default` или `defaultsTo`, поле
     базовой модели — `default` из `overrides` компонента ([Свойства](../contracts/format.md#свойства),
     [Компоненты и базовая модель](../contracts/format.md#компоненты-и-базовая-модель)). Отрисовка, сборка компонентов
     и документация читают полную модель; файлы и набор не меняются. Незнакомое — компонент без контракта, `preset`,
     чужой вариант — остаётся как есть, обязательное поле без значения по умолчанию ловит `tools/validate.py`.
  ```
- [x] 4. В `docs/project/architecture/figma-plugin.md` после строки 13 (файл `bundle.ts` — «типы набора и проверка его версии») добавить:
  ```md
  | `defaults.ts` | дополнение моделей набора значениями по умолчанию из контрактов |
  ```
- [x] 5. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0, ошибок `error TS` нет
- [x] 6. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] 7. Коммит — `defaults.ts`, `code.ts`, `render.md`, `figma-plugin.md` вместе

### Задача 2: Отрисовка без точечных значений по умолчанию
- Изменить: `figma-plugin/src/render.ts:17-24` — `clip` обязателен в `Plain`
- Изменить: `figma-plugin/src/render.ts:54` — `pressed` и `disabled` обязательны в `States`
- Изменить: `figma-plugin/src/render.ts:706,959-967,1013,1075,1145,1603` — без запасных значений
- Изменить: `figma-plugin/src/render.ts:1478` — `fieldFits`: подставленные `pressed`/`disabled` не мешают рисовать поле экземпляром

Тест: не применим — модульных тестов плагина нет (#379); значения приходят из `withDefaults` (задача 1); пропуск в дополнении теперь виден сразу — ошибкой отрисовки, а не молча.

- [x] 1. `render.ts:23` — `clip?: boolean;` заменить на:
  ```ts
    clip: boolean;
  ```
- [x] 2. `render.ts:53-54` — тип `States` заменить на:
  ```ts
  /** Деревья состояний `Pressable`: `pressed` и `disabled` по умолчанию — `default` (contracts/components/pressable/README.md, «Варианты»). */
  type States = { default: Entry; pressed: Entry; disabled: Entry };
  ```
- [x] 3. `render.ts:706` — `frame.clipsContent = plain.clip === true;` заменить на:
  ```ts
      frame.clipsContent = plain.clip;
  ```
- [x] 4. `render.ts:958-968` — комментарий и метод `state` заменить на:
  ```ts
    /**
     * Дерево активного состояния `Pressable`: `pressed` и `disabled` без своих деревьев дополнены копией `default`
     * (docs/project/figma/render.md, «Общие правила»); `pressed` в статичной модели не рисуется, только у корня варианта
     * пресета с осью `state` (docs/project/figma/render.md, «Pressable»). Место дерева — `state` при любом состоянии: слой
     * переиспользуется при смене состояния, узлы с одинаковым `id` сохраняют имя слоя.
     */
    private async state(frame: FrameNode, model: Base, kept: Kept, at: string) {
      const states = model.states as States;
      const active = this.active(model) as keyof States;
      await this.component(states[active], frame, kept, `${at}.states.${active}`, "state");
    }
  ```
- [x] 5. `render.ts:1013`, `:1075`, `:1145` — в каждой из трёх строк
  `this.padding(content, (model.contentPadding as Record<string, unknown> | undefined) ?? { all: "zero" }, \`${at}.contentPadding\`);`
  заменить на:
  ```ts
      this.padding(content, model.contentPadding as Record<string, unknown>, `${at}.contentPadding`);
  ```
- [x] 6. `render.ts:1603` — `const tree = Object.values(enabled ? states.default : states.disabled ?? states.default)[0];` заменить на:
  ```ts
        const tree = Object.values(enabled ? states.default : states.disabled)[0];
  ```
- [x] 7. `render.ts:1478` (`fieldFits`) — строку `if (Object.keys(states).some((key) => key !== "default")) return false;` заменить на:
  ```ts
      // Своё состояние кнопки — дерево, отличное от `default`: без своего `withDefaults` подставил копию `default`
      // (docs/project/figma/render.md, «Общие правила»).
      if (Object.entries(states).some(([key, tree]) => key !== "default" && JSON.stringify(tree) !== JSON.stringify(states.default))) return false;
  ```
- [x] 8. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0, ошибок `error TS` нет
- [x] 9. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] 10. Коммит — `render.ts`

### Приёмка
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, `build/bundle.json` собран (для проверки в Figma)
- [x] Что даёт этот PR — ✋ вручную: не автоматизируется, проверяет человек — проверено: в Figma по `docs/project/figma/check.md` пересобраны компоненты, образцы, экраны и документация на текущих контрактах — без новых предупреждений, макеты не изменились (`ScrollList` без `contentPadding`, `Pressable` без `pressed`/`disabled` — как раньше; `TextField#email` и `TextField#emailEmpty` с кнопкой очистки без своих `pressed`/`disabled` — по-прежнему экземпляры Figma-компонента `TextField`, а не фреймы)
- [x] Крайние случаи обработаны: компонент не из набора и `preset` остаются как есть (`Filler.entry`), образец не компонента (`core/layout/Layout#min`) не дополняется, `defaultsTo` копирует дополненное значение, `fieldFits` не путает подставленные состояния со своими
- [x] Документация: `docs/project/figma/render.md`, `docs/project/architecture/figma-plugin.md` — в задаче 1

## PR 2: общие значения по умолчанию в базовой модели
**Объём:** `contracts/core/component/Component.json`, `README.md`; `contracts/core/layout/Layout.json`, `README.md`, `samples/min.json`; `contracts/core/padding/README.md`; `samples/min.json` семи компонентов; `spec-versions.json`; ≈ 14 файлов

### Задача 3: Общие значения по умолчанию в `Component` и `Layout`
- Изменить: `contracts/core/component/Component.json:23-28` — `padding` с `default`
- Изменить: `contracts/core/layout/Layout.json:23-28` — `position` с `default`
- Изменить: `contracts/core/component/README.md:116` — рекомендация об отступах по умолчанию
- Изменить: `contracts/core/layout/README.md:107` — устаревшее ограничение
- Изменить: `contracts/core/padding/README.md:52` — устаревшее ограничение
- Изменить (`sync.py`): `min.json` семи компонентов и `core/layout/samples/min.json` — без `padding` и `position`

Тест: проверка формата — `validate.py` (правила `default` и образцов `min.json`); правки без логики.

- [x] 1. `Component.json` — свойство `padding` заменить на:
  ```json
      {
        "name": "padding",
        "$ref": "core/padding/Padding",
        "required": true,
        "default": {
          "all": "zero"
        },
        "description": "Внутренние отступы корня компонента"
      },
  ```
- [x] 2. `Layout.json` — свойство `position` заменить на:
  ```json
      {
        "name": "position",
        "$ref": "LayoutPosition",
        "required": true,
        "default": "flow",
        "description": "Положение компонента: в потоке родителя или закреплён относительно него"
      }
  ```
- [x] 3. `contracts/core/component/README.md` — строки 116-117 заменить на:
  ```md
  - Отступов по умолчанию нет: `padding` — `{ "all": "zero" }`. Задавайте отступы в основном у контейнеров: ручная
    подстройка отступов у остальных компонентов нарушает единообразие интерфейса.
  ```
- [x] 4. `contracts/core/layout/README.md` — строку 107 `- Значений по умолчанию в формате пока нет, поэтому \`width\`, \`height\` и \`position\` записаны обязательными.` заменить на:
  ```md
  - `width` и `height` без значений по умолчанию: одно значение на все компоненты не подходит, поэтому `layout` по умолчанию задаёт компонент в `overrides`, а переданный `layout` указывает обе оси. `position` по умолчанию — `flow`.
  ```
- [x] 5. `contracts/core/padding/README.md` — строку 52 `- Значений по умолчанию в формате пока нет, поэтому в \`Component\` поле \`padding\` записано обязательным.` заменить на:
  ```md
  - Значение по умолчанию одно на все компоненты — `{ "all": "zero" }` у `Component.padding`: своих отступов по умолчанию компонент не задаёт.
  ```
- [x] 6. Запустить `python3 tools/sync.py` — код выхода 0; `git status` показывает изменённые `samples/min.json` компонентов и `core/layout` — без `padding` и `position`
- [x] 7. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 8. Коммит — контракты, README и пересозданные `min.json` вместе

### Задача 4: Версия формата набора
- Изменить: `spec-versions.json` — `bundleFormat` 0.17 → 0.18

Тест: не применим — версия формата повышается вручную, проверка его не ловит (`docs/project/contracts/release.md`, «Версия формата набора»); типы `bundle.ts` проверены — `Override.default` уже есть (`bundle.ts:18`).

- [x] 1. `spec-versions.json` — `"bundleFormat": "0.17"` заменить на `"bundleFormat": "0.18"`
- [x] 2. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] 3. Запустить `npm --prefix figma-plugin run build` — код выхода 0 (плагин берёт версию из `spec-versions.json`)
- [x] 4. Коммит — `spec-versions.json`

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, `build/bundle.json` с `"bundleFormat": "0.18"`
- [x] Что даёт этот PR — проверено: `min.json` семи компонентов и `Layout` без `padding` и `position`; в Figma образцы `#min` рисуются без отступов, как раньше — ✋ вручную: часть про Figma проверяет человек
- [x] Крайние случаи обработаны: прежние модели с явными `padding` и `position` валидны (`validate.py`); `max.json` не изменился
- [x] Документация: README `Component`, `Layout`, `Padding` — в задаче 3

## PR 3: значения по умолчанию компонентов
**Объём:** семь контрактов компонентов и их `samples/min.json`; `contracts/core/layout/README.md`, `contracts/core/appearance/README.md`; ≈ 16 файлов

### Задача 5: Значения по умолчанию компонентов в `overrides`
- Изменить: `contracts/components/{badge,container,image,scrollList,text}/<Имя>.json:5-12` — `layout` и `appearance` по умолчанию
- Изменить: `contracts/components/{pressable,textField}/<Имя>.json:5-12` — только `layout` по умолчанию
- Изменить: `contracts/core/layout/README.md:101` — где задан `layout` по умолчанию
- Изменить: `contracts/core/appearance/README.md:113` — где задан `appearance` по умолчанию
- Изменить (`sync.py`): `min.json` семи компонентов — без `layout`, у пяти — без `appearance`

Тест: проверка формата — `validate.py` (`overrides.default` проверяется с #378); правки без логики.

- [x] 1. `Badge.json`, `Container.json`, `Image.json` — массив `overrides` (строки 5-12) заменить на:
  ```json
    "overrides": [
      {
        "name": "layout",
        "default": {
          "width": {
            "sizing": "hug"
          },
          "height": {
            "sizing": "hug"
          }
        }
      },
      {
        "name": "appearance",
        "variants": [
          "plain"
        ],
        "default": {
          "plain": {}
        }
      }
    ],
  ```
- [x] 2. `ScrollList.json` — как в шаге 1, но обе оси `"sizing": "fill"`.
- [x] 3. `Text.json` — как в шаге 1, но `width` — `"sizing": "fill"`, `height` — `"sizing": "hug"`.
- [x] 4. `Pressable.json` — массив `overrides` заменить на:
  ```json
    "overrides": [
      {
        "name": "layout",
        "default": {
          "width": {
            "sizing": "hug"
          },
          "height": {
            "sizing": "hug"
          }
        }
      },
      {
        "name": "appearance",
        "variants": [
          "control"
        ]
      }
    ],
  ```
- [x] 5. `TextField.json` — массив `overrides` заменить на:
  ```json
    "overrides": [
      {
        "name": "layout",
        "default": {
          "width": {
            "sizing": "fill"
          },
          "height": {
            "sizing": "hug"
          }
        }
      },
      {
        "name": "appearance",
        "variants": [
          "focusable"
        ]
      }
    ],
  ```
- [x] 6. `contracts/core/layout/README.md:101` — строку заменить на:
  ```md
  - Значения `layout` по умолчанию задаёт каждый компонент в `overrides` (например, текст — `fill` × `hug`, бейдж — `hug` × `hug`). Передаёте `layout` — указывайте обе оси.
  ```
- [x] 7. `contracts/core/appearance/README.md` — строку 113 `- Значений по умолчанию в формате пока нет, поэтому в \`Component\` поле \`appearance\` записано обязательным.` заменить на:
  ```md
  - Общего значения по умолчанию нет: его задаёт компонент в `overrides` — `{ "plain": {} }` у компонентов с вариантом `plain`; у `Pressable` и `TextField` значения нет, оформление по состояниям передаётся всегда.
  ```
- [x] 8. Запустить `python3 tools/sync.py` — код выхода 0; в `min.json` семи компонентов нет `layout`, у `Badge`, `Container`, `Image`, `ScrollList`, `Text` нет `appearance`
- [x] 9. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 10. Коммит — семь контрактов, README `Layout` и `Appearance`, пересозданные `min.json` вместе

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0, `build/bundle.json` собран
- [x] Что даёт этот PR — проверено: `min.json` семи компонентов без общих полей; в Figma — сценарий «После завершения» — ✋ вручную: сценарий в Figma проверяет человек
- [x] Крайние случаи обработаны: прежние модели с явными `layout`, `padding`, `appearance` валидны (`validate.py`); `Pressable` и `TextField` по-прежнему требуют `appearance`; `max.json` не изменился — `max.json` у `Container` пересоздан `sync.py` (вложенный образец без значений по умолчанию), остальные `max.json` не изменились
- [x] Последний блок: критерии цели из «Обзора» — по пунктам — контрактные критерии проверены (`validate.py`, `bundle.py`, сборка плагина); пункт про Figma — ✋ вручную
- [x] Документация: README `Layout` и `Appearance` — в задаче 5

## Открыто
- Таблица свойств в документации Figma (`documentation.ts:185-192`, `base`) показывает у полей базовой модели только `variants`, а `default` из `overrides` — нет — пользователь — завести задачу в Backlog после слияния (решение груминга: «не показывает — в Backlog»).
<!-- Дошёл до этого места — остановись и спроси. -->

## После завершения
- Ручная проверка в Figma (`docs/project/figma/check.md`), набор `build/bundle.json` из ветки PR 3, файл PluginTest: «Построить компоненты», «Отрисовать образцы», «Отрисовать экраны», «Построить документацию». Ожидание: `Text#min` — `fill` × `hug` без отступов и фона; `ScrollList#min` — `fill` × `fill`; `Pressable#min` — `hug` × `hug`; `TextField#min` — `fill` × `hug`, Figma-компонент `TextField` — общая фиксированная ширина, как раньше; `TextField#email` и `TextField#emailEmpty` с кнопкой очистки — экземпляры Figma-компонента `TextField`, а не фреймы; карточка примера `Text` в документации — широкая (`exampleWide`); новых предупреждений в отчёте нет; существующие образцы, экраны и пресеты не изменились.
- Задача в Backlog: таблица свойств документации Figma показывает `default` из `overrides` (см. «Открыто»).
