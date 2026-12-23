package io.github.nakulov.uidesign

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.component
import io.github.nakulov.uidesign.foundation.colorrole.ColorRole
import io.github.nakulov.uidesign.foundation.colorrole.colorRoles
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.serializer

class UiDesignJsonSpec : BehaviorSpec({
    shouldReturnTest(makeBanner(), options = TestOptions(name = "компонент продукта после component<T>()")) {
        UiDesignJson { component<ProductBanner>() }
            .decodeFromString(serializer<Component>(), BANNER_JSON)
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = BANNER_NOT_REGISTERED_MESSAGE,
        options = TestOptions(name = "компонент продукта без регистрации — ошибка"),
    ) {
        UiDesignJson().decodeFromString(serializer<Component>(), BANNER_JSON)
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = REPEATED_EVENT_MESSAGE,
        options = TestOptions(name = "два события одного варианта — ошибка"),
    ) {
        UiDesignJson { payload<JsonPayload>() }
            .decodeFromString(serializer<Component>(), REPEATED_EVENT_JSON)
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_BANNER_MESSAGE) {
        UiDesignJson {
            component<ProductBanner>()
            component<ProductBanner>()
        }
    }

    shouldReturnTest(makeCustomColor(), options = TestOptions(name = "custom у ColorRole после colorRoles()")) {
        UiDesignJson { colorRoles() }
            .decodeFromString(serializer<ColorRole>(), CUSTOM_COLOR_JSON)
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(message = CUSTOM_ROLE_NAME_MESSAGE) {
        UiDesignJson { colorRoles(makeCustomColor()) }
    }
})
