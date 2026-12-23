package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.linking.Declaration

// Реализации базовой модели по имени: функции интерфейса отрисовки, ветки `Render` и функции моста спеки идут в одном
// порядке, который не зависит от порядка контрактов.
internal class BaseImplementations(
    private val declarations: List<Declaration>,
) {

    fun getImplementations(base: Declaration.BaseType): List<Declaration.ObjectType> =
        declarations.filterIsInstance<Declaration.ObjectType>()
            .filter { declaration -> declaration.parent == base.name }
            .sortedBy { declaration ->
                declaration.name
                    .simple
            }
}
