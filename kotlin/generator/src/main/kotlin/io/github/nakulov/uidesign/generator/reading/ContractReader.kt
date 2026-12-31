package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.files.TextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private const val JSON = ".json"
private const val DEFINITIONS = "definitions"
private const val DOCS = "docs"
private const val ROOT_DEPTH = 3
private const val ENTITY_SUBFOLDER_INDEX = 2
private const val NOT_OBJECT = "не JSON-объект"
private const val PATH_SEPARATOR = '/'
private val SERVICE_FILES = setOf(
    "figma.json",
    "docs.json",
    "preview.json",
)

// Пути — от папки contracts/: <слой>/<сущность>/<Имя>.json — главный контракт
// и <слой>/<сущность>/definitions/[<папки>/]<Имя>.json (docs/project/contracts/files.md); идентификатор — путь без
// `.json`. Из README сущности — «Поведение» главного контракта. Неизвестное поле, вид, тип или статус — ошибка
// с местом, а не пропуск.
internal class ContractReader {

    private val section = BehaviorSection()

    fun read(files: List<TextFile>): Checked<List<ContractSource>> {
        val textsByPath = files.associate { file -> file.path to file.text }
        val read = files.filter { file -> isContract(file.path) }
            .sortedBy { file -> file.path }
            .map { file -> readFile(file, textsByPath) }
        val problems = read.flatMap { checked -> checked.problems }
        // С ошибками контракты дальше не идут: генератор печатает ошибки и ничего не пишет.
        val sources = if (problems.isEmpty()) {
            read.mapNotNull { checked -> checked.value }
        } else {
            emptyList()
        }
        return Checked(value = sources, problems = problems)
    }

    private fun isContract(path: String): Boolean {
        val parts = path.split(PATH_SEPARATOR)
        val isJson = parts.last()
            .endsWith(JSON)
        return when {
            parts.size == ROOT_DEPTH -> isJson && parts.last() !in SERVICE_FILES
            parts.size > ROOT_DEPTH -> isJson && parts[ENTITY_SUBFOLDER_INDEX] == DEFINITIONS
            else -> false
        }
    }

    private fun readFile(file: TextFile, textsByPath: Map<String, String>): Checked<ContractSource?> {
        val path = "contracts/${file.path}"
        val json = runCatching { Json.parseToJsonElement(file.text) }
            .getOrNull() as? JsonObject
            ?: return Checked(value = null, problems = listOf(makeNotObjectProblem(path)))
        val id = file.path
            .removeSuffix(JSON)
        val parts = id.split(PATH_SEPARATOR)
        val root = Node(
            json = json,
            file = path,
            place = "",
        )
        // Главный контракт — единственный в корне сущности; имя может отличаться от каталога: color/ColorRole.json.
        val isPublic = parts.size == ROOT_DEPTH
        val source = ContractSource(
            id = id,
            root = root,
            isPublic = isPublic,
            behavior = textsByPath["${parts[0]}/${parts[1]}/$DOCS/${GeneratorFiles.README}"]
                ?.takeIf { _ -> isPublic }
                ?.let { readme -> section.findText(readme) },
        )
        return Checked(value = source, problems = findRootProblems(root))
    }

    private fun makeNotObjectProblem(path: String): Problem = Problem(
        file = path,
        place = "",
        message = NOT_OBJECT,
    )

    private fun findRootProblems(root: Node): List<Problem> = findKeyProblems(root, Constructs.rootKeys) +
        findTypeProblems(root, Constructs.kinds + Constructs.named) +
        root.getChildren(Constructs.PROPERTIES)
            .flatMap { prop -> findPropertyProblems(prop) } +
        root.getChildren(Constructs.OVERRIDES)
            .flatMap { item -> findKeyProblems(item, Constructs.overrideKeys) } +
        root.getChildren(Constructs.VALUES)
            .flatMap { value -> findValueProblems(value) } +
        root.getChildren(Constructs.ONE_OF)
            .flatMap { element -> findElementProblems(element) } +
        findValueTypeProblems(root) +
        findReleaseProblems(root)

    private fun findPropertyProblems(prop: Node): List<Problem> {
        val itemProblems = prop.findChild(Constructs.ITEMS)
            ?.let { items ->
                findKeyProblems(items, Constructs.itemKeys) + findTypeProblems(items, Constructs.primitives)
            }
            .orEmpty()
        return findKeyProblems(prop, Constructs.propertyKeys) +
            findTypeProblems(prop, Constructs.primitives + Constructs.ARRAY) +
            itemProblems +
            findReleaseProblems(prop)
    }

    private fun findValueProblems(value: Node): List<Problem> =
        findKeyProblems(value, Constructs.valueKeys) + findReleaseProblems(value)

    private fun findElementProblems(element: Node): List<Problem> = findKeyProblems(element, Constructs.elementKeys) +
        findTypeProblems(element, Constructs.primitives) +
        findReleaseProblems(element)

    private fun findValueTypeProblems(root: Node): List<Problem> {
        val reference = root.findChild(Constructs.VALUE_TYPE)
        return if (reference == null) {
            findChoiceProblems(
                root,
                Constructs.VALUE_TYPE,
                Constructs.primitives,
            )
        } else {
            findKeyProblems(reference, Constructs.referenceKeys)
        }
    }

    private fun findReleaseProblems(node: Node): List<Problem> {
        val release = node.findChild(Constructs.RELEASE_VERSIONS) ?: return emptyList()
        return findKeyProblems(release, Constructs.platforms) +
            release.keys
                .flatMap { platform -> findStatusProblems(release, platform) }
    }

    private fun findStatusProblems(release: Node, platform: String): List<Problem> {
        val versioned = release.findChild(platform)
        return if (versioned == null) {
            findChoiceProblems(
                release,
                platform,
                Constructs.statuses,
            )
        } else {
            findKeyProblems(versioned, Constructs.versionedKeys) +
                findChoiceProblems(
                    versioned,
                    Constructs.STATUS,
                    Constructs.statuses,
                )
        }
    }

    private fun findKeyProblems(node: Node, known: Set<String>): List<Problem> =
        (node.keys - known).map { key -> node.makeProblem(message = "неизвестное поле «$key»", key = key) }

    private fun findTypeProblems(node: Node, allowed: Set<String>): List<Problem> = findChoiceProblems(
        node,
        Constructs.TYPE,
        allowed,
    )

    private fun findChoiceProblems(
        node: Node,
        key: String,
        allowed: Set<String>,
    ): List<Problem> {
        val choice = node.findString(key) ?: return emptyList()
        return if (choice in allowed) {
            emptyList()
        } else {
            listOf(node.makeProblem(message = "неизвестное значение «$choice»", key = key))
        }
    }
}
