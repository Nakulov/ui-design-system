# ui-design-system

Платформонезависимая дизайн-система: компоненты, отступы, цвета и типографика описаны один раз — контрактами в JSON. По контрактам плагин строит библиотеку и документацию в Figma, по ним же проверяются модели экранов, которые приходят с сервера.

## С чего начать

```sh
python3 -m pip install -r tools/requirements.txt
python3 tools/validate.py
```

Для плагина Figma нужен ещё Node из `figma-plugin/.nvmrc` — [сборка и запуск](docs/project/figma/plugin.md).

## Где что искать

| Что | Где |
|-----|-----|
| Правила проекта и команды | [docs/project/README.md](docs/project/README.md) |
| Каталоги и скрипты | [docs/project/architecture/README.md](docs/project/architecture/README.md) |
| Форматы файлов | [docs/project/contracts/](docs/project/contracts/README.md), [docs/project/figma/](docs/project/figma/README.md) |
| Задачи | [GitHub Issues](https://github.com/Nakulov/ui-design-system/issues) и [доска](https://github.com/users/Nakulov/projects/8) |

## Процесс

Работаем по стандарту [engineering-standards](https://github.com/Nakulov/engineering-standards): груминг → план → выполнение → PR в `dev`. Его скиллы подключены плагином в `.claude/settings.json`.
