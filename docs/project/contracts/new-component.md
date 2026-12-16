# Новый компонент

Что меняется вместе с контрактом нового компонента. Состав каталога сущности и наличие `figma.json` проверяет `validate.py`. Места ниже он проверяет не все: забытый `RENDERED` видно только в отчёте плагина.

## Любой компонент

| Где | Что сделать |
|-----|-------------|
| `figma-plugin/src/render.ts`, `RENDERED` | добавить имя и отрисовку. Иначе плагин пропускает компонент с предупреждением |
| `figma-plugin/src/components.ts`, `TEXT_PROPERTY` | добавить свойство с текстом, если оно есть |
| `contracts/foundation/`, `themes/default/` | добавить величины, если нужны новые |
| `specifications/component-model.md` | добавить раздел компонента |
| `specifications/figma-mapping.md`, раздел 10 | добавить подраздел, если отрисовка не сводится к общим правилам |

## Компонент без Figma-компонента

`Container`, `Pressable` и `ScrollList` рисуются фреймом: их содержимое произвольно (`specifications/figma-mapping.md`, раздел 3.4). У такого компонента нет `figma.json`, а его имя добавляется ещё и сюда:

| Где | Что сделать |
|-----|-------------|
| `tools/validate.py`, `FRAMES` | добавить идентификатор |
| `tools/validate.py`, регулярное выражение сокращённого чеклиста | добавить имя в перечень |
| `figma-plugin/src/checklist.ts`, `FRAMES` | добавить идентификатор |
| `figma-plugin/src/render.ts`, `FRAMES` | добавить имя |
| `specifications/figma-mapping.md` | разделы 3, 3.2, 3.4, 8.2, 8.3, 8.5, 10.1, 11.1 |
| `specifications/figma-documentation.md` | раздел 3.5 |
| `specifications/schema-format.md` | раздел 12 |

Полный список мест показывает поиск по последнему добавленному компоненту:

```sh
grep -rn "ScrollList" tools figma-plugin/src specifications
```
