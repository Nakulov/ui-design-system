package io.github.nakulov.uidesign.foundation.colorrole

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class ColorRoleSpec :
    BehaviorSpec({
        shouldReturnTest(CUSTOM_ROLE, options = TestOptions(name = "custom — роль с именем custom")) {
            ColorRole.Custom(value = makeThemedColor()).name
        }
    })
