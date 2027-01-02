package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.components.container.Container
import io.github.nakulov.uidesign.components.container.ContainerEvent
import io.github.nakulov.uidesign.components.container.definitions.alignment.ContainerRowAlignment
import io.github.nakulov.uidesign.components.container.definitions.arrangement.ContainerArrangement
import io.github.nakulov.uidesign.components.container.definitions.distribution.horizontal.ContainerHorizontalDistribution
import io.github.nakulov.uidesign.core.component.component
import io.github.nakulov.uidesign.core.event.EventClick
import io.github.nakulov.uidesign.foundation.color.ColorRole
import io.github.nakulov.uidesign.foundation.color.ColorRoleCustom
import io.github.nakulov.uidesign.foundation.color.definitions.ThemedColor
import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.JsonPayload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

const val SALE = "Скидка"
const val BANNER_JSON = """{"ProductBanner":{"title":"Скидка"}}"""
const val CUSTOM_COLOR_JSON = """{"custom":{"light":"#000000","dark":"#FFFFFF"}}"""
const val BANNER_NOT_REGISTERED_MESSAGE = "core/component/Component: «ProductBanner» не зарегистрирован"
const val REPEATED_BANNER_MESSAGE = "реализация «ProductBanner» уже зарегистрирована"
const val CUSTOM_ROLE_NAME_MESSAGE = "foundation/color/ColorRole: имя роли «custom» занято"
const val REPEATED_EVENT_JSON = """{"Container":{"arrangement":{"horizontal":{"alignment":"center",""" +
    """"distribution":"spaceBetween"}},"events":[{"click":{"payload":1}},{"click":{"payload":2}}]}}"""
const val REPEATED_EVENT_MESSAGE = "components/container/ContainerEvent: варианты повторяются — Click"
const val FIRST_PAYLOAD = 1
const val SECOND_PAYLOAD = 2
const val CONTAINER_CLICK_JSON = """{"Container":{"arrangement":{"horizontal":{"alignment":"center",""" +
    """"distribution":"spaceBetween"}},"events":[{"click":{"payload":1}}]}}"""
const val TEXT_FIELD_CLICK_JSON = """{"TextField":{"events":[{"click":{"payload":1}}]}}"""
const val TEXT_FIELD_CLICK_MESSAGE = "components/textField/TextFieldEvent: незнакомый вариант «click»"
const val BLACK_ARGB = 0xFF000000L
const val WHITE_ARGB = 0xFFFFFFFFL
const val BANNER_EVENTS_JSON = """{"ProductBanner":{"title":"Скидка","events":[{"click":{"payload":1}},""" +
    """{"swipe":{"payload":2}}]}}"""

// Запись — со значениями по умолчанию (`encodeDefaults`); набор событий — так же, как в `BANNER_EVENTS_JSON`.
const val BANNER_EVENTS_WRITTEN_JSON = """{"ProductBanner":{"title":"Скидка",""" +
    """"layout":{"width":{"sizing":"hug"},"height":{"sizing":"hug"},"position":"flow"},""" +
    """"padding":{"all":"zero"},""" +
    """"appearance":{"plain":{"shadow":"zero","cornerRadius":{"all":"zero"},"clip":false}},""" +
    """"events":[{"click":{"payload":1}},{"swipe":{"payload":2}}]}}"""
const val REPEATED_SWIPE_JSON = """{"ProductBanner":{"title":"Скидка","events":[{"swipe":{"payload":1}},""" +
    """{"swipe":{"payload":2}}]}}"""
const val REPEATED_SWIPE_MESSAGE = "ProductBanner/BannerEvent: варианты повторяются — Swipe"

fun makeBanner(): ProductBanner {
    return ProductBanner(title = SALE)
}

fun makeCustomColor(): ColorRole {
    return ColorRoleCustom(value = makeBlackOnWhite())
}

fun makeBlackOnWhite(): ThemedColor {
    return ThemedColor(light = ColorValue(argb = BLACK_ARGB), dark = ColorValue(argb = WHITE_ARGB))
}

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

// Тип результата — интерфейс варианта `Event`: функция компилируется, только если `ContainerEvent.Click : EventClick`.
fun makeAnyClick(): EventClick {
    return makeContainerClick()
}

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
