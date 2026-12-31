package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration

// Вывод для модуля renderers: на базовую модель — файл `<База>Renderers.kt` с интерфейсом отрисовки и `Render` и файл
// `<База>RenderContext.kt` с его общими аргументами; файлы — по пути: вывод детерминирован.
internal class RenderersOutput(
    basePackage: String,
    private val declarations: List<Declaration>,
) {

    private val names = KotlinNames(basePackage)
    private val files = KotlinFiles()
    private val renderers = RenderersEmitter(names)
    private val render = RenderEmitter(names, renderers)
    private val implementations = BaseImplementations(declarations)

    fun makeFiles(): List<TextFile> = declarations.filterIsInstance<Declaration.BaseType>()
        .flatMap { base -> listOf(makeRenderersFile(base), makeContextFile(base)) }
        .sortedBy { file -> file.path }

    private fun makeRenderersFile(base: Declaration.BaseType): TextFile {
        val found = implementations.getImplementations(base)
        val renderersClass = names.getRenderersClass(base.name)
        val spec = files.makeSpec(renderersClass.packageName, renderersClass.simpleName)
            .addType(renderers.getInterface(base, found))
        render.getFunctions(base, found)
            .forEach { function -> spec.addFunction(function) }
        return files.toTextFile(spec.build())
    }

    private fun makeContextFile(base: Declaration.BaseType): TextFile {
        val contextClass = names.getRenderContextClass(base.name)
        val spec = files.makeSpec(contextClass.packageName, contextClass.simpleName)
            .addType(render.getContext(base))
            .build()
        return files.toTextFile(spec)
    }
}
