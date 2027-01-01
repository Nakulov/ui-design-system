"""Генератор описаний пресетов figma/presets/<Имя>.json (docs/project/figma/presets.md, «Описание пресета»).

Генератор держит оси, таблицы и исключения, а описание — явный список вариантов
(docs/project/figma/presets.md, «Правила пресета»). Файлы записывает tools/presets.py.
tools/validate.py сравнивает файлы с выводом generate(): ручная правка описания не сотрётся молча.
"""

from generation.samples import dumps
from registry.contracts import PRESETS


def fixed(side):  # noqa: ANN001, ANN201, D103
    return {
        "width": {"sizing": {"fixed": side}},
        "height": {"sizing": {"fixed": side}},
        "position": "flow",
    }


# Button: уровень → оформление рамки default, наложение pressed, оформление disabled, цвет подписи default.
STROKE = {"width": "s", "color": "outline"}
LEVELS = {
    "primary": (
        {"background": {"solid": "primary"}},
        "overlayPressed",
        {"background": {"solid": "surface2"}},
        "onPrimary",
    ),
    "secondary": (
        {"background": {"solid": "secondaryContainer"}},
        "overlayPressed",
        {"background": {"solid": "surface2"}},
        "onSecondaryContainer",
    ),
    "outline": ({"stroke": STROKE}, "overlayPressed", {"stroke": STROKE}, "primary"),
    "text": ({}, "overlayPressed", {}, "primary"),
}
# Размер → высота рамки (Size), боковой отступ (Spacing), роль подписи.
BUTTON_SIZES = {"s": ("m", "m", "labelMedium"), "m": ("l", "l", "labelLarge"), "l": ("xl", "xl", "labelLarge")}
ICONS = {"none": [], "leading": [{"icon": {"name": "check"}}], "trailing": [{"icon": {"name": "chevronDown"}}]}
BUTTON_STATES = ["default", "pressed", "disabled"]
# Примеры для фрейма Presets документации: level, size, icon; все в состоянии default.
BUTTON_EXAMPLES = [
    ("primary", "m", "none"),
    ("secondary", "m", "none"),
    ("outline", "m", "none"),
    ("text", "m", "none"),
    ("primary", "m", "leading"),
    ("primary", "m", "trailing"),
    ("primary", "s", "none"),
    ("primary", "l", "none"),
]


def label(icon, typography, color):  # noqa: ANN001, ANN201
    """Подпись кнопки: ширина hug — в одну строку, кнопка растёт по ширине; maxLines не нужен (число в пресете запрещено)."""  # noqa: E501
    # Отступ между символом и текстом — пробел в тексте, как у символа в строке на платформах.
    if icon == "trailing":
        spans = [{"text": {"value": "Кнопка "}}] + ICONS[icon]
    else:
        spans = ICONS[icon] + [{"text": {"value": " Кнопка"}}]
    return {
        "Text": {
            "id": "label",
            "layout": {"width": {"sizing": "hug"}, "height": {"sizing": "hug"}, "position": "flow"},
            "padding": {"all": "zero"},
            "appearance": {"plain": {}},
            "content": {"rich": {"spans": spans}} if icon != "none" else {"plain": "Кнопка"},
            "typography": typography,
            "color": {"solid": color},
            "alignment": "center",
        }
    }


def button():  # noqa: ANN201, D103
    variants = []
    for level, (default, overlay, disabled, color) in LEVELS.items():
        for size, (height, side, typography) in BUTTON_SIZES.items():
            for icon in ICONS:
                model = {
                    "Pressable": {
                        "id": "button",
                        "layout": {
                            "width": {"sizing": "hug"},
                            "height": {"sizing": {"fixed": height}},
                            "position": "flow",
                        },
                        "padding": {"symmetric": {"horizontal": side, "vertical": "zero"}},
                        "appearance": {
                            "control": {
                                "default": {**default, "cornerRadius": "full"},
                                "pressed": {**default, "cornerRadius": "full", "overlay": {"solid": overlay}},
                                "disabled": {**disabled, "cornerRadius": "full"},
                            }
                        },
                        "states": {
                            "default": label(icon, typography, color),
                            "disabled": label(icon, typography, "onSurfaceMuted"),
                        },
                    }
                }
                for state in BUTTON_STATES:
                    variants.append(  # noqa: PERF401
                        {"axes": {"level": level, "size": size, "icon": icon, "state": state}, "model": model}
                    )
    return {
        "name": "Button",
        "root": "components/pressable/Pressable",
        "description": "Кнопка: подпись, при необходимости символ до или после неё; четыре уровня, три размера",
        "axes": {"level": list(LEVELS), "size": list(BUTTON_SIZES), "icon": list(ICONS), "state": BUTTON_STATES},
        "layout": {"rows": ["level", "icon"], "columns": "state", "blocks": "size"},
        "examples": [dict(zip(["level", "size", "icon", "state"], e + ("default",))) for e in BUTTON_EXAMPLES],  # noqa: B905, RUF005
        "variants": variants,
    }


# IconButton: размер → символ (Size); сторона рамки — высота Button того же размера.
ICON_BUTTON_SYMBOLS = {"s": "xs", "m": "s", "l": "s"}
# Примеры для фрейма Presets документации: level, size; все в состоянии default.
ICON_BUTTON_EXAMPLES = [
    ("primary", "m"),
    ("secondary", "m"),
    ("outline", "m"),
    ("text", "m"),
    ("primary", "s"),
    ("primary", "l"),
]


def symbol(size, color):  # noqa: ANN001, ANN201
    """Символ кнопки: свой фиксированный размер по центру рамки (docs/project/figma/render.md, «Pressable»)."""
    return {
        "Image": {
            "id": "icon",
            "layout": fixed(size),
            "padding": {"all": "zero"},
            "appearance": {"plain": {}},
            "source": {"resource": {"icon": {"name": "close", "color": color}}},
        }
    }


def icon_button():  # noqa: ANN201, D103
    variants = []
    for level, (default, overlay, disabled, color) in LEVELS.items():
        for size, symbol_size in ICON_BUTTON_SYMBOLS.items():
            model = {
                "Pressable": {
                    "id": "iconButton",
                    "layout": fixed(BUTTON_SIZES[size][0]),
                    "padding": {"all": "zero"},
                    "appearance": {
                        "control": {
                            "default": {**default, "cornerRadius": "full"},
                            "pressed": {**default, "cornerRadius": "full", "overlay": {"solid": overlay}},
                            "disabled": {**disabled, "cornerRadius": "full"},
                        }
                    },
                    "states": {
                        "default": symbol(symbol_size, color),
                        "disabled": symbol(symbol_size, "onSurfaceMuted"),
                    },
                }
            }
            for state in BUTTON_STATES:
                variants.append({"axes": {"level": level, "size": size, "state": state}, "model": model})  # noqa: PERF401
    return {
        "name": "IconButton",
        "root": "components/pressable/Pressable",
        "description": "Кнопка из одного символа без подписи; четыре уровня, три размера",
        "axes": {"level": list(LEVELS), "size": list(ICON_BUTTON_SYMBOLS), "state": BUTTON_STATES},
        "layout": {"rows": "level", "columns": "state", "blocks": "size"},
        "examples": [dict(zip(["level", "size", "state"], e + ("default",))) for e in ICON_BUTTON_EXAMPLES],  # noqa: B905, RUF005
        "variants": variants,
    }


GENERATORS = {"Button": button, "IconButton": icon_button}


def generate():  # noqa: ANN201
    """Описания пресетов с генератором: путь файла → текст в каноническом формате."""
    return {PRESETS / f"{name}.json": dumps(build()) for name, build in GENERATORS.items()}
