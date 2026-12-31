package io.github.nakulov.uidesign.generator.launch

import io.github.nakulov.uidesign.generator.emitting.OUTPUT_PACKAGE

const val CONTRACTS_DIR = "repo/contracts"
const val SCHEMA_FILE = "repo/schemas/contract.schema.json"
const val THEMES_DIR = "repo/themes/default"
const val EDITOR_CONFIG_FILE = "repo/.editorconfig"
const val OUTPUT_DIR = "build/generated/main"
const val TEST_OUTPUT_DIR = "build/generated/test"
const val TARGET_ARG = "--target"
const val CONTRACTS_ARG = "--contracts"
const val SCHEMA_ARG = "--schema"
const val THEMES_ARG = "--themes"
const val EDITOR_CONFIG_ARG = "--editorconfig"
const val OUTPUT_ARG = "--output"
const val TEST_OUTPUT_ARG = "--test-output"
const val PACKAGE_ARG = "--package"
const val MODELS_TARGET = "models"

internal fun makeModelsArgs(): List<String> {
    return makeArgs(target = MODELS_TARGET)
}

internal fun makeRenderersArgs(): List<String> {
    return makeArgs(target = "renderers")
}

internal fun makeUnknownTargetArgs(): List<String> {
    return makeArgs(target = "views")
}

internal fun makeReorderedArgs(): List<String> {
    return listOf(
        PACKAGE_ARG,
        OUTPUT_PACKAGE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TARGET_ARG,
        MODELS_TARGET,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
    )
}

internal fun makeNoPrefixArgs(): List<String> {
    return listOf(
        TARGET_ARG,
        MODELS_TARGET,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        "package",
        OUTPUT_PACKAGE,
    )
}

internal fun makeNoValueArgs(): List<String> {
    return listOf(
        TARGET_ARG,
        MODELS_TARGET,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        PACKAGE_ARG,
    )
}

internal fun makeRepeatedArgs(): List<String> {
    return listOf(
        TARGET_ARG,
        MODELS_TARGET,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        PACKAGE_ARG,
        OUTPUT_PACKAGE,
        OUTPUT_ARG,
        OUTPUT_DIR,
    )
}

internal fun makeUnknownNameArgs(): List<String> {
    return listOf(
        TARGET_ARG,
        MODELS_TARGET,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        "--theme",
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        PACKAGE_ARG,
        OUTPUT_PACKAGE,
    )
}

internal fun makeNoPackageArgs(): List<String> {
    return listOf(
        TARGET_ARG,
        MODELS_TARGET,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
    )
}

internal fun makeModelsArguments(): GeneratorArguments {
    return makeArguments(target = GeneratorTarget.MODELS)
}

internal fun makeRenderersArguments(): GeneratorArguments {
    return makeArguments(target = GeneratorTarget.RENDERERS)
}

private fun makeArgs(target: String): List<String> {
    return listOf(
        TARGET_ARG,
        target,
        CONTRACTS_ARG,
        CONTRACTS_DIR,
        SCHEMA_ARG,
        SCHEMA_FILE,
        THEMES_ARG,
        THEMES_DIR,
        EDITOR_CONFIG_ARG,
        EDITOR_CONFIG_FILE,
        OUTPUT_ARG,
        OUTPUT_DIR,
        TEST_OUTPUT_ARG,
        TEST_OUTPUT_DIR,
        PACKAGE_ARG,
        OUTPUT_PACKAGE,
    )
}

private fun makeArguments(target: GeneratorTarget): GeneratorArguments {
    return GeneratorArguments(
        target = target,
        contracts = CONTRACTS_DIR,
        schema = SCHEMA_FILE,
        themes = THEMES_DIR,
        editorConfig = EDITOR_CONFIG_FILE,
        output = OUTPUT_DIR,
        testOutput = TEST_OUTPUT_DIR,
        basePackage = OUTPUT_PACKAGE,
    )
}
