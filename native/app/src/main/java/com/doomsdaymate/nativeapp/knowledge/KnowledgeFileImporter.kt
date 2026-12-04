package com.doomsdaymate.nativeapp.knowledge

import com.google.gson.JsonParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.time.Instant

/**
 * Strict offline file importer. It never opens URLs, downloads content or auto-verifies claims.
 * JSON files contain source metadata; CSV files use a source supplied by the caller.
 */
object KnowledgeFileImporter {
    const val MAX_FILE_BYTES = 1_048_576
    const val MAX_CLAIMS = 5_000

    fun readLimited(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        input.use { stream ->
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                require(output.size() + count <= MAX_FILE_BYTES) { "Файл превышает лимит 1 МБ" }
                output.write(buffer, 0, count)
            }
        }
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return decoder.decode(ByteBuffer.wrap(output.toByteArray())).toString()
    }

    fun parseJson(content: String): KnowledgeImportPackage {
        require(content.toByteArray(StandardCharsets.UTF_8).size <= MAX_FILE_BYTES) { "Файл превышает лимит 1 МБ" }
        val root = JsonParser.parseString(content).asJsonObject
        require(root.keySet().all { it in setOf("schemaVersion", "source", "sourceVersion", "claims", "conflicts") }) {
            "Обнаружены неизвестные поля верхнего уровня"
        }
        require(root.get("schemaVersion")?.asInt == 1) { "Поддерживается только schemaVersion=1" }
        val sourceJson = root.getAsJsonObject("source") ?: error("Нет source")
        require(sourceJson.keySet().all { it in setOf("id", "title", "url", "publisher", "language", "sourceType", "publishedAt", "accessedAt", "evidenceGroup") }) {
            "Неизвестное поле в source"
        }
        val source = KnowledgeSource(
            id = sourceJson.requiredString("id"),
            title = sourceJson.requiredString("title"),
            url = sourceJson.requiredString("url").also { require(it.startsWith("https://")) { "Разрешены только HTTPS-ссылки" } },
            publisher = sourceJson.requiredString("publisher"),
            language = sourceJson.requiredString("language"),
            sourceType = SourceType.valueOf(sourceJson.requiredString("sourceType")),
            publishedAt = sourceJson.optionalInstant("publishedAt"),
            accessedAt = sourceJson.requiredInstant("accessedAt"),
            evidenceGroup = sourceJson.requiredString("evidenceGroup")
        )
        val sourceVersion = root.requiredString("sourceVersion")
        val claimsJson = root.getAsJsonArray("claims") ?: error("Нет массива claims")
        require(claimsJson.size() in 1..MAX_CLAIMS) { "Число утверждений должно быть от 1 до $MAX_CLAIMS" }
        val ids = mutableSetOf<String>()
        val claims = claimsJson.map { item ->
            val obj = item.asJsonObject
            require(obj.keySet().all { it in setOf("id", "subject", "predicate", "value", "gameVersion", "language", "publishedAt", "checkedAt", "notes") }) {
                "Неизвестное поле в claim"
            }
            val id = obj.requiredString("id")
            require(ids.add(id)) { "Повторяется ID утверждения: $id" }
            KnowledgeClaim(
                id = id, subject = obj.requiredString("subject"), predicate = obj.requiredString("predicate"),
                value = obj.requiredString("value"), gameVersion = obj.requiredString("gameVersion"),
                language = obj.requiredString("language"), sourceIds = setOf(source.id),
                publishedAt = obj.optionalInstant("publishedAt"), checkedAt = obj.requiredInstant("checkedAt"),
                status = ClaimStatus.UNREVIEWED, notes = obj.optionalString("notes")
            )
        }
        val conflictsJson = root.getAsJsonArray("conflicts")
        val conflicts = conflictsJson?.map { item ->
            val obj = item.asJsonObject
            require(obj.keySet().all { it in setOf("id", "claimIds", "explanation") }) { "Неизвестное поле в conflict" }
            val refs = obj.getAsJsonArray("claimIds").map { it.asString }.toSet()
            require(refs.size >= 2 && refs.all { it in ids }) { "Конфликт ссылается на неизвестные утверждения" }
            ClaimConflict(obj.requiredString("id"), refs, obj.requiredString("explanation"))
        } ?: emptyList()
        val fingerprint = sha256(content)
        return KnowledgeImportPackage(source, sourceVersion, fingerprint, claims, conflicts)
    }

    /** Stable identity makes repeated CSV imports idempotent in the Android picker. */
    fun csvSourceIdFor(url: String, publisher: String): String {
        require(url.trim().startsWith("https://")) { "Разрешены только HTTPS-ссылки" }
        require(publisher.isNotBlank()) { "Не указан издатель" }
        return "csv-" + sha256("${url.trim()}|${publisher.trim()}").take(32)
    }

    fun parseCsv(content: String, source: KnowledgeSource, sourceVersion: String): KnowledgeImportPackage {
        require(content.toByteArray(StandardCharsets.UTF_8).size <= MAX_FILE_BYTES) { "Файл превышает лимит 1 МБ" }
        require(source.url.startsWith("https://")) { "Разрешены только HTTPS-ссылки" }
        require(sourceVersion.isNotBlank())
        val rows = parseCsvRows(content)
        require(rows.size >= 2) { "CSV должен содержать заголовок и хотя бы одну строку" }
        val header = rows.first()
        val expected = listOf("id", "subject", "predicate", "value", "gameVersion", "language", "publishedAt", "checkedAt", "notes")
        require(header == expected) { "Неверные столбцы CSV. Ожидается: ${expected.joinToString(",")}" }
        require(rows.size - 1 <= MAX_CLAIMS) { "Слишком много утверждений" }
        val ids = mutableSetOf<String>()
        val claims = rows.drop(1).mapIndexed { index, row ->
            require(row.size == expected.size) { "Неверное число столбцов в строке ${index + 2}" }
            val values = expected.zip(row).toMap()
            val id = values.getValue("id").trim()
            require(id.isNotEmpty() && ids.add(id)) { "Пустой или повторяющийся ID в строке ${index + 2}" }
            KnowledgeClaim(
                id = id, subject = values.getValue("subject").trim(),
                predicate = values.getValue("predicate").trim(), value = values.getValue("value").trim(),
                gameVersion = values.getValue("gameVersion").trim(), language = values.getValue("language").trim(),
                sourceIds = setOf(source.id), publishedAt = values.getValue("publishedAt").trim().takeIf { it.isNotEmpty() }?.let(Instant::parse),
                checkedAt = Instant.parse(values.getValue("checkedAt").trim()),
                status = ClaimStatus.UNREVIEWED, notes = values.getValue("notes")
            )
        }
        return KnowledgeImportPackage(source, sourceVersion, sha256(content), claims)
    }

    private fun parseCsvRows(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var afterQuote = false
        var i = 0
        while (i < content.length) {
            val c = content[i]
            when {
                quoted && c == '"' && i + 1 < content.length && content[i + 1] == '"' -> { cell.append('"'); i++ }
                quoted && c == '"' -> { quoted = false; afterQuote = true }
                afterQuote && c == ',' -> {
                    row.add(cell.toString()); cell.setLength(0); afterQuote = false
                }
                afterQuote && (c == '\n' || c == '\r') -> {
                    row.add(cell.toString()); cell.setLength(0); afterQuote = false
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                    if (c == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                }
                afterQuote -> require(false) { "После закрывающей кавычки CSV допускается только разделитель или конец строки" }
                c == '"' && cell.isEmpty() -> quoted = true
                c == '"' -> require(false) { "Кавычка внутри некавыченного поля CSV" }
                !quoted && c == ',' -> { row.add(cell.toString()); cell.setLength(0) }
                !quoted && (c == '\n' || c == '\r') -> {
                    row.add(cell.toString()); cell.setLength(0)
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                    if (c == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                }
                else -> cell.append(c)
            }
            i++
        }
        require(!quoted) { "Незакрытая кавычка в CSV" }
        row.add(cell.toString())
        if (row.any { it.isNotEmpty() }) rows.add(row)
        return rows
    }

    private fun sha256(value: String): String = java.security.MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private fun com.google.gson.JsonObject.requiredString(key: String): String =
        get(key)?.takeIf { !it.isJsonNull }?.asString?.trim()?.also { require(it.isNotEmpty()) { "Пустое поле: $key" } }
            ?: error("Нет обязательного поля: $key")

    private fun com.google.gson.JsonObject.optionalString(key: String): String =
        get(key)?.takeIf { !it.isJsonNull }?.asString ?: ""

    private fun com.google.gson.JsonObject.requiredInstant(key: String): Instant =
        Instant.parse(requiredString(key))

    private fun com.google.gson.JsonObject.optionalInstant(key: String): Instant? =
        get(key)?.takeIf { !it.isJsonNull && it.asString.isNotBlank() }?.asString?.let(Instant::parse)
}
