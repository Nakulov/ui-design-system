package io.github.nakulov.uidesign.runtime.documentation

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class PlatformSpec : BehaviorSpec({
    shouldReturnTest(
        listOf(
            Platform.ANDROID,
            Platform.IOS,
            Platform.FIGMA,
        ),
        options = TestOptions(name = "константа на каждую платформу releaseVersions: её имя пишет генератор"),
    ) {
        Platform.entries
    }
})
