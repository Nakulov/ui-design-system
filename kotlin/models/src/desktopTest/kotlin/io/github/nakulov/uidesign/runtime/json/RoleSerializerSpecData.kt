package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

const val TONE_NAME = "test/Tone"
const val TONE_SCALE = "Tone"
const val WARM = "warm"
const val WARM_LEVEL = 1
const val CUSTOM_LEVEL = 5
const val WARM_JSON = "\"warm\""
const val CUSTOM_TONE_JSON = """{"custom":5}"""
const val COLD_JSON = "\"cold\""
const val WARM_AS_OBJECT_JSON = """{"warm":1}"""
const val COLD_MESSAGE = "Tone: незнакомая роль «cold»"
const val WARM_AS_OBJECT_MESSAGE = "Tone: роль «warm» записывается строкой"
const val CUSTOM_NOT_ALLOWED_MESSAGE = "Tone: роль «custom» записывается строкой"
const val OTHER_MESSAGE = "Tone: роль «other» не зарегистрирована"
const val NO_ROLES_MESSAGE = "test/Tone: роли не зарегистрированы"
const val FOREIGN_LEVEL = 2
const val FOREIGN_WARM_MESSAGE = "Tone: роль «warm» не зарегистрирована"

fun makeToneSerializer(): RoleSerializer<Tone> {
    return RoleSerializer(serialName = TONE_NAME, roleClass = Tone::class)
}

fun makeToneJson(): Json {
    val builder = UiDesignJsonBuilder()
    builder.roles(
        type = Tone::class,
        scale = TONE_SCALE,
        roles = listOf(makeWarm()),
        custom = makeToneCustom(),
    )
    return builder.build()
}

fun makePlainToneJson(): Json {
    return makeToneBuilder().build()
}

fun makeToneCustom(): CustomRole<Tone, Int> {
    return CustomRole(
        serializer = serializer<Int>(),
        roleFunction = { level -> Tone.Custom(level = level) },
        valueFunction = { role -> role.level },
    )
}

fun makeWarm(): Tone {
    return Tone.Named(name = WARM, level = WARM_LEVEL)
}

fun makeCustomTone(): Tone {
    return Tone.Custom(level = CUSTOM_LEVEL)
}

fun makeForeignWarm(): Tone {
    return Tone.Named(name = WARM, level = FOREIGN_LEVEL)
}

fun makeOtherTone(): Tone {
    return Tone.Named(name = "other", level = WARM_LEVEL)
}
