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
    val testOutput = tempdir().toPath()
    val files = makeDiskFiles(output, testOutput)

    shouldReturnTest(
        makeFixtureContracts(),
        options = TestOptions(name = "папка контрактов: файлы JSON и README, пути от неё, по порядку"),
    ) {
        files.readContracts()
    }

    shouldReturnTest(makeFixtureSchema(), options = TestOptions(name = "схема: имя файла и текст")) {
        files.readSchema()
    }

    shouldReturnTest(
        makeFixtureThemes(),
        options = TestOptions(name = "папка темы: только файлы <Роль>.values.json"),
    ) {
        files.readThemes()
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

    given(name = "в папке тестового вывода старый файл") {
        writeStaleFile(testOutput)
        `when` {
            files.replaceTestOutput(makeOutputFiles())
            then {
                readTree(testOutput) shouldBe makeReplacedTree()
            }
        }
    }
})
