# Правила проекта

Дополняют банк [engineering-standards](https://github.com/Nakulov/engineering-standards): в банке общее для всех проектов, здесь — только наше. Найди строку своей работы, прочитай её файлы целиком, после правки запусти команды.

## Что читать и запускать

| Делаешь | Читай | Запусти |
|---------|-------|---------|
| обсуждаешь, добавляешь или меняешь сущность в `contracts/`: модель или README | [contracts/README.md](contracts/README.md), затем [model.md](contracts/model.md), [files.md](contracts/files.md), [layout.md](contracts/layout.md), [samples.md](contracts/samples.md), [format.md](contracts/format.md), [release.md](contracts/release.md); README сущности | `sync.py`, `validate.py`, `updateKotlinAbi` |
| добавляешь компонент | строку выше, [new-component.md](contracts/new-component.md) и [figma/mapping.md](figma/mapping.md) | `sync.py`, `validate.py`, `updateKotlinAbi`, `typecheck`, `build` |
| меняешь величины в `themes/` | [model.md](contracts/model.md), [values.md](contracts/values.md) | `validate.py` |
| меняешь `figma.json` или отображение в Figma | [figma/mapping.md](figma/mapping.md), [figma/figma-json.md](figma/figma-json.md) | `validate.py` |
| меняешь пресет в `figma/presets/` | [figma/presets.md](figma/presets.md) | `presets.py`, `validate.py` |
| меняешь плагин в `figma-plugin/` | [architecture/figma-plugin.md](architecture/figma-plugin.md), [figma/mapping.md](figma/mapping.md), [figma/update.md](figma/update.md), [figma/render.md](figma/render.md) | `typecheck`, `build` |
| пишешь или правишь код или тесты TypeScript в `figma-plugin/` | [typescript/README.md](typescript/README.md), затем файлы из его таблицы | `typecheck`, `test`, `format`, `format:check`, `lint` |
| меняешь код в `tools/` | [architecture/README.md](architecture/README.md) | `ruff format`, `ruff check`, `pytest`, `validate.py` |
| меняешь генератор или модели в `kotlin/` | [architecture/README.md](architecture/README.md), [contracts/format.md](contracts/format.md) | `updateKotlinAbi`, `kotlin build` |
| меняешь то, что рисует плагин | [figma/check.md](figma/check.md), [figma/plugin.md](figma/plugin.md) | `bundle.py`, `build`, затем проверка в Figma |
| заводишь задачу или новую сущность в `contracts/` | [board.md](board.md) | — |
| ищешь, где что лежит | [architecture/README.md](architecture/README.md) | — |

## Команды

Из корня репозитория:

```sh
python3 -m pip install -r tools/requirements.txt   # один раз
npm --prefix figma-plugin ci                       # один раз

python3 tools/sync.py
python3 tools/presets.py
python3 tools/validate.py
python3 tools/bundle.py
python3 tools/validate_model.py <файл>             # проверить одну модель
ruff format
ruff check
pytest
npm --prefix figma-plugin run typecheck
npm --prefix figma-plugin test                    # тесты плагина: node --test
npm --prefix figma-plugin run format              # форматирует код плагина
npm --prefix figma-plugin run format:check
npm --prefix figma-plugin run lint
npm --prefix figma-plugin run build
kotlin/gradlew -p kotlin build                     # генератор и модели Kotlin
kotlin/gradlew -p kotlin updateKotlinAbi           # эталоны ABI — после правки контрактов или kotlin/
```

CI запускает то же в задании `check`, кроме `sync.py`, `presets.py`, `validate_model.py`, `updateKotlinAbi` и `format`; `kotlin build` — в PR, который меняет `contracts/`, `schemas/`, `themes/`, `kotlin/`, `.editorconfig` или `check.yml`, и на каждом слиянии в `dev`. Забытый запуск первых двух ловит `validate.py`, забытый `updateKotlinAbi` — `checkKotlinAbi` в `kotlin build`. На слиянии в `dev` после `check` задание `publish-kotlin` публикует сборку `dev` моделей Kotlin — [Публикация](architecture/README.md#публикация).

## Тесты Python

Тесты лежат в `tests/test_<модуль>.py`, путь к `tools/` добавляет `tests/conftest.py`. `pytest` запускается в задании `check`. Порог покрытия — `fail_under` в `.coveragerc`: после новых тестов поднимается до замера с округлением вниз, не снижается.

Новая проверка валидатора — функция `check_*(repo)` в `tools/validation/`, строка в `CHECKS` (`tools/validate.py`) и тест на каждое сообщение об ошибке. Забытую в `CHECKS` проверку находит `tests/test_validate.py`.
