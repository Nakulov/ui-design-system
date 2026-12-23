package io.github.nakulov.uidesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import kotlin.coroutines.EmptyCoroutineContext

// Исключение KT-TEST-6 (docs/project/architecture/README.md, «Правила»): спека Render вызывает @Composable-функцию, а
// композицию даёт только библиотека Compose. ui-test без нативной библиотеки skiko под ОС не запускается; первой
// композиции на runtime хватает: Render и мост к моку узлов не создают.
internal fun composeOnce(contentAction: @Composable () -> Unit) {
    val composition = Composition(applier = NoNodeApplier(), parent = Recomposer(EmptyCoroutineContext))
    composition.setContent(contentAction)
    composition.dispose()
}
