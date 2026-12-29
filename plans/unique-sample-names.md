# Имена образцов уникальны в репозитории

**Цель:** образцы называются `<ГлавныйКонтракт><Случай>Sample.json` и `<ГлавныйКонтракт>SampleMin/Max.json`, а ссылка на образец в `docs.json` и `figma.json` и ключ образца в наборе — путь от корня репозитория (README ссылается относительно, CTR-LAYOUT-2).
**Архитектура:** имя сгенерированного образца выводит `generation/samples.py` из `contract.name`; именованные переименовываются `git mv`. Ссылки `sample` в `docs.json` и `figma.json` и ключ `bundle.samples` — одна строка, путь от корня: плагин берёт образец по ссылке как есть, владельца для строк Samples даёт значение `{ owner, model }`.
**Стек:** Python 3 (`tools/`, pytest, ruff), TypeScript плагина Figma (`node --test`, oxlint, oxfmt), JSON данных и схем.

---

## Ограничения
- Не трогать: `kotlin/` — генератор принимает любой `samples/<имя>.json` (`kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/ContractSamples.kt:10`), спеки пересоберёт `kotlin build`; данные тестов генератора (`samples/min.json` в `GeneratorSpecData.kt` и др.) — синтетика, не файлы репозитория.
- Не трогать: `contracts/*/*/demos/` — демонстрации остаются в `lowerCamelCase` (журнал груминга, «Сверка»).
- Не трогать: `tools/bundling/dangling.py` — сравнивает `sample` примера с ключами `samples` как есть (`dangling.py:48`).
- `bundleFormat` повышается в блоке, где меняется набор, вместе с типами `bundle.ts` (`docs/project/architecture/bundle.md`, «Совместимость», п. 3).
- Тесты плагина — только к чистым расчётам без Figma API (TS-TEST-2): группировка и подписи Samples выносятся в `sampleCards.ts`.
- Новый `noqa` / `oxlint-disable` — только с причиной (PY-LINT-7, TS-LINT-2); бейзлайн не пополняется, комментарий бейзлайна у удалённого кода удаляется вместе с ним.
- Блоки PR 3 и PR 4 — в этом порядке: в PR 3 `collect.py` переходно переводит имена из данных в пути, PR 4 этот перевод убирает (согласовано на этапе 2).

## Обзор
- Что реализуется: правило CTR-LAYOUT-3; переименование 57 образцов; ссылки на образцы и ключ набора — путь от корня; значение образца в наборе — `{ owner, model }`; плагин группирует Samples по `owner` и подписывает карточки именем файла.
- Какую проблему решает, что даёт: `min.json` и `max.json` есть у восьми сущностей, `search.json` — у TextField и ScrollList, `icon.json` — у Badge и Image; в поиске, на вкладках IDE и в сообщениях валидатора их не различить.
- Как встраивается: поток тот же — контракт → `sync.py` → `validate.py` → `bundle.py` → плагин; меняются имена, форма ссылок и раздел `samples` набора.
- Критерии цели:
  - в репозитории нет `samples/min.json`, `samples/max.json` и образцов без префикса главного контракта и суффикса `Sample`;
  - ссылки `sample` в `docs.json`, `sample`/`iconSample`/`variants` в `figma.json` — пути от корня; ключи `bundle.samples` — те же пути, значения `{ owner, model }`;
  - `validate.py`, `pytest`, `ruff format --check`, `ruff check`, `typecheck`, `test`, `lint`, `format:check`, `build` плагина, `kotlin build` — зелёные; `updateKotlinAbi` не меняет эталоны;
  - импорт в Figma без ошибок: Samples сгруппированы, подписи `BadgeCountSample`, примеры документации и варианты Badge/TextField/Image собраны.

## Контекст
- Задействованные файлы:
  - `tools/generation/samples.py:24-28` — `required_samples` отдаёт `("min", "max")`; режим и имя файла не разделены
  - `tools/sync.py:24-25` — пишет `samples/<режим>.json`
  - `tools/validation/check_samples.py:28-35,69-89` — имена генерируемых, режим по `path.stem`, проверка `LOWER_CAMEL` имени образца
  - `tools/validation/check_readmes.py:20,80` — своя копия `GENERATED = ("min", "max")`
  - `tools/validation/check_documentation.py:191-208` — `_sample_exists`: ссылка `<имя>` или `<Контракт>#<имя>`
  - `tools/validation/check_figma.py:195-245` — `_sample_messages`, `_sample_path`, `_model`, `_variant_messages`: образец по имени в `samples/` компонента
  - `tools/bundling/collect.py:133-147,180-195` — `_figma`, `_samples` (ключ `<id>#<имя>`), `_section`/`_example` (перевод `<Контракт>#<имя>`)
  - `figma-plugin/src/bundle.ts:59` — `samples: Record<Id, unknown>`
  - `figma-plugin/src/samples.ts:20-22,117-146,204` — `GENERATED`, группировка по `key.split("#")`, подпись `<Компонент>#<образец>`
  - `figma-plugin/src/components.ts:161-168` — `variants(id, …)` берёт `samples[\`${id}#${sample}\`]`
  - `figma-plugin/src/documentation.ts:252` — `samples[example.sample!]`
  - `figma-plugin/src/defaults.ts:24` — дополнение моделей `samples`
  - `schemas/docs.schema.json:66-69`, `schemas/figma.schema.json:50-70` — описания полей образцов
- Паттерны: проверка валидатора — функция `check_*(repo)`, тест на каждое сообщение (`docs/project/README.md`, «Тесты Python»); чистые расчёты плагина с тестом рядом (`render/components/badge/badgeForm.ts` + `badgeForm.test.ts`); `TYPE_CHECKING`-импорт `Path` — как `check_documentation.py:6,14-15`.
- Зависимости: `tools/` — команды → `bundling/` → `validation/` → `generation/` → `registry/` (`docs/project/architecture/README.md`, «Правила»): `check_readmes.py` может импортировать `generation.samples`.
- Связь с Figma: карточка Samples помечена ключом образца (`samples.ts:181`) — при первом импорте после PR 2 и PR 3 карточки пересоздаются (отчёт: удалено N, создано N). Метка `sample` у Figma-компонентов (`components.ts:225,255`) перезаписывается каждым импортом и сравнивается только при переходе Component ↔ Component Set (`components.ts:212,239`), варианты сопоставляются по имени `свойство=значение` — ключи компонентов сохраняются. Журнал груминга («Обработка ошибок») этого не учитывал — уточнено при плане.

## Структура файлов
- Изменить: `tools/generation/samples.py:24-28` — `required_samples` → «режим → имя файла» из `contract.name`; новое `is_generated(path)`
- Изменить: `tests/test_samples.py` — имена сгенерированных, `is_generated`
- Изменить: `tools/sync.py:24-25` — имя файла из `required_samples`
- Изменить: `tools/validation/check_samples.py:28-35,69-89` — режим по имени из `required_samples`, без `LOWER_CAMEL` имени образца
- Изменить: `tests/test_check_samples.py:8,89,100,106-112` — новые имена, именованный в UpperCamelCase
- Изменить: `tools/validation/check_documentation.py:191-208` — PR 1: сгенерированные по `required_samples`; PR 4: ссылка — путь, три сообщения
- Изменить: `tests/test_check_documentation.py` — сгенерированный образец; PR 4 — пути и три сообщения
- Изменить: `tests/test_contracts.py:208` — `TextFieldSampleMin.json`
- Изменить: `tools/validation/check_readmes.py:20,80` — сгенерированные через `is_generated`
- Изменить: `tests/test_check_readmes.py:25` — сгенерированные с новыми именами
- Изменить: `figma-plugin/src/samples.ts` — PR 1: «сгенерирован» по окончанию; PR 3: строки из `sampleRows`
- Изменить: `docs/project/contracts/layout.md` — CTR-LAYOUT-3, примеры
- Изменить: `docs/project/contracts/samples.md`, `docs/project/contracts/files.md` — имена сгенерированных и именованных
- Изменить: `docs/project/figma/check.md:28,40` — временный образец, подписи карточек
- Изменить: `docs/project/architecture/README.md:34` — что обновляет `sync.py`
- Изменить: `docs/project/figma/manifest.md:13,20-21,142,148,154` — ссылка `sample` — путь от корня
- Изменить: `docs/project/figma/figma-json.md:33-35,64,84-85` — ссылки на образцы — путь от корня
- Переименовать: 57 файлов `contracts/*/*/samples/*.json` — 16 сгенерированных (PR 1), 41 именованный (PR 2), без правок содержимого
- Изменить: 8 README `contracts/*/*/docs/README.md` — ссылки «Примеры» на новые имена
- Изменить: 7 `contracts/components/*/docs.json` — ссылки `sample` (PR 2 — новые имена, PR 4 — пути)
- Изменить: 4 `contracts/components/{badge,text,image,textField}/figma.json` — ссылки на образцы (PR 2 — новые имена, PR 4 — пути)
- Изменить: `tools/bundling/collect.py:133-147,180-195` — PR 3: ключ — путь, значение `{ owner, model }`, переходный перевод ссылок; PR 4: перевод убран
- Изменить: `tests/test_collect.py:105,215-222,261-279` — ключи, `owner`, ссылки
- Изменить: `spec-versions.json` — `bundleFormat` 0.20 → 0.21
- Создать: `figma-plugin/src/sampleCards.ts` — строки страницы Samples: образцы компонентов по владельцам, подписи карточек; вход `sampleRows(samples: Record<string, Sample>): SampleRow[]`, `sampleLabel(key: string): string`
- Создать: `figma-plugin/src/sampleCards.test.ts` — группировка, порядок, пропуск core, подписи
- Изменить: `figma-plugin/src/bundle.ts:59,101-102` — тип `Sample`, `samples: Record<string, Sample>`, `ManifestExample.sample?: string`
- Изменить: `figma-plugin/src/defaults.ts:24` — дополнение `sample.model`
- Изменить: `figma-plugin/src/components.ts:146-168` — образец по ссылке как есть, `variants` без `id`
- Изменить: `figma-plugin/src/documentation.ts:252` — `samples[…].model`
- Изменить: `docs/project/architecture/bundle.md` — идентификаторы, структура, «Образцы», «Отображение в Figma», «Манифесты документации»
- Изменить: `docs/project/architecture/figma-plugin.md` — строка `sampleCards.ts`
- Изменить: `schemas/docs.schema.json:66-69`, `schemas/figma.schema.json:50-70` — описания: путь от корня
- Изменить: `tools/validation/check_figma.py:195-245` — ссылка — путь в `samples/` своего компонента, два сообщения
- Изменить: `tests/test_check_figma.py` — пути в проектах, чужой образец

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: решения эпика #483 с заменами из сверки груминга #486 — UpperCamelCase с суффиксом `Sample`, ссылка — путь от корня, значение образца в наборе — `{ owner, model }`.
- Решения:
  - `required_samples` отдаёт «режим → имя файла» (`{"min": "BadgeSampleMin.json"}`), а не путь — почему: `sync.py` строит путь от абсолютного `contract.path`, проверки — от `contract_path` относительно корня; имя подходит обоим (уточнено при плане, журнал: «режим → путь»).
  - `check_readmes.py` узнаёт сгенерированные по окончанию имени — `is_generated` из `generation/samples.py`, а не через `required_samples` — почему: `Repo` проверки README не несёт реестра, а окончание `SampleMin`/`SampleMax` по CTR-LAYOUT-3 однозначно: имя именованного кончается на `Sample` (уточнено при плане).
  - Правила (CTR-LAYOUT-3, `manifest.md`, `figma-json.md`) — в PR 1, данные догоняют в PR 2 и PR 4 — согласовано на этапе 2: иначе PR 2 выходит за лимит.
  - Проверка `LOWER_CAMEL` имени образца удаляется: имя именованного проверяет ревью (журнал груминга, «Архитектура»).
- Как вписывается в систему: `dangling.py` без правок — ключи и ссылки совпадают; Kotlin без правок.
- Обратная совместимость: не нужна — набор с новым `bundleFormat` открывает только новый плагин (bundle.md, «Совместимость»); старые карточки Samples удаляются и создаются заново.
- Запасной: нет — подход утверждён на груминге, расхождений с кодом не нашлось.
- Отклонено:
  - `BadgeMinSample.json` — одно правило без исключения; выбор пользователя на груминге — `BadgeSampleMin.json`
  - ссылка `components/badge/samples/BadgeCountSample` (форма идентификатора) — выбор пользователя: путь совпадает с выводом `git` и поиском IDE
  - полное имя без пути в `figma.json` — две формы ссылки на один файл, после #484 переписывать поиск
  - словарь `sampleOwners` — два словаря с одинаковыми ключами надо держать согласованными
  - ключ `<id>#<имя файла>` — сущность в ключе дважды, перевод ссылок в Python и плагине
  - проверка уникальности имён валидатором — отказ пользователя (эпик #483)

## Технические детали
- Структуры данных и изменения: `bundle.samples` — `{ "<путь от корня>": { "owner": "<id главного контракта>", "model": <модель> } }`.
- Параметры и форматы: имя именованного — `<contract.name><Случай с заглавной>Sample.json`; сгенерированного — `<contract.name>SampleMin.json` / `SampleMax.json`; ссылка — `contracts/<слой>/<сущность>/samples/<имя>.json`.
- Поток обработки: `sync.py` пишет `…SampleMin/Max.json`; `check_samples.py` сверяет их с генератором по режиму из имени; `collect.py` кладёт образцы по пути; плагин рисует Samples по `owner` и берёт модель по ссылке манифеста или `figma.json`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: сгенерированные образцы и правило имён — по CTR-LAYOUT-3
  - [x] Задача 1: Сгенерированные образцы — `<Контракт>SampleMin/Max`
  - [x] Задача 2: Плагин помечает сгенерированный образец по окончанию имени
  - [x] Задача 3: Правило CTR-LAYOUT-3 и ссылки на образцы в документах проекта
  - [x] Приёмка
- PR 2: именованные образцы — `<Контракт><Случай>Sample`
  - [x] Задача 4: Переименовать именованные образцы и ссылки на них
  - [x] Приёмка
- PR 3: образец в наборе — по пути от корня
  - [x] Задача 5: `collect.py` — ключ образца путь, значение `{ owner, model }`
  - [x] Задача 6: Строки страницы Samples — чистый расчёт `sampleCards.ts`
  - [x] Задача 7: Плагин читает образцы нового набора
  - [x] Задача 8: Формат набора и плагина в документах проекта
  - [x] Приёмка
- PR 4: ссылки на образцы в данных — путь от корня
  - [x] Задача 9: Ссылки `sample` в `docs.json` — путь от корня
  - [x] Задача 10: Ссылки на образцы в `figma.json` — путь от корня
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` — сценарий в «После завершения» ниже.
- Комментарий в #484: ссылки на образцы — путь от корня, перенос `docs.json`/`figma.json` их не меняет (уже записано на груминге — сверить, что совпадает с итогом).

## PR 1: сгенерированные образцы и правило имён — по CTR-LAYOUT-3
**Объём:** `tools/generation/samples.py`, `tools/sync.py`, `tools/validation/check_samples.py`, `check_documentation.py`, `check_readmes.py`, их тесты и `tests/test_contracts.py` — имена сгенерированных; `figma-plugin/src/samples.ts` — пометка «сгенерирован»; 7 документов проекта — правило; 16 переименований без правок; ≈ 18 файлов

### Задача 1: Сгенерированные образцы — `<Контракт>SampleMin/Max`
- Изменить: `tools/generation/samples.py:1-5,24-28` — `GENERATED`, `required_samples(contract) -> dict[str, str]`
- Изменить: `tools/sync.py:24-25` — имя файла из `required_samples`
- Изменить: `tools/validation/check_samples.py:28-35,69-89` — режим по имени, без `LOWER_CAMEL` имени образца
- Изменить: `tools/validation/check_documentation.py:191-208` — сгенерированный по имени файла
- Изменить: `tools/generation/samples.py` — `is_generated(path)`; `tools/validation/check_readmes.py:20,80` — без своего `GENERATED`
- Изменить: `tests/test_samples.py`, `tests/test_check_samples.py`, `tests/test_check_documentation.py`, `tests/test_check_readmes.py:25`, `tests/test_contracts.py:208`
- Переименовать: 16 файлов `samples/min.json`, `samples/max.json`
- Одна задача, а не две: после переименования `check_readmes` со старым `GENERATED` требует ссылки на `…SampleMin.json`, а с `is_generated` до переименования — на `min.json`; `validate.py` зелёный только при всём вместе.

- [x] 1. Падающий тест: имена сгенерированных из `contract.name`; в `tests/test_samples.py` импорт — `from generation.samples import generate, required_samples`, в конец файла:
  ```python
  def test_required_samples_named_by_main_contract() -> None:
      size = Contract(FOLDER / "Size.json", SIZE)

      assert required_samples(size) == {"min": "SizeSampleMin.json", "max": "SizeSampleMax.json"}


  def test_no_required_samples_of_helper_and_enum() -> None:
      helper = Contract(FOLDER / "definitions/Percent.json", PERCENT)
      enum = Contract(FOLDER / "Size.json", {"name": "Size", "type": "enum", "values": []})

      assert required_samples(helper) == {}
      assert required_samples(enum) == {}
  ```
  В `tests/test_check_samples.py`:
  ```python
  # строка 8
  MIN, MAX, ICON = (FOLDER / f"samples/{name}.json" for name in ("ImageSampleMin", "ImageSampleMax", "icon"))
  # строка 89, в badge_samples
      json = {BADGE / f"samples/{name}.json": {"Badge": {"id": "id"}} for name in ("BadgeSampleMin", "BadgeSampleMax")}
  # строка 100, в test_max_requires_array_of_variants
      max_path = BADGE / "samples/BadgeSampleMax.json"
  ```
  и `test_named_sample` целиком:
  ```python
  def test_named_sample() -> None:
      path = FOLDER / "samples/ImageBigSample.json"

      assert samples(VALID | {path: {"Image": {"id": 1}}}) == [f"{path}: модель.Image.id: 1 — не string"]
  ```
  В `tests/test_check_documentation.py` под `SAMPLE = …` (строка 15):
  ```python
  GENERATED_SAMPLE = IMAGE.parent / "samples/ImageSampleMin.json"
  ```
  в `manifest()` — `repo = Repo(files=frozenset({SAMPLE, GENERATED_SAMPLE, DEMO, *others}), registry=REGISTRY, manifests=found)`, а `test_example_of_component` целиком:
  ```python
  @pytest.mark.parametrize("name", ["ImageSampleMin", "lost", "Lost#icon"])
  def test_example_of_component(name: str) -> None:
      assert manifest(IMAGE, section("variants", {"id": "a", "sample": name, "demo": "sizing"}), PLATFORMS) == [
          (
              "sections[0].examples[0]: demo не допускается у компонента, пример — sample "
              "(docs/project/figma/manifest.md, «Примеры»)"
          ),
          (
              f"sections[0].examples[0]: sample «{name}» — нет образца компонента; сгенерированные не используются "
              "(docs/project/figma/manifest.md, «Примеры компонентов»)"
          ),
      ]
  ```
  В `tests/test_contracts.py:208` — `CONTRACTS / "components/textField/samples/TextFieldSampleMin.json"`.
  В `tests/test_check_readmes.py`, `test_full_readme`:
  ```python
      assert report(text, "count", "BadgeSampleMin", "BadgeSampleMax") == []
  ```
- [x] 2. Запустить `pytest tests/test_samples.py tests/test_check_samples.py tests/test_check_documentation.py tests/test_check_readmes.py --no-cov` — падает на проверках: в `test_full_readme` — `assert ['…README.md: в разделе «Примеры» нет ссылки на samples/BadgeSampleMax.json …', …] == []`; `assert ('min', 'max') == {'min': 'SizeSampleMin.json', 'max': 'SizeSampleMax.json'}`; в `test_check_samples` — в выводе лишние `contracts/components/image/samples/min.json: нет образца: python3 tools/sync.py` и `…/samples/ImageBigSample.json: имя образца не в lowerCamelCase`; в `test_example_of_component[ImageSampleMin]` — нет второго сообщения. `test_contracts.py` в этот запуск не входит: до переименования (шаг 6) он падает на `FileNotFoundError`, это ожидаемо.
- [x] 3. Минимальный код. `tools/generation/samples.py` — заголовок и `required_samples`:
  ```python
  """Образцы: генерация min и max, формат файлов (docs/project/contracts/files.md, «Образцы»)."""

  import json

  from registry.contracts import NAMED, Contract, has_default, takes_no_items

  # Окончание имени сгенерированного образца по режиму генерации (docs/project/contracts/layout.md, CTR-LAYOUT-3).
  GENERATED = {"min": "SampleMin", "max": "SampleMax"}
  ```
  ```python
  def required_samples(contract: Contract) -> dict[str, str]:
      """Возвращает сгенерированные образцы публичного контракта.

      У object — min и max, у base их нет по типу. Имя файла — имя главного контракта и окончание режима
      (docs/project/contracts/layout.md, CTR-LAYOUT-3).

      Args:
          contract: Контракт реестра.

      Returns:
          Режим генерации → имя файла в samples/, например {"min": "BadgeSampleMin.json"}; пусто, если образцы
          не генерируются.
      """
      if contract.kind == "public" and contract.type == "object":
          return {mode: f"{contract.name}{ending}.json" for mode, ending in GENERATED.items()}
      return {}
  ```
  `tools/sync.py:23-25`:
  ```python
      for contract in registry:
          for mode, name in required_samples(contract).items():
              write(contract.path.parent / "samples" / name, dumps(generate(registry, contract, mode)))
  ```
  `tools/validation/check_samples.py` — цикл в `check_samples` (строки 26-35):
  ```python
      for contract in repo.registry:
          if contract.kind != "public":
              continue
          folder = contract_path(contract).parent / "samples"
          generated = required_samples(contract)
          modes = {name: mode for mode, name in generated.items()}
          for mode, name in generated.items():
              yield from _generated_problems(repo, contract, folder / name, mode)
          for path in _samples(repo, folder):
              if path in repo.json:
                  for message in _value_messages(repo.registry, contract, modes.get(path.name), repo.json[path]):
                      yield Problem(path, message)
  ```
  `_generated_problems` и `_value_messages`:
  ```python
  def _generated_problems(repo: Repo, contract: Contract, path: Path, mode: str) -> Iterator[Problem]:
      if path not in repo.files:
          yield Problem(path, "нет образца: python3 tools/sync.py")
      elif path in repo.json:
          actual, expected = dumps(repo.json[path]), dumps(generate(repo.registry, contract, mode))
          if actual != expected:
              yield stale(path, actual, expected, "образец устарел: python3 tools/sync.py")


  def _value_messages(registry: Registry, contract: Contract, mode: str | None, value: Json) -> Iterator[str]:
  ```
  в теле `_value_messages` — `if mode == "min" and optional:` и `if mode == "max" and missing:` вместо `name == …`. Импорт `LOWER_CAMEL` остаётся — его использует `check_screens`.
  `tools/validation/check_documentation.py` — сообщение в `_example_messages` и `_sample_exists`:
  ```python
      if is_component and not _sample_exists(repo, owner, name):
          yield (
              f"{at}: sample «{name}» — нет образца компонента; сгенерированные не используются "
              "(docs/project/figma/manifest.md, «Примеры компонентов»)"
          )
  ```
  ```python
      if target is None or f"{name}.json" in required_samples(target).values():
          return False
  ```
- [x] 4. Тест `is_generated` (новый код: до функции не компилируется, поэтому пишется здесь, после шага 3, и не входит в «падает» шага 2) — в `tests/test_samples.py` импорт `from generation.samples import generate, is_generated, required_samples`, в конец:
  ```python
  @pytest.mark.parametrize("name", ["SizeSampleMin", "SizeSampleMax"])
  def test_generated_sample(name: str) -> None:
      assert is_generated(FOLDER / f"samples/{name}.json")


  @pytest.mark.parametrize("name", ["SizeLargeSample", "min"])
  def test_named_sample_not_generated(name: str) -> None:
      assert not is_generated(FOLDER / f"samples/{name}.json")
  ```
- [x] 5. Минимальный код, сгенерированные в README. `tools/generation/samples.py` — импорты и функция под `required_samples`:
  ```python
  import json
  from pathlib import Path

  from registry.contracts import NAMED, Contract, has_default, takes_no_items
  ```
  (`Path` — обычным импортом, как `check_samples.py:4`: аннотация параметра вычисляется при определении функции, импорт под `TYPE_CHECKING` дал бы `NameError` и ruff `TC004`)
  ```python
  def is_generated(path: Path) -> bool:
      """Проверяет, сгенерирован ли образец: имя кончается на SampleMin или SampleMax.

      Окончание однозначно: имя именованного образца кончается на Sample (docs/project/contracts/layout.md,
      CTR-LAYOUT-3).

      Args:
          path: Путь файла образца.

      Returns:
          True, если образец пишет sync.py.
      """
      return path.stem.endswith(tuple(GENERATED.values()))
  ```
  `tools/validation/check_readmes.py` — удалить строку 20 `GENERATED = ("min", "max")  # …`, добавить импорт `from generation.samples import is_generated` (группа first-party перед `from validation.problem import Problem`; порядок проверит `ruff check`), в `_example_problems`:
  ```python
          if not is_generated(sample) and sample not in shown:
  ```
- [x] 6. Переименовать сгенерированные — по одной команде `git mv` на файл, для `<сущность>/<Контракт>` из списка: `components/badge/Badge`, `components/container/Container`, `components/image/Image`, `components/pressable/Pressable`, `components/scrollList/ScrollList`, `components/text/Text`, `components/textField/TextField`, `core/layout/Layout`:
  `git mv contracts/<сущность>/samples/min.json contracts/<сущность>/samples/<Контракт>SampleMin.json` и
  `git mv contracts/<сущность>/samples/max.json contracts/<сущность>/samples/<Контракт>SampleMax.json`, например
  `git mv contracts/components/badge/samples/min.json contracts/components/badge/samples/BadgeSampleMin.json`.
- [x] 7. После правки: `python3 tools/sync.py` — вывода `обновлён …samples…` нет (переименованные совпадают с генератором); `ruff format` — код выхода 0.
- [x] 8. Запустить `pytest tests/test_samples.py tests/test_check_samples.py tests/test_check_documentation.py tests/test_check_readmes.py tests/test_contracts.py --no-cov` — `N passed`.
- [x] 9. Проверки: `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 10. Коммит — тесты, код и переименования вместе.

### Задача 2: Плагин помечает сгенерированный образец по окончанию имени
- Изменить: `figma-plugin/src/samples.ts:20-22,204`

- [x] 1. Тест: не применим — `samples.ts` обращается к Figma API (TS-TEST-2); проверка в Figma после PR 3.
- [x] 2. Код: строки 20-22 (с комментарием бейзлайна `unicorn/prefer-set-has` — он уходит вместе с массивом):
  ```ts
  /** Образцы, сгенерированные из контракта: проверяют ветки ядра, а не вид
   *  (docs/project/contracts/layout.md, CTR-LAYOUT-3). */
  const GENERATED = /Sample(?:Min|Max)$/u;
  ```
  строка 204:
  ```ts
              this.label(card, GENERATED.test(key) ? `${label} · сгенерирован` : label, tokens);
  ```
- [x] 3. После правки: `npm --prefix figma-plugin run format` — код выхода 0.
- [x] 4. Проверки: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0.
- [x] 5. Коммит.

### Задача 3: Правило CTR-LAYOUT-3 и ссылки на образцы в документах проекта
- Изменить: `docs/project/contracts/layout.md`, `docs/project/contracts/samples.md`, `docs/project/contracts/files.md`, `docs/project/figma/check.md:40`, `docs/project/architecture/README.md:34`, `docs/project/figma/manifest.md`, `docs/project/figma/figma-json.md`

- [x] 1. Тест: не применим — текст правил без логики; формат ссылок проверяет `validate.py` (`check_readmes` — цели ссылок в README, к `docs/project/` не применяется), поэтому цели новых ссылок сверить глазами.
- [x] 2. `layout.md`:
  - строка 13 дерева: `    label.json` → `    TextLabelSample.json`
  - строка 40: `ссылки README на образцы — \`../samples/<случай>.json\`` → `ссылки README на образцы — \`../samples/<имя образца>.json\``
  - строки 49, 55, 57: `[Счётчик](samples/count.json)` → `[Счётчик](samples/BadgeCountSample.json)`; `[Счётчик](../samples/count.json)` → `[Счётчик](../samples/BadgeCountSample.json)`; `    count.json` → `    BadgeCountSample.json`
  - в конец файла:
  ````markdown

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
  ````
- [x] 3. `samples.md`:
  - строка 3: `Как генерируются \`min.json\` и \`max.json\`` → `Как генерируются \`<Контракт>SampleMin.json\` и \`<Контракт>SampleMax.json\``
  - строка 5: `### CTR-SAMPLE-1. \`min.json\` и \`max.json\` — осмысленные модели` → `### CTR-SAMPLE-1. \`…SampleMin.json\` и \`…SampleMax.json\` — осмысленные модели`
  - строка 11: `// Запрещено — в max.json попадёт строка "value"` → `// Запрещено — в TextFieldSampleMax.json попадёт строка "value"`
  - строка 18: `Ветка, которой нет в \`max.json\`` → `Ветка, которой нет в \`…SampleMax.json\``
  - строка 19: `Почему: \`max.json\` берёт` → `Почему: \`…SampleMax.json\` берёт`
  - строка 21: `\`samples/icon.json\`` → `\`samples/ImageIconSample.json\``, `\`samples/productPhoto.json\`` → `\`samples/ImageProductPhotoSample.json\``
- [x] 4. `files.md`:
  - строки 33-34: `        min.json` / `        max.json` → `        LayoutSampleMin.json` / `        LayoutSampleMax.json`
  - строки 90-92, таблица:
    ```markdown
    | Файл                             | Содержимое                                                                                     |
    |----------------------------------|------------------------------------------------------------------------------------------------|
    | `<Контракт>SampleMin.json`       | Во всех объектах значения только обязательные свойства без `default` и `defaultsTo`.           |
    | `<Контракт>SampleMax.json`       | Во всех объектах значения все свойства, кроме массива с пустым `variants` уточнения (пункт 4). |
    | `<Контракт><Случай>Sample.json`  | Именованный образец типичного сценария. Имена — [CTR-LAYOUT-3](layout.md).                     |
    ```
    (строки заголовка таблицы 88-89 заменяются вместе с ней)
  - строка 96: `2. Правила \`min.json\` и \`max.json\` действуют` → `2. Правила \`…SampleMin.json\` и \`…SampleMax.json\` действуют`
  - строка 98: `3. \`min.json\` и \`max.json\` обязательны` → `3. \`<Контракт>SampleMin.json\` и \`<Контракт>SampleMax.json\` обязательны`
  - строка 100: `4. \`min.json\` и \`max.json\` генерируются из контракта` → `4. Они генерируются из контракта`
  - строка 106: `вложенный компонент — \`min.json\` того же компонента;` → `вложенный компонент — \`…SampleMin.json\` того же компонента;`
  - строка 164: `- [<Что показывает>](../samples/<случай>.json)` → `- [<Что показывает>](../samples/<Контракт><Случай>Sample.json)`
- [x] 5. `check.md:40`: `2. Нужен особый случай — временный образец \`samples/<случай>.json\`. До коммита он удаляется. \`min.json\` и \`max.json\` руками не правятся.` → `2. Нужен особый случай — временный образец \`samples/<Контракт><Случай>Sample.json\`. До коммита он удаляется. Сгенерированные \`…SampleMin.json\` и \`…SampleMax.json\` руками не правятся.`
- [x] 6. `architecture/README.md:34`: `| \`tools/sync.py\` | обновляет \`min.json\` и \`max.json\`, \`.idea/jsonSchemas.xml\` |` → `| \`tools/sync.py\` | обновляет сгенерированные образцы \`<Контракт>SampleMin.json\` и \`<Контракт>SampleMax.json\`, \`.idea/jsonSchemas.xml\` |`
- [x] 7. `manifest.md`:
  - строки 13, 21, 142: `"sample": "count"` → `"sample": "contracts/components/badge/samples/BadgeCountSample.json"`
  - строка 20: `"sample": "dot"` → `"sample": "contracts/components/badge/samples/BadgeDotSample.json"`
  - строка 148: `| \`sample\` | Имя файла образца без \`.json\` из каталога \`samples/\` компонента; образец другого компонента — \`<Контракт>#<имя>\`, например \`Text#label\`. |` → `| \`sample\` | Путь файла образца от корня репозитория ([CTR-LAYOUT-3](../contracts/layout.md)): образец этого или другого компонента, например \`contracts/components/text/samples/TextLabelSample.json\`. |`
  - строка 154: `Сгенерированные \`min\` и \`max\` проверяют` → `Сгенерированные \`…SampleMin\` и \`…SampleMax\` проверяют`
- [x] 8. `figma-json.md`:
  - строки 33-35 примера Badge: `"none": "dot"`, `"text": "count"`, `"image": "icon"` → `"none": "contracts/components/badge/samples/BadgeDotSample.json"`, `"text": "contracts/components/badge/samples/BadgeCountSample.json"`, `"image": "contracts/components/badge/samples/BadgeIconSample.json"`
  - строка 64: `"variants": { "filled": { "false": "emailEmpty", "true": "email" } },` → `"variants": { "filled": { "false": "contracts/components/textField/samples/TextFieldEmailEmptySample.json", "true": "contracts/components/textField/samples/TextFieldEmailSample.json" } },`
  - строки 84-85: `Образец — модель компонента из файла \`samples/<имя>.json\` его каталога ([Образцы](../contracts/files.md#образцы));` / `в файле указывается его имя без расширения.` → `Образец — модель компонента из файла \`samples/\` его каталога ([Образцы](../contracts/files.md#образцы));` / `в файле указывается путь от корня репозитория ([CTR-LAYOUT-3](../contracts/layout.md)), например \`contracts/components/badge/samples/BadgeCountSample.json\`.`
- [x] 9. Проверки языка: не применимы — Markdown.
- [x] 10. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] `kotlin/gradlew -p kotlin updateKotlinAbi`, затем `git status --porcelain kotlin` — вывода нет
- [x] Что даёт этот PR — проверено: `git ls-files 'contracts/**/samples/min.json' 'contracts/**/samples/max.json'` — вывода нет
- [x] Крайние случаи: `python3 tools/sync.py` — вывода `обновлён …samples…` нет

## PR 2: именованные образцы — `<Контракт><Случай>Sample`
**Объём:** 41 переименование без правок; 8 README, 7 `docs.json`, 4 `figma.json` — ссылки на новые имена; ≈ 19 файлов

### Задача 4: Переименовать именованные образцы и ссылки на них
- Переименовать: 41 файл `contracts/*/*/samples/<случай>.json` → `<Контракт><Случай>Sample.json`
- Изменить: README `contracts/core/event/docs/README.md` и `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/docs/README.md`
- Изменить: `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/docs.json`
- Изменить: `contracts/components/{badge,text,image,textField}/figma.json`
- Изменить: `assets/images/README.md` — пути образцов в таблице источников картинок

Таблица имён — `<сущность>`: `<случай>` → `<новое имя>`:

| Сущность | Было → стало |
|----------|--------------|
| `components/badge` | `count` → `BadgeCountSample`, `dot` → `BadgeDotSample`, `icon` → `BadgeIconSample` |
| `components/container` | `productCard` → `ContainerProductCardSample`, `promoBanner` → `ContainerPromoBannerSample`, `tagCloud` → `ContainerTagCloudSample` |
| `components/image` | `appIcon` → `ImageAppIconSample`, `avatarOnline` → `ImageAvatarOnlineSample`, `icon` → `ImageIconSample`, `productPhoto` → `ImageProductPhotoSample` |
| `components/pressable` | `defaultOnly` → `PressableDefaultOnlySample`, `insufficientFunds` → `PressableInsufficientFundsSample`, `pressedLabel` → `PressablePressedLabelSample`, `productCard` → `PressableProductCardSample` |
| `components/scrollList` | `carousel` → `ScrollListCarouselSample`, `chat` → `ScrollListChatSample`, `gallery` → `ScrollListGallerySample`, `onboarding` → `ScrollListOnboardingSample`, `search` → `ScrollListSearchSample`, `settings` → `ScrollListSettingsSample`, `shelf` → `ScrollListShelfSample`, `videoFeed` → `ScrollListVideoFeedSample` |
| `components/text` | `iconLabel` → `TextIconLabelSample`, `inStock` → `TextInStockSample`, `label` → `TextLabelSample`, `priceWithLink` → `TextPriceWithLinkSample` |
| `components/textField` | `amount` → `TextFieldAmountSample`, `disabledFilled` → `TextFieldDisabledFilledSample`, `email` → `TextFieldEmailSample`, `emailEmpty` → `TextFieldEmailEmptySample`, `message` → `TextFieldMessageSample`, `password` → `TextFieldPasswordSample`, `search` → `TextFieldSearchSample`, `smsCode` → `TextFieldSmsCodeSample` |
| `core/event` | `change` → `EventChangeSample`, `click` → `EventClickSample`, `focus` → `EventFocusSample`, `longPress` → `EventLongPressSample`, `reachEnd` → `EventReachEndSample`, `submit` → `EventSubmitSample`, `unfocus` → `EventUnfocusSample` |

- [x] 1. Тест: не применим — данные без логики; проверка формата — `validate.py` (README: ссылка на каждый именованный образец и цели ссылок; манифесты и `figma.json`: образец существует).
- [x] 2. Переименовать по таблице — по одной команде на файл: `git mv contracts/<сущность>/samples/<случай>.json contracts/<сущность>/samples/<новое имя>.json`, например `git mv contracts/components/badge/samples/count.json contracts/components/badge/samples/BadgeCountSample.json`.
- [x] 3. README сущностей из таблицы: каждую цель `../samples/<случай>.json` → `../samples/<новое имя>.json` своей сущности, например в `contracts/components/badge/docs/README.md` `](../samples/count.json)` → `](../samples/BadgeCountSample.json)`. Текст ссылок не меняется.
- [x] 4. `docs.json` семи компонентов: каждое `"sample": "<случай>"` → `"sample": "<новое имя>"` своей сущности, например в `contracts/components/badge/docs.json` `"sample": "count"` → `"sample": "BadgeCountSample"`. Ссылок вида `<Контракт>#<имя>` в данных нет (`grep -rn '"sample": "[A-Za-z]*#' contracts` — пусто).
- [x] 5. `figma.json`:
  - `contracts/components/badge/figma.json`: `"none": "dot"` → `"none": "BadgeDotSample"`, `"text": "count"` → `"text": "BadgeCountSample"`, `"image": "icon"` → `"image": "BadgeIconSample"`
  - `contracts/components/text/figma.json`: `"sample": "label"` → `"sample": "TextLabelSample"`, `"iconSample": "iconLabel"` → `"iconSample": "TextIconLabelSample"`
  - `contracts/components/image/figma.json`: `"resource": "icon"` → `"resource": "ImageIconSample"`, `"remote": "productPhoto"` → `"remote": "ImageProductPhotoSample"`
  - `contracts/components/textField/figma.json`: `"false": "emailEmpty"` → `"false": "TextFieldEmailEmptySample"`, `"true": "email"` → `"true": "TextFieldEmailSample"`
- [x] 6. После правки: `python3 tools/sync.py` — вывода `обновлён …samples…` нет; `kotlin/gradlew -p kotlin updateKotlinAbi`, затем `git status --porcelain kotlin` — вывода нет.
- [x] 7. Проверки: `python3 tools/validate.py` — код выхода 0; `pytest` — `N passed`.
- [x] 8. Коммит.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `git ls-files 'contracts/**/samples/*.json' | grep -vE '/[A-Z][A-Za-z0-9]*Sample(Min|Max)?\.json$'` — вывода нет
- [x] Крайние случаи: `productCard` у Container и Pressable, `search` у TextField и ScrollList, `icon` у Badge и Image — теперь разные имена: `git ls-files 'contracts/**/samples/*.json' | xargs -n1 basename | sort | uniq -d` — вывода нет

## PR 3: образец в наборе — по пути от корня
**Объём:** `tools/bundling/collect.py`, `tests/test_collect.py`, `spec-versions.json` — формат набора; `figma-plugin/src/{sampleCards.ts,sampleCards.test.ts,bundle.ts,defaults.ts,components.ts,documentation.ts,samples.ts}` — плагин; `docs/project/architecture/bundle.md`, `figma-plugin.md`, `docs/project/figma/check.md` — описание; ≈ 13 файлов

### Задача 5: `collect.py` — ключ образца путь, значение `{ owner, model }`
- Изменить: `tools/bundling/collect.py:133-147,180-195`
- Изменить: `tests/test_collect.py:105,215-222,261-279`
- Изменить: `spec-versions.json` — `"bundleFormat": "0.21"`

- [x] 1. Падающий тест. `tests/test_collect.py:105`:
  ```python
      assert list(result["samples"]) == [
          "contracts/components/badge/samples/min.json",
          "contracts/components/text/samples/min.json",
      ]
  ```
  `test_samples_of_known_entities`, последняя строка:
  ```python
      assert bundle(files)["samples"] == {
          "contracts/components/badge/samples/min.json": {"owner": BADGE, "model": {"Badge": {}}}
      }
  ```
  `test_manifest_examples_by_id`, ожидаемые примеры:
  ```python
                          {"sample": "contracts/components/badge/samples/min.json"},
                          {"sample": "contracts/components/text/samples/label.json"},
  ```
  новый тест после `test_samples_of_known_entities`:
  ```python
  def test_figma_sample_refs_as_paths() -> None:
      folder = "contracts/components/badge/samples"
      project = {"$ref": "Badge", "iconSample": "a", "variants": {"content": {"none": "dot"}}}
      files = {Path("contracts/components/badge/figma.json"): project}

      assert bundle(figma=files)["figma"] == {
          BADGE: {"iconSample": f"{folder}/a.json", "variants": {"content": {"none": f"{folder}/dot.json"}}}
      }
      assert bundle(figma={**files, Path("contracts/components/badge/figma.json"): {"$ref": "Badge", "sample": "b"}})[
          "figma"
      ] == {BADGE: {"sample": f"{folder}/b.json"}}
  ```
- [x] 2. Запустить `pytest tests/test_collect.py --no-cov` — падает на проверках: `assert ['components/badge/Badge#min', …] == ['contracts/components/badge/samples/min.json', …]`, `{'iconSample': 'a', …} == {'iconSample': 'contracts/components/badge/samples/a.json', …}`.
- [x] 3. Минимальный код `tools/bundling/collect.py`:
  ```python
  def _figma(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.figma.items()):
          file = ROOT / path
          owner = repo.registry.by_id[ref_id(file, data["$ref"])]
          content = _sample_refs({key: item for key, item in data.items() if key != "$ref"}, owner)
          result[owner.id] = _rewrite_refs(content, file)
      return result


  def _sample_refs(content: dict[str, Json], owner: Contract) -> dict[str, Json]:
      """Ссылки figma.json на образцы — пути от корня, ключи samples (bundle.md, «Отображение в Figma»).

      Переходно: убирается, когда ссылки в данных станут путями (#486, PR 4).
      """
      result = {key: _sample_path(owner, item) if key in ("sample", "iconSample") else item for key, item in content.items()}
      if "variants" in result:
          result["variants"] = {
              name: {value: _sample_path(owner, sample) for value, sample in values.items()}
              for name, values in result["variants"].items()
          }
      return result


  def _sample_path(owner: Contract, name: str) -> str:
      """Путь образца от корня по имени файла без .json; переходно, до ссылок путём в данных (#486, PR 4)."""
      return (owner.entity.relative_to(ROOT) / "samples" / f"{name}.json").as_posix()


  def _samples(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.json.items()):
          owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
          if path.parent.name == "samples" and owner is not None:
              result[path.as_posix()] = {"owner": owner.id, "model": data}
      return result
  ```
  `_example` — последняя строка:
  ```python
      return {**example, "sample": _sample_path(owner, name)}
  ```
  Строка длиннее 120 символов в `_sample_refs` — разобьёт `ruff format`. `spec-versions.json`:
  ```json
  {
    "bundleFormat": "0.21"
  }
  ```
- [x] 4. После правки: `ruff format` — код выхода 0. Запустить `pytest tests/test_collect.py --no-cov` — `N passed`.
- [x] 5. Проверки: `ruff format --check`, `ruff check` — `All checks passed!`, `pytest` — порог пройден, `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит — тест и код вместе.

### Задача 6: Строки страницы Samples — чистый расчёт `sampleCards.ts`
- Создать: `figma-plugin/src/sampleCards.ts` — строки Samples по владельцам, подписи карточек
- Создать: `figma-plugin/src/sampleCards.test.ts`
- Изменить: `figma-plugin/src/bundle.ts` — новый тип `Sample` (нужен расчёту); поле `samples` меняет задача 7

- [x] 1. Тест `figma-plugin/src/sampleCards.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { sampleLabel, sampleRows } from "./sampleCards.ts";

  const BADGE = "components/badge/Badge";
  const TEXT = "components/text/Text";
  const COUNT = "contracts/components/badge/samples/BadgeCountSample.json";
  const DOT = "contracts/components/badge/samples/BadgeDotSample.json";
  const LABEL = "contracts/components/text/samples/TextLabelSample.json";

  test("образцы компонентов — строка на владельца, строки по идентификатору", () => {
      const rows = sampleRows({
          [LABEL]: { owner: TEXT, model: { Text: {} } },
          [COUNT]: { owner: BADGE, model: { Badge: { id: "count" } } },
          [DOT]: { owner: BADGE, model: { Badge: { id: "dot" } } },
      });

      assert.deepEqual(
          rows.map((row) => row.owner),
          [BADGE, TEXT],
      );
      assert.deepEqual(rows[0].cards, [
          { key: COUNT, label: "BadgeCountSample", model: { Badge: { id: "count" } } },
          { key: DOT, label: "BadgeDotSample", model: { Badge: { id: "dot" } } },
      ]);
  });

  test("образцы core не рисуются", () => {
      const event = "contracts/core/event/samples/EventClickSample.json";

      assert.deepEqual(sampleRows({ [event]: { owner: "core/event/Event", model: {} } }), []);
  });

  test("подпись — имя файла, сгенерированный помечен", () => {
      assert.equal(sampleLabel(COUNT), "BadgeCountSample");
      assert.equal(
          sampleLabel("contracts/components/badge/samples/BadgeSampleMin.json"),
          "BadgeSampleMin · сгенерирован",
      );
      assert.equal(
          sampleLabel("contracts/components/badge/samples/BadgeSampleMax.json"),
          "BadgeSampleMax · сгенерирован",
      );
  });
  ```
- [x] 2. Минимальный код. `bundle.ts` — тип перед `export type Bundle` (поле `samples` пока прежнее, иначе `typecheck` упадёт до задачи 7):
  ```ts
  /** Образец: идентификатор публичного контракта сущности и модель из файла (bundle.md, «Образцы»). */
  export type Sample = { owner: Id; model: unknown };
  ```
  `figma-plugin/src/sampleCards.ts`:
  ```ts
  // Строки страницы Samples: образцы компонентов по владельцам и подписи карточек
  // (docs/project/architecture/bundle.md, «Образцы»).
  import type { Id, Sample } from "./bundle.ts";

  /** Образец, сгенерированный из контракта, — по окончанию имени (docs/project/contracts/layout.md, CTR-LAYOUT-3). */
  const GENERATED = /Sample(?:Min|Max)\.json$/u;
  const EXTENSION = ".json";

  /** Карточка образца: ключ — путь файла, подпись — имя файла, модель. */
  export type SampleCard = { key: string; label: string; model: unknown };

  /** Строка образцов одного компонента: идентификатор владельца и карточки в порядке набора. */
  export type SampleRow = { owner: Id; cards: SampleCard[] };

  /** Образцы компонентов по владельцам, строки — по идентификатору владельца;
   *  образцы core — фрагменты модели и не рисуются. */
  export function sampleRows(samples: Record<string, Sample>): SampleRow[] {
      const rows = new Map<Id, SampleRow>();
      for (const [key, sample] of Object.entries(samples)) {
          if (!sample.owner.startsWith("components/")) continue;
          const row = rows.get(sample.owner) ?? { owner: sample.owner, cards: [] };
          row.cards.push({ key, label: sampleLabel(key), model: sample.model });
          rows.set(sample.owner, row);
      }
      // oxlint-disable-next-line unicorn/no-array-sort -- toSorted нет в lib es2020; сортируется свежая копия
      return [...rows.values()].sort((a, b) => a.owner.localeCompare(b.owner));
  }

  /** Подпись карточки: имя файла без `.json`, у сгенерированного — с пометкой «сгенерирован». */
  export function sampleLabel(key: string): string {
      const name = key.slice(key.lastIndexOf("/") + 1, -EXTENSION.length);
      return GENERATED.test(key) ? `${name} · сгенерирован` : name;
  }
  ```
  Если `lint` не находит `unicorn/no-array-sort` на этой строке (`Unused oxlint-disable directive`) — убрать комментарий.
- [x] 3. После правки: `npm --prefix figma-plugin run format` — код выхода 0. Запустить `node --test figma-plugin/src/sampleCards.test.ts` — `ℹ fail 0`.
- [x] 4. Проверки: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0.
- [x] 5. Коммит — тест, `sampleCards.ts` и тип `Sample`.

### Задача 7: Плагин читает образцы нового набора
- Изменить: `figma-plugin/src/bundle.ts:59`, `figma-plugin/src/defaults.ts:2,24`, `figma-plugin/src/components.ts:146-168`, `figma-plugin/src/documentation.ts:252`, `figma-plugin/src/samples.ts`

- [x] 1. Тест: не применим — код с Figma API (TS-TEST-2); расчёт строк покрыт в задаче 6, остальное — проверка в Figma.
- [x] 2. `bundle.ts:59`:
  ```ts
      /** Образцы по пути файла от корня репозитория (bundle.md, «Образцы»). */
      samples: Record<string, Sample>;
  ```
  `bundle.ts:101-102` — пример манифеста: `sample` теперь путь файла с `.json`, а не `Id` (JSDoc строки 101 привести к тексту ниже, остальное описание примера сохранить):
  ```ts
  /** Пример секции: демонстрация core по идентификатору или образец компонента — путь файла от корня, ключ `samples`
   *  (bundle.md, «Манифесты документации»). */
  export type ManifestExample = { id: string; demo?: Id; sample?: string; caption?: string };
  ```
  `defaults.ts`: импорт `import type { Bundle, Contract, Element, Id, Preset, Sample } from "./bundle";`, строка 24:
  ```ts
          samples: each(bundle.samples, (sample: Sample) => ({ ...sample, model: filler.entry(sample.model) })),
  ```
- [x] 3. `components.ts`: импорт `Sample` в существующий `import type { … } from "./bundle";`; вызовы — `variants: this.variants(contract.name, samples),` и `variants: this.variants("text/icon", [[[], project.iconSample]]),`; метод:
  ```ts
      private variants(name: string, samples: [[string, string][], string][]): Variant[] {
          const result: Variant[] = [];
          for (const [values, sample] of samples) {
              const found = this.bundle.samples[sample] as Sample | undefined;
              // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
              const model = found?.model as Model | undefined;
  ```
  (остальное тело без изменений; строка бейзлайна та же — она переехала с прежним приведением `as Model | undefined`)
- [x] 4. `documentation.ts:252`:
  ```ts
                  (example.demo ? this.element(example.demo, {}) : this.bundle.samples[example.sample!].model) as Model;
  ```
- [x] 5. `samples.ts`: удалить `GENERATED` и его JSDoc (строки 20-21 после задачи 2); импорт `import { sampleRows } from "./sampleCards";`; метод `samples()`:
  ```ts
      private samples(): Row[] {
          // Образцы публичных контрактов компонентов по владельцам (bundle.md, «Образцы»).
          const ordered: Row[] = sampleRows(this.bundle.samples).map((row) => ({
              id: row.owner,
              name: this.bundle.contracts[row.owner].name,
              cards: row.cards.map((card): [string, string, unknown] => [card.key, card.label, card.model]),
          }));
          const elements = Object.entries(this.bundle.documentation ?? {});
          const documentation: Row = {
              id: DOCUMENTATION,
              name: "Documentation",
              cards: elements.map(([key, element]: [string, Element]) => [
                  key,
                  `Documentation#${label(key)}`,
                  fill(
                      element.model,
                      Object.fromEntries(Object.entries(element.holes).map(([name, hole]) => [name, hole.sample])),
                  ),
              ]),
          };
          // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
          if (documentation.cards.length) ordered.push(documentation);
          return ordered;
      }
  ```
  (уходят прежняя группировка и сортировка с бейзлайном `unicorn/no-array-sort`); JSDoc `cards` — `/** Карточки образцов и экранов: подпись (имя файла образца или имя экрана) и отрисованная модель. */`; строка подписи — `this.label(card, label, tokens);`.
- [x] 6. После правки: `npm --prefix figma-plugin run format` — код выхода 0.
- [x] 7. Проверки: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0.
- [x] 8. Коммит.

### Задача 8: Формат набора и плагина в документах проекта
- Изменить: `docs/project/architecture/bundle.md:18-19,41,92-95,110-111,132-135`, `docs/project/architecture/figma-plugin.md`, `docs/project/figma/check.md:28`

- [x] 1. Тест: не применим — текст без логики.
- [x] 2. `bundle.md`:
  - строки 18-19: `2. Вариант, образец или символ указывается после \`#\`: \`themes/default/ColorPalette#gold68\`,` / `   \`components/badge/Badge#count\`, \`foundation/icon/Icon#close\`.` → `2. Вариант или символ указывается после \`#\`: \`themes/default/ColorPalette#gold68\`, \`foundation/icon/Icon#close\`.` / `   Образец — путь файла от корня репозитория ([Образцы](#образцы)).`
  - строка 41: `  "samples": { "components/badge/Badge#count": { "Badge": { "…": "…" } } },` → `  "samples": { "contracts/components/badge/samples/BadgeCountSample.json": { "owner": "components/badge/Badge", "model": { "Badge": { "…": "…" } } } },`
  - «Образцы», пункты 1-2:
    ```markdown
    1. Ключ — путь файла образца от корня репозитория ([CTR-LAYOUT-3](../contracts/layout.md)), например
       `contracts/components/badge/samples/BadgeCountSample.json`: та же строка, что в ссылках на образцы манифестов и
       `figma.json`, поэтому плагин берёт образец по ссылке как есть.
    2. Значение — `{ "owner": "<идентификатор публичного контракта сущности>", "model": <модель из файла без изменений> }`,
       включая сгенерированные `…SampleMin` и `…SampleMax`. `owner` нужен плагину для строк страницы Samples: из пути
       его не вывести.
    ```
  - «Отображение в Figma», п. 2 — дописать предложение: `Ссылки на образцы (\`sample\`, \`iconSample\`, значения \`variants\`) — пути от корня, ключи \`samples\`.`
  - «Манифесты документации», п. 2: `…, а \`sample\` — ключом примера в` / `\`samples\` ([Образцы](#образцы)), например \`components/text/Text#label\` для \`label\` в манифесте \`Text\` и для` / `\`Text#label\` в манифесте другого компонента.` → `…; \`sample\` — путь образца от корня, он же ключ в \`samples\` ([Образцы](#образцы)).`
- [x] 3. `figma-plugin.md`, таблица «Файлы», после строки `samples.ts`: `| \`sampleCards.ts\` | строки страницы \`Samples\`: образцы компонентов по владельцам, подписи карточек |`
- [x] 4. `check.md:28`: `образцы на странице \`Samples\`, карточки \`<Компонент>#<образец>\`.` → `образцы на странице \`Samples\`, карточки подписаны именем файла образца, например \`BadgeCountSample\`.`
- [x] 5. Проверки языка: не применимы — Markdown.
- [x] 6. Коммит.

### Приёмка
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: в `build/bundle.json` ключи `samples` начинаются с `contracts/`, у каждого значения есть `owner` и `model`; `sample` примеров манифестов и ссылки `figma` — ключи `samples`
- [x] Крайние случаи: образцы `core/event` есть в `samples` набора, на странице Samples строки для них нет (тест задачи 6)

## PR 4: ссылки на образцы в данных — путь от корня
**Объём:** 7 `docs.json`, 4 `figma.json` — ссылки путём; `check_documentation.py`, `check_figma.py`, `collect.py` и их тесты; `schemas/docs.schema.json`, `schemas/figma.schema.json`; ≈ 19 файлов

### Задача 9: Ссылки `sample` в `docs.json` — путь от корня
- Изменить: `tools/validation/check_documentation.py:1-15,191-208`
- Изменить: `tests/test_check_documentation.py`
- Изменить: `tools/bundling/collect.py` — `_section`, `_example`, `_manifests` без перевода ссылок
- Изменить: `tests/test_collect.py` — `test_manifest_examples_by_id`
- Изменить: 7 `contracts/components/*/docs.json`, `schemas/docs.schema.json:68`

- [x] 1. Падающий тест. `tests/test_check_documentation.py`:
  ```python
  def test_valid_manifests() -> None:
      sample, demo = {"id": "icon", "sample": SAMPLE.as_posix()}, {"id": "sizing", "demo": "sizing"}

      assert manifest(IMAGE, section("overview", sample), section("variants", sample), PLATFORMS) == []
      assert manifest(LAYOUT, section("overview"), section("states", demo), PLATFORMS) == []
  ```
  новый тест после него — образец другого компонента (`manifest.md` разрешает), свой реестр, чтобы не менять `REGISTRY` и ожидания `test_manifest_missing`:
  ```python
  TEXT = Path("contracts/components/text/Text.json")


  def test_example_of_other_component() -> None:
      label = TEXT.parent / "samples/TextLabelSample.json"
      own, other = {"id": "icon", "sample": SAMPLE.as_posix()}, {"id": "other", "sample": label.as_posix()}
      text = contract(TEXT, type="object", extends="core/component/Component", properties=[HEADING])
      docs = IMAGE.with_name("docs.json")
      files = {SAMPLE, label, DEMO, docs, LAYOUT.with_name("docs.json"), TEXT.with_name("docs.json")}
      manifests = {docs: {"$ref": "Image", "sections": [section("overview", own), section("variants", other), PLATFORMS]}}
      repo = Repo(files=frozenset(files), registry=Registry([*REGISTRY, text]), manifests=manifests)

      assert [str(problem) for problem in check_manifests(repo)] == []
  ```
  (`TEXT` — константой в начало файла, к `IMAGE`, `LAYOUT`); в параметрах дублей (строки 167, 172) `"sample": "icon"` → `"sample": SAMPLE.as_posix()`; `test_example_of_component` целиком:
  ```python
  NOT_SAMPLE = "не образец компонента: ожидается путь contracts/components/<сущность>/samples/<имя>.json"


  @pytest.mark.parametrize(
      ("reference", "problem"),
      [
          ("icon", NOT_SAMPLE),
          ("contracts/core/layout/samples/LayoutSampleMin.json", NOT_SAMPLE),
          ("contracts/components/image/samples/ImageLostSample.json", "нет файла"),
          (GENERATED_SAMPLE.as_posix(), "сгенерированный образец в документации не используется"),
      ],
  )
  def test_example_of_component(reference: str, problem: str) -> None:
      assert manifest(IMAGE, section("variants", {"id": "a", "sample": reference, "demo": "sizing"}), PLATFORMS) == [
          (
              "sections[0].examples[0]: demo не допускается у компонента, пример — sample "
              "(docs/project/figma/manifest.md, «Примеры»)"
          ),
          (
              f"sections[0].examples[0]: sample «{reference}» — {problem} "
              "(docs/project/figma/manifest.md, «Примеры компонентов»)"
          ),
      ]
  ```
  `tests/test_collect.py`, `test_manifest_examples_by_id`:
  ```python
      count, label = (
          "contracts/components/badge/samples/BadgeCountSample.json",
          "contracts/components/text/samples/TextLabelSample.json",
      )
      examples = [{"demo": "sizes", "title": "Размеры"}, {"sample": count}, {"sample": label}]
  ```
  и ожидаемые `{"sample": count}`, `{"sample": label}`.
- [x] 2. Запустить `pytest tests/test_check_documentation.py tests/test_collect.py --no-cov` — падает на проверках: в `test_valid_manifests` — `sample «contracts/components/image/samples/icon.json» — нет образца компонента…`; в `test_example_of_component` — тексты сообщений; в `test_manifest_examples_by_id` — `'contracts/components/badge/samples/contracts/components/badge/samples/BadgeCountSample.json.json'`.
- [x] 3. Минимальный код `tools/validation/check_documentation.py` — импорты (блок `TYPE_CHECKING` уходит: `Path` нужен во время выполнения):
  ```python
  import json
  import re
  from collections.abc import Iterator
  from pathlib import Path

  from generation.samples import is_generated
  from registry.contracts import COMPONENT, DEFAULT_THEME, DEMOS, LOWER_CAMEL, PREVIEW, ROOT, Contract, fill
  ```
  в `_example_messages`:
  ```python
      name = example.get(source, "")
      if is_component and (problem := _sample_problem(repo, name)):
          yield f"{at}: sample «{name}» — {problem} (docs/project/figma/manifest.md, «Примеры компонентов»)"
  ```
  `_sample_exists` заменить на:
  ```python
  def _sample_problem(repo: Repo, reference: str) -> str | None:
      """Проверяет ссылку на образец: путь от корня к образцу компонента, не сгенерированному.

      Args:
          repo: Содержимое репозитория.
          reference: Значение sample примера.

      Returns:
          Текст ошибки или None, если ссылка верна.
      """
      path = Path(reference)
      owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
      if path.parent.name != "samples" or owner is None or owner.layer != "components":
          return "не образец компонента: ожидается путь contracts/components/<сущность>/samples/<имя>.json"
      if path not in repo.files:
          return "нет файла"
      if is_generated(path):
          return "сгенерированный образец в документации не используется"
      return None
  ```
  `tools/bundling/collect.py`:
  ```python
  def _manifests(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.manifests.items()):
          owner = repo.registry.by_id[ref_id(ROOT / path, data["$ref"])]
          result[owner.id] = {"sections": [_section(owner, section) for section in data["sections"]]}
      return result


  def _section(owner: Contract, section: dict[str, Json]) -> dict[str, Json]:
      if "examples" not in section:
          return section
      return {**section, "examples": [_example(owner, example) for example in section["examples"]]}


  def _example(owner: Contract, example: dict[str, Json]) -> dict[str, Json]:
      """Пример: demo — идентификатор демонстрации; sample — уже путь от корня, ключ образца.

      Формат — bundle.md, «Манифесты документации».
      """
      if "demo" in example:
          return {**example, "demo": element_id(owner.entity / DEMOS / f"{example['demo']}.json")}
      return example
  ```
  Импорт `Registry` в `collect.py` — убрать, если `ruff check` покажет `F401`.
  Данные — в каждом из 7 `contracts/components/<сущность>/docs.json`: `"sample": "<имя>"` → `"sample": "contracts/components/<сущность>/samples/<имя>.json"`, например в `contracts/components/badge/docs.json` `"sample": "BadgeCountSample"` → `"sample": "contracts/components/badge/samples/BadgeCountSample.json"`.
  `schemas/docs.schema.json:68`: `"description": "У компонента: имя образца или «Контракт#имя»."` → `"description": "У компонента: путь образца от корня репозитория, например contracts/components/badge/samples/BadgeCountSample.json."`
- [x] 4. После правки: `ruff format` — код выхода 0. Запустить `pytest tests/test_check_documentation.py tests/test_collect.py --no-cov` — `N passed`.
- [x] 5. Проверки: `ruff format --check`, `ruff check` — `All checks passed!`, `pytest` — порог пройден, `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит — тест, код и данные вместе.

### Задача 10: Ссылки на образцы в `figma.json` — путь от корня
- Изменить: `tools/validation/check_figma.py:195-245`
- Изменить: `tests/test_check_figma.py`
- Изменить: `tools/bundling/collect.py` — `_figma` без `_sample_refs`; `_sample_refs`, `_sample_path` удалить
- Изменить: `tests/test_collect.py` — `test_figma_sample_refs_as_paths` → как есть
- Изменить: 4 `contracts/components/{badge,text,image,textField}/figma.json`, `schemas/figma.schema.json:52,65,69`

- [x] 1. Падающий тест. `tests/test_check_figma.py` — после функции `component`:
  ```python
  def path(name: str) -> str:
      return (FOLDER / f"samples/{name}.json").as_posix()
  ```
  Ссылки на образцы в проектах — значение `"<имя>"` → `path("<имя>")` (ключи `samples={…}` у `component` и имена свойств в `variants` не меняются — по ключам `component` сам строит файлы):
  - строка 130: `{"variants": {"scale": {"fit": path("fit"), "none": path("icon")}}, …}`
  - строки 136, 138, 149, 150, 152, 206, 215, 279, 290, 298: `"sample": "icon"` → `"sample": path("icon")`
  - строка 197: `"iconSample": "lost"` → `"iconSample": path("lost")`
  - строка 226: `{"variants": {"lost": {"a": path("icon")}}}`
  - строка 227: `{"variants": {"scale": {"none": path("icon"), "crop": path("lost"), "fit": path("icon")}}}`
  - строка 235: `{"variants": {"source": {"url": path("icon")}}}`
  - строки 244, 247, 249: `"full"` → `path("full")`, `"empty"` → `path("empty")` в значениях `filled`
  - строка 258: `"variants": {"scale": {"none": path("icon")}}`
  - строку 91 `foundation({"sample": "icon"})` не трогать — образец foundation не проверяется.

  Ожидания:
  - строка 201: `f"{FIGMA}: iconSample: нет образца samples/lost.json"` → `f"{FIGMA}: iconSample: нет образца {path('lost')}"`
  - строка 208: `f"{FIGMA}: sample: образец icon с индикаторами: …"` → `f"{FIGMA}: sample: образец {path('icon')} с индикаторами: …"`
  - строка 229: `нет образца samples/lost.json` → `нет образца {path('lost')}`
  - строка 230: `у образца icon значение «none»` → `у образца {path('icon')} значение «none»`
  - строка 251: `у образца full значение «true»` → `у образца {path('full')} значение «true»`

  Новый тест после `test_sample_with_indicators`:
  ```python
  def test_sample_of_other_component() -> None:
      other = "contracts/components/text/samples/TextLabelSample.json"

      assert component({"sample": other}) == [
          (
              f"{FIGMA}: sample: «{other}» — не образец Image: "
              f"ожидается путь {FOLDER.as_posix()}/samples/<имя>.json (docs/project/figma/figma-json.md, «Образцы»)"
          )
      ]
  ```
  `tests/test_collect.py` — `test_figma_sample_refs_as_paths` заменить:
  ```python
  def test_figma_sample_refs_as_is() -> None:
      sample = "contracts/components/badge/samples/BadgeDotSample.json"
      files = {
          Path("contracts/components/badge/figma.json"): {"$ref": "Badge", "variants": {"content": {"none": sample}}}
      }

      assert bundle(figma=files)["figma"] == {BADGE: {"variants": {"content": {"none": sample}}}}
  ```
- [x] 2. Запустить `pytest tests/test_check_figma.py tests/test_collect.py --no-cov` — падает на проверках: `нет образца samples/contracts/components/image/samples/icon.json.json` (функция `path` в тесте — новая, но вызывается только в данных, компилируется на старом коде); нет сообщения «не образец Image»; `'contracts/components/badge/samples/contracts/components/badge/samples/BadgeDotSample.json.json'`.
- [x] 3. Минимальный код `tools/validation/check_figma.py`:
  ```python
  def _sample_messages(component: _Component, reference: str, at: str) -> Iterator[str]:
      """Образец — файл из samples/ этого компонента, его корень — без индикаторов.

      Правило — docs/project/figma/figma-json.md, «Образцы».
      """
      folder = _samples_folder(component)
      if Path(reference).parent != folder:
          yield (
              f"{at}: «{reference}» — не образец {component.contract.name}: "
              f"ожидается путь {folder.as_posix()}/<имя>.json (docs/project/figma/figma-json.md, «Образцы»)"
          )
      elif Path(reference) not in component.repo.files:
          yield f"{at}: нет образца {reference}"
      elif "indicators" in _model(component, reference):
          yield (
              f"{at}: образец {reference} с индикаторами: они в Figma-компоненты не входят "
              "(docs/project/figma/figma-json.md, «Образцы»)"
          )


  def _samples_folder(component: _Component) -> Path:
      return contract_path(component.contract).parent / "samples"


  def _model(component: _Component, reference: str) -> dict[str, Json]:
      sample = component.repo.json.get(Path(reference))
      model = sample.get(component.contract.name) if isinstance(sample, dict) else None
      return model if isinstance(model, dict) else {}
  ```
  `_sample_path` удалить; в `_variant_messages` условие сверки значения:
  ```python
              if Path(sample).parent == _samples_folder(component) and Path(sample) in component.repo.json:
  ```
  `tools/bundling/collect.py` — `_figma` как до задачи 5:
  ```python
  def _figma(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.figma.items()):
          file = ROOT / path
          content = {key: item for key, item in data.items() if key != "$ref"}
          result[ref_id(file, data["$ref"])] = _rewrite_refs(content, file)
      return result
  ```
  `_sample_refs` и `_sample_path` удалить.
  Данные:
  - `contracts/components/badge/figma.json`: `"BadgeDotSample"` → `"contracts/components/badge/samples/BadgeDotSample.json"`, так же `BadgeCountSample`, `BadgeIconSample`
  - `contracts/components/text/figma.json`: `"TextLabelSample"` → `"contracts/components/text/samples/TextLabelSample.json"`, `"TextIconLabelSample"` → `"contracts/components/text/samples/TextIconLabelSample.json"`
  - `contracts/components/image/figma.json`: `"ImageIconSample"`, `"ImageProductPhotoSample"` → `"contracts/components/image/samples/<имя>.json"`
  - `contracts/components/textField/figma.json`: `"TextFieldEmailEmptySample"`, `"TextFieldEmailSample"` → `"contracts/components/textField/samples/<имя>.json"`
  `schemas/figma.schema.json`:
  - строка 52: `"description": "Образец Figma-компонента без variant с образцами; задаётся либо sample, либо variants."` → `"description": "Путь образца от корня репозитория — образец Figma-компонента без variant с образцами; задаётся либо sample, либо variants."`
  - строка 65: `"description": "Имя свойства или filled → значение variant → образец."` → `"description": "Имя свойства или filled → значение variant → путь образца от корня репозитория."`
  - строка 69: `"description": "Только у Text: образец компонента text/icon."` → `"description": "Только у Text: путь образца компонента text/icon от корня репозитория."`
- [x] 4. После правки: `ruff format` — код выхода 0. Запустить `pytest tests/test_check_figma.py tests/test_collect.py --no-cov` — `N passed`.
- [x] 5. Проверки: `ruff format --check`, `ruff check` — `All checks passed!`, `pytest` — порог пройден, `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит — тест, код и данные вместе.

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `git grep -nE '"(sample|iconSample|none|text|image|resource|remote|false|true)": "' -- 'contracts/*/*/docs.json' 'contracts/*/*/figma.json' | grep -v '": "contracts/'` — вывода нет; `git grep -n '#' -- tools/bundling/collect.py tools/validation/check_documentation.py | grep -i sample` — вывода нет
- [x] Крайние случаи: ссылка на образец другого компонента в `docs.json` проходит (тест `test_example_of_other_component`), в `figma.json` — ошибка (тест `test_sample_of_other_component`)
- [x] Последний блок: критерии цели из «Обзора» — по пунктам; `git ls-files 'contracts/**/samples/min.json' 'contracts/**/samples/max.json'` — вывода нет; `updateKotlinAbi` не меняет эталоны

## Открыто
- нет

## После завершения
- Ручная проверка в Figma (`docs/project/figma/check.md`): собрать `python3 tools/bundle.py` и `npm --prefix figma-plugin run build` из ветки; открыть `build/bundle.json` в плагине.
  1. Пустой файл Figma, импорт всего — без ошибок в отчёте; на `Samples` строки компонентов, карточки подписаны `BadgeCountSample`, сгенерированные — `BadgeSampleMin · сгенерирован`; строк core нет.
  2. Страницы документации компонентов — «Примеры» отрисованы (Badge: `BadgeCountSample`, `BadgeDotSample`).
  3. `Components` — Component Set Badge (`content` = none/text/image), TextField (`filled`), Image (`source`), компонент `text/icon` собраны.
  4. Файл PluginTest с прежним импортом — повторный импорт: компоненты обновлены на месте (ключи те же), карточки Samples пересозданы (отчёт: удалено N, создано N).
