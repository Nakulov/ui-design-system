package io.github.nakulov.uidesign.generator.launch

// Что выпускает запуск: модели и спеку образцов для :models или интерфейс отрисовки для :renderers; `argument` —
// значение `--target`.
internal enum class GeneratorTarget(
    val argument: String,
) {
    MODELS(argument = "models"),
    RENDERERS(argument = "renderers"),
}
