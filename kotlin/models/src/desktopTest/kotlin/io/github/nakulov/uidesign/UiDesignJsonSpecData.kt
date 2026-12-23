package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.foundation.colorrole.ColorRole
import io.github.nakulov.uidesign.foundation.colorrole.ThemedColor
import io.github.nakulov.uidesign.runtime.ColorValue

const val SALE = "Скидка"
const val BANNER_JSON = """{"ProductBanner":{"title":"Скидка"}}"""
const val CUSTOM_COLOR_JSON = """{"custom":{"light":"#000000","dark":"#FFFFFF"}}"""
const val BANNER_NOT_REGISTERED_MESSAGE = "core/component/Component: «ProductBanner» не зарегистрирован"
const val REPEATED_BANNER_MESSAGE = "реализация «ProductBanner» уже зарегистрирована"
const val CUSTOM_ROLE_NAME_MESSAGE = "foundation/colorRole/ColorRole: имя роли «custom» занято"
const val REPEATED_EVENT_JSON = """{"Container":{"arrangement":{"horizontal":{"alignment":"center",""" +
    """"distribution":"spaceBetween"}},"events":[{"click":{"payload":1}},{"click":{"payload":2}}]}}"""
const val REPEATED_EVENT_MESSAGE = "core/event/Event: варианты повторяются — Click"
const val BLACK_ARGB = 0xFF000000L
const val WHITE_ARGB = 0xFFFFFFFFL

fun makeBanner(): ProductBanner {
    return ProductBanner(title = SALE)
}

fun makeCustomColor(): ColorRole {
    return ColorRole.Custom(value = makeBlackOnWhite())
}

fun makeBlackOnWhite(): ThemedColor {
    return ThemedColor(light = ColorValue(argb = BLACK_ARGB), dark = ColorValue(argb = WHITE_ARGB))
}
