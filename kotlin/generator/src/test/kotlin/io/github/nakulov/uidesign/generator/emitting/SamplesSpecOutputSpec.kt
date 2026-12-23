package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class SamplesSpecOutputSpec : BehaviorSpec({
    shouldReturnTest(
        makeSampleFiles(),
        options = TestOptions(name = "тестовая роль на роль контрактов, образец — shouldRoundTripTest типа сущности"),
    ) {
        SamplesSpecOutput(
            basePackage = OUTPUT_PACKAGE,
            declarations = makeSampleDeclarations(),
            roleNames = makeSampleRoleNames(),
            contractPaths = makeSampleContractPaths(),
        ).makeFiles()
    }
})
