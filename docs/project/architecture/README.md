# Устройство репозитория

Контракты описывают дизайн-систему один раз. `tools/` проверяет их и собирает в набор, плагин строит по набору библиотеку в Figma.

```
contracts/ + themes/ + figma/ + screens/
  → tools/bundle.py → build/bundle.json → figma-plugin/ → Figma
```

## Каталоги

| Каталог | Что в нём | От чего зависит |
|---------|-----------|-----------------|
| `schemas/` | JSON-схемы контрактов, значений, пресетов, чеклиста, `figma.json`, `docs.json` и шаблонов документации | — |
| `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `schemas/` |
| `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
| `figma/` | описания пресетов, элементы документации, пункты чеклиста | `contracts/` |
| `screens/` | демо-экраны: деревья моделей | `contracts/` |
| `assets/images/` | картинки для образцов | — |
| `tools/` | проверка, генерация образцов и пресетов, сборка набора | `schemas/` и все данные выше |
| `tests/` | тесты Python | `tools/`, `schemas/` |
| `figma-plugin/` | плагин Figma — [figma-plugin.md](figma-plugin.md) | только набор `build/bundle.json` |
| `docs/project/` | правила проекта | — |

## Скрипты

| Скрипт | Что делает |
|--------|------------|
| `tools/validate.py` | проверяет репозиторий: читает его через `tools/validation/load.py`, запускает проверки из `CHECKS`, печатает ошибки |
| `tools/validation/` | проверки `check_*.py` и их общий код, сами не запускаются; диск читает только `load.py` |
| `tools/sync.py` | обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml` |
| `tools/presets.py` | записывает описания пресетов, которые строит `tools/generation/presets.py` |
| `tools/bundle.py` | проверяет репозиторий и собирает набор для плагина |
| `tools/validate_model.py` | проверяет одну модель по контрактам |
| `tools/generation/` | содержимое производных файлов: образцов, описаний пресетов, сопоставления схем в IDE; сам код не запускается, на диск пишут команды |
| `tools/contracts.py` | общий код скриптов, сам не запускается |

## Правила

- Плагин не читает файлы репозитория: всё, что ему нужно, попадает в набор. Новые данные — сначала [bundle.md](bundle.md) и `tools/bundle.py`, затем плагин.
- `build/` и `figma-plugin/dist/` в git не хранятся.
