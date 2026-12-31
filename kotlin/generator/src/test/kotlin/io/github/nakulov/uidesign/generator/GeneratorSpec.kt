package io.github.nakulov.uidesign.generator

import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.then
import io.github.nakulov.kotestkit.`when`
import io.github.nakulov.uidesign.generator.emitting.OUTPUT_PACKAGE
import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.formatting.KotlinFormatter
import io.github.nakulov.uidesign.generator.launch.GeneratorTarget
import io.github.nakulov.uidesign.generator.reading.Problem
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verifySequence

class GeneratorSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val files = mockk<GeneratorFiles> {
        every { readSchema() } returns makeGeneratorSchema()
        every { readThemes() } returns emptyList()
        justRun { replaceOutput(any()) }
        justRun { replaceTestOutput(any()) }
    }
    val formatter = mockk<KotlinFormatter>()
    val generator = Generator(
        files = files,
        formatter = formatter,
        basePackage = OUTPUT_PACKAGE,
        target = GeneratorTarget.MODELS,
        sections = emptyMap(),
    )

    given(name = "контракты верны: вывод заменён отформатированными файлами Kotlin") {
        every { files.readContracts() } returns makeSampleContracts()
        every { formatter.format(makeSampleOutput()) } returns makeFormattedOutput()
        every { formatter.format(makeSampleTestOutput()) } returns makeFormattedTestOutput()
        `when` {
            val problems = generator.generate()
            then {
                problems shouldBe emptyList<Problem>()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                    files.readThemes()
                    formatter.format(makeSampleOutput())
                    formatter.format(makeSampleTestOutput())
                    files.replaceOutput(makeFormattedOutput())
                    files.replaceTestOutput(makeFormattedTestOutput())
                }
            }
        }
    }

    given(name = "сбой форматирования тестового вывода: исключение вышло наружу, вывод не тронут") {
        every { files.readContracts() } returns makeSampleContracts()
        every { formatter.format(makeSampleOutput()) } returns makeFormattedOutput()
        every { formatter.format(makeSampleTestOutput()) } throws IllegalStateException(FORMATTING_MESSAGE)
        `when` {
            shouldThrowWithMessageTest<IllegalStateException>(message = FORMATTING_MESSAGE) {
                generator.generate()
            }
            then {
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                    files.readThemes()
                    formatter.format(makeSampleOutput())
                    formatter.format(makeSampleTestOutput())
                }
            }
        }
    }

    given(
        name = "цель renderers: вывод заменён интерфейсом отрисовки, тестовый вывод — мостом и спекой Render " +
            "по образцу реализации",
    ) {
        every { files.readContracts() } returns makeRenderedContracts()
        every { formatter.format(makeRenderersOutput()) } returns makeFormattedOutput()
        every { formatter.format(makeRenderersTestOutput()) } returns makeFormattedTestOutput()
        val rendering = Generator(
            files = files,
            formatter = formatter,
            basePackage = OUTPUT_PACKAGE,
            target = GeneratorTarget.RENDERERS,
            sections = emptyMap(),
        )
        `when` {
            val problems = rendering.generate()
            then {
                problems shouldBe emptyList<Problem>()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                    files.readThemes()
                    formatter.format(makeRenderersOutput())
                    formatter.format(makeRenderersTestOutput())
                    files.replaceOutput(makeFormattedOutput())
                    files.replaceTestOutput(makeFormattedTestOutput())
                }
            }
        }
    }

    given(name = "неизвестное поле: ошибка с местом, вывод не тронут") {
        every { files.readContracts() } returns makeUnknownContracts()
        `when` {
            val problems = generator.generate()
            then {
                problems shouldBe makeUnknownProblems()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                }
            }
        }
    }

    given(name = "незнакомая конструкция в схеме при верных контрактах: ошибка, вывод не тронут") {
        every { files.readSchema() } returns makeUnknownSchema()
        every { files.readContracts() } returns makeSampleContracts()
        val checking = Generator(
            files = files,
            formatter = formatter,
            basePackage = OUTPUT_PACKAGE,
            target = GeneratorTarget.MODELS,
            sections = makeGeneratorSections(),
        )
        `when` {
            val problems = checking.generate()
            then {
                problems shouldBe makeSchemaProblems()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                }
            }
        }
    }

    given(name = "незнакомая конструкция в схеме и неизвестное поле: обе ошибки, вывод не тронут") {
        every { files.readSchema() } returns makeUnknownSchema()
        every { files.readContracts() } returns makeUnknownContracts()
        val checking = Generator(
            files = files,
            formatter = formatter,
            basePackage = OUTPUT_PACKAGE,
            target = GeneratorTarget.MODELS,
            sections = makeGeneratorSections(),
        )
        `when` {
            val problems = checking.generate()
            then {
                problems shouldBe makeSchemaAndReadProblems()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                }
            }
        }
    }

    given(name = "битая ссылка: ошибка связывания, вывод не тронут") {
        every { files.readContracts() } returns makeBrokenContracts()
        `when` {
            val problems = generator.generate()
            then {
                problems shouldBe makeBrokenGeneratorProblems()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                }
            }
        }
    }

    given(name = "роль без имён в теме: ошибка, вывод не тронут") {
        every { files.readContracts() } returns makeRoleContracts()
        `when` {
            val problems = generator.generate()
            then {
                problems shouldBe makeThemeProblems()
                verifySequence {
                    files.readSchema()
                    files.readContracts()
                    files.readThemes()
                }
            }
        }
    }
})
