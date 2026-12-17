# Устройство репозитория

Контракты описывают дизайн-систему один раз. `tools/` проверяет их и собирает в набор, плагин строит по набору библиотеку в Figma.

```
contracts/ + themes/ + figma/ + screens/ + docs/overview.md
  → tools/bundle.py → build/bundle.json → figma-plugin/ → Figma
```

## Каталоги

| Каталог | Что в нём | От чего зависит |
|---------|-----------|-----------------|
| `specifications/` | форматы файлов и отображение в Figma | — |
| `schemas/` | JSON-схемы контрактов, значений, журналов и пресетов | — |
| `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `specifications/` |
| `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
| `figma/` | описания пресетов, элементы документации, пункты чеклиста | `contracts/` |
| `screens/` | демо-экраны: деревья моделей | `contracts/` |
| `assets/images/` | картинки для образцов | — |
| `tools/` | проверка, генерация образцов и пресетов, сборка набора | `specifications/` и все данные выше |
| `figma-plugin/` | плагин Figma — [figma-plugin.md](figma-plugin.md) | только набор `build/bundle.json` |
| `docs/overview.md` | текст страницы Overview в Figma | — |
| `docs/project/` | правила проекта | — |

## Скрипты

| Скрипт | Что делает |
|--------|------------|
| `tools/validate.py` | проверяет репозиторий; с `--base <ref>` — ещё журналы изменений |
| `tools/sync.py` | обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml` |
| `tools/presets.py` | записывает описания пресетов |
| `tools/bundle.py` | проверяет репозиторий и собирает набор для плагина |
| `tools/validate_model.py` | проверяет одну модель по контрактам |
| `tools/contracts.py`, `tools/samples.py`, `tools/idea.py` | общий код скриптов, сами не запускаются |

## Правила

- Плагин не читает файлы репозитория: всё, что ему нужно, попадает в набор. Новые данные — сначала `specifications/bundle-format.md` и `tools/bundle.py`, затем плагин.
- `build/` и `figma-plugin/dist/` в git не хранятся.
