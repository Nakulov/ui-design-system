package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.Role

// Роль для спек runtime.json: роли продукта по имени и величина вне ролей (`custom`).
sealed interface Tone : Role {

    val level: Int

    data class Named(
        override val name: String,
        override val level: Int,
    ) : Tone

    data class Custom(
        override val level: Int,
    ) : Tone {

        override val name: String = CustomRole.NAME
    }
}
