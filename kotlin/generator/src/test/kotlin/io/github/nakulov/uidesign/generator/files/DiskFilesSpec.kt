package io.github.nakulov.uidesign.generator.files

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.then
import io.github.nakulov.kotestkit.`when`
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe

class DiskFilesSpec : BehaviorSpec({
    val output = tempdir().toPath()
    val files = makeDiskFiles(output)

    shouldReturnTest(
        makeFixtureContracts(),
        options = TestOptions(name = "папка контрактов: все файлы JSON, пути от неё, по порядку"),
    ) {
        files.readContracts()
    }

    shouldReturnTest(makeFixtureSchema(), options = TestOptions(name = "схема: имя файла и текст")) {
        files.readSchema()
    }

    given(name = "в папке вывода старый файл") {
        writeStaleFile(output)
        `when` {
            files.replaceOutput(makeOutputFiles())
            then {
                readTree(output) shouldBe makeReplacedTree()
            }
        }
    }
})
