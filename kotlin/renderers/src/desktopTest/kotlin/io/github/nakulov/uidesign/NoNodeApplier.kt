package io.github.nakulov.uidesign

import androidx.compose.runtime.AbstractApplier

// Applier композиции composeOnce: интерфейс отрисовки и мост к моку узлов не создают — вставлять, двигать и удалять
// нечего.
internal class NoNodeApplier : AbstractApplier<Unit>(root = Unit) {

    override fun insertTopDown(index: Int, instance: Unit) {
        // Узлов нет: вставлять нечего.
    }

    override fun insertBottomUp(index: Int, instance: Unit) {
        // Узлов нет: вставлять нечего.
    }

    override fun remove(index: Int, count: Int) {
        // Узлов нет: удалять нечего.
    }

    override fun move(
        from: Int,
        to: Int,
        count: Int,
    ) {
        // Узлов нет: двигать нечего.
    }

    override fun onClear() {
        // Узлов нет: очищать нечего.
    }
}
