package io.github.nakulov.uidesign.runtime.documentation

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class ReleaseStatusSpec : BehaviorSpec({
    shouldReturnTest(
        listOf(
            ReleaseStatus.RELEASED,
            ReleaseStatus.NOT_RELEASED,
            ReleaseStatus.WILL_NOT_BE_RELEASED,
        ),
        options = TestOptions(name = "константа на каждый статус releaseVersions: её имя пишет генератор"),
    ) {
        ReleaseStatus.entries
    }
})
