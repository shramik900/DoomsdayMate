package com.doomsdaymate.nativeapp.knowledge

import android.content.Context
import androidx.room.*
import androidx.room.withTransaction
import java.security.MessageDigest
import java.time.Instant

@Entity(tableName = "knowledge_sources")
data class KnowledgeSourceEntity(
    @PrimaryKey val id: String, val title: String, val url: String, val publisher: String,
    val language: String, val sourceType: String, val publishedAtEpochMs: Long?,
    val accessedAtEpochMs: Long, val evidenceGroup: String
)

@Entity(tableName = "knowledge_claim_revisions", indices = [Index(value = ["claimId", "revision"], unique = true)])
data class KnowledgeClaimRevisionEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val claimId: String, val revision: Int, val subject: String, val predicate: String,
    val value: String, val gameVersion: String, val language: String, val publishedAtEpochMs: Long?,
    val checkedAtEpochMs: Long, val status: String, val notes: String, val createdAtEpochMs: Long
)

@Entity(
    tableName = "claim_source_links",
    primaryKeys = ["claimRowId", "sourceId"],
    foreignKeys = [
        ForeignKey(entity = KnowledgeClaimRevisionEntity::class, parentColumns = ["rowId"], childColumns = ["claimRowId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = KnowledgeSourceEntity::class, parentColumns = ["id"], childColumns = ["sourceId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("sourceId")]
)
data class ClaimSourceLinkEntity(val claimRowId: Long, val sourceId: String)

@Entity(tableName = "claim_conflicts")
data class ClaimConflictEntity(
    @PrimaryKey val id: String, val claimIds: String, val explanation: String,
    val status: String, val resolution: String?, val resolvedAtEpochMs: Long?
)

@Entity(tableName = "knowledge_audit_log", indices = [Index("entityId"), Index("occurredAtEpochMs")])
data class KnowledgeAuditEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0, val entityType: String,
    val entityId: String, val action: String, val details: String, val occurredAtEpochMs: Long
)

@Entity(tableName = "source_import_batches", indices = [Index(value = ["sourceId", "sourceVersion"], unique = true)])
data class SourceImportBatchEntity(
    @PrimaryKey val batchId: String, val sourceId: String, val sourceVersion: String,
    val contentSha256: String, val importedAtEpochMs: Long, val itemCount: Int, val status: String
)

@Dao
interface KnowledgeDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertSource(source: KnowledgeSourceEntity): Long
    @Insert suspend fun insertClaimRevision(claim: KnowledgeClaimRevisionEntity): Long
    @Insert suspend fun insertClaimSourceLinks(links: List<ClaimSourceLinkEntity>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertConflict(conflict: ClaimConflictEntity): Long
    @Query("SELECT EXISTS(SELECT 1 FROM claim_conflicts WHERE id = :conflictId)")
    suspend fun conflictExists(conflictId: String): Boolean
    @Insert suspend fun insertAudit(event: KnowledgeAuditEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertImportBatch(batch: SourceImportBatchEntity): Long

    @Query("SELECT * FROM source_import_batches WHERE sourceId = :sourceId AND sourceVersion = :version LIMIT 1")
    suspend fun importBatch(sourceId: String, version: String): SourceImportBatchEntity?
    @Query("SELECT COALESCE(MAX(revision), 0) FROM knowledge_claim_revisions WHERE claimId = :claimId")
    suspend fun latestRevision(claimId: String): Int
    @Query("SELECT * FROM knowledge_claim_revisions WHERE claimId = :claimId ORDER BY revision DESC")
    suspend fun claimHistory(claimId: String): List<KnowledgeClaimRevisionEntity>
    @Query("SELECT * FROM knowledge_claim_revisions WHERE claimId = :claimId ORDER BY revision DESC LIMIT 1")
    suspend fun latestClaim(claimId: String): KnowledgeClaimRevisionEntity?
    @Query("SELECT * FROM claim_source_links WHERE claimRowId = :rowId")
    suspend fun sourcesForClaimRow(rowId: Long): List<ClaimSourceLinkEntity>
    @Query("SELECT * FROM knowledge_sources WHERE id = :sourceId")
    suspend fun source(sourceId: String): KnowledgeSourceEntity?
    @Query("UPDATE claim_conflicts SET status = :status, resolution = :resolution, resolvedAtEpochMs = :resolvedAt WHERE id = :conflictId")
    suspend fun updateConflictResolution(conflictId: String, status: String, resolution: String, resolvedAt: Long): Int
    @Query("SELECT * FROM knowledge_audit_log ORDER BY occurredAtEpochMs DESC")
    suspend fun auditHistory(): List<KnowledgeAuditEntity>
    @Query("SELECT * FROM source_import_batches ORDER BY importedAtEpochMs DESC")
    suspend fun importHistory(): List<SourceImportBatchEntity>
}

@Database(
    entities = [KnowledgeSourceEntity::class, KnowledgeClaimRevisionEntity::class, ClaimSourceLinkEntity::class,
        ClaimConflictEntity::class, KnowledgeAuditEntity::class, SourceImportBatchEntity::class],
    version = 1, exportSchema = true
)
abstract class KnowledgeDatabase : RoomDatabase() {
    abstract fun knowledgeDao(): KnowledgeDao
    companion object {
        @Volatile private var instance: KnowledgeDatabase? = null
        fun get(context: Context): KnowledgeDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, KnowledgeDatabase::class.java, "doomsday_knowledge.db")
                .build().also { instance = it }
        }
    }
}

/** Parsed, validated input. Network crawling and untrusted file parsing remain outside this persistence layer. */
data class KnowledgeImportPackage(
    val source: KnowledgeSource, val sourceVersion: String, val contentFingerprint: String,
    val claims: List<KnowledgeClaim>, val conflicts: List<ClaimConflict> = emptyList()
)

sealed interface KnowledgeImportResult {
    data class Imported(val batchId: String, val claimRevisions: Int) : KnowledgeImportResult
    data object AlreadyImported : KnowledgeImportResult
}

class KnowledgeRepository(private val database: KnowledgeDatabase) {
    private val dao = database.knowledgeDao()

    suspend fun importJsonFile(input: java.io.InputStream): KnowledgeImportResult =
        importPackage(KnowledgeFileImporter.parseJson(KnowledgeFileImporter.readLimited(input)))

    suspend fun importCsvFile(
        input: java.io.InputStream,
        source: KnowledgeSource,
        sourceVersion: String
    ): KnowledgeImportResult = importPackage(
        KnowledgeFileImporter.parseCsv(KnowledgeFileImporter.readLimited(input), source, sourceVersion)
    )
    suspend fun importPackage(input: KnowledgeImportPackage): KnowledgeImportResult {
        require(input.sourceVersion.isNotBlank() && input.contentFingerprint.isNotBlank())
        require(input.source.url.startsWith("https://")) { "Only HTTPS source URLs are accepted" }
        require(input.claims.map { it.id }.distinct().size == input.claims.size) { "Duplicate claim IDs in import package" }
        require(input.claims.all { input.source.id in it.sourceIds }) { "Every imported claim must cite the package source" }
        require(input.conflicts.map { it.id }.distinct().size == input.conflicts.size) {
            "Duplicate conflict IDs in import package"
        }
        require(input.conflicts.all { conflict -> conflict.claimIds.all { id -> input.claims.any { it.id == id } } }) {
            "Imported conflicts may reference only claims in this package"
        }
        val fingerprint = input.contentFingerprint.takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) }?.lowercase()
            ?: sha256(input.contentFingerprint)

        return database.withTransaction {
            val previousBatch = dao.importBatch(input.source.id, input.sourceVersion)
            if (previousBatch != null) {
                check(previousBatch.contentSha256 == fingerprint) {
                    "Эта версия источника уже импортировалась с другим содержимым. Укажите новую версию источника."
                }
                return@withTransaction KnowledgeImportResult.AlreadyImported
            }
            input.conflicts.forEach { conflict ->
                check(!dao.conflictExists(conflict.id)) {
                    "Конфликт с ID ${conflict.id} уже существует. Используйте новый ID, чтобы сохранить историю."
                }
            }
            val now = Instant.now().toEpochMilli()
            dao.insertSource(input.source.toEntity())
            val storedSource = dao.source(input.source.id) ?: error("Source could not be persisted")
            val batchId = input.source.id + ":" + input.sourceVersion
            val batch = SourceImportBatchEntity(
                batchId, storedSource.id, input.sourceVersion, fingerprint, now, input.claims.size, "IMPORTED"
            )
            check(dao.insertImportBatch(batch) != -1L) { "Import batch already exists" }

            var revisions = 0
            input.claims.forEach { claim ->
                val revision = dao.latestRevision(claim.id) + 1
                val rowId = dao.insertClaimRevision(claim.copy(status = ClaimStatus.UNREVIEWED).toRevisionEntity(revision, now))
                dao.insertClaimSourceLinks(claim.sourceIds.map { ClaimSourceLinkEntity(rowId, it) })
                dao.insertAudit(KnowledgeAuditEntity(
                    entityType = "CLAIM", entityId = claim.id,
                    action = if (revision == 1) "IMPORTED" else "NEW_REVISION_IMPORTED",
                    details = "revision=" + revision + "; gameVersion=" + claim.gameVersion + "; batch=" + batchId,
                    occurredAtEpochMs = now
                ))
                revisions++
            }
            input.conflicts.forEach { conflict ->
                check(dao.insertConflict(ClaimConflictEntity(
                    conflict.id, conflict.claimIds.sorted().joinToString("|"), conflict.explanation,
                    conflict.status.name, conflict.resolution, conflict.resolvedAt?.toEpochMilli()
                )) != -1L) { "Conflict could not be persisted: ${conflict.id}" }
                dao.insertAudit(KnowledgeAuditEntity(
                    entityType = "CONFLICT", entityId = conflict.id, action = "IMPORTED",
                    details = "status=" + conflict.status, occurredAtEpochMs = now
                ))
            }
            dao.insertAudit(KnowledgeAuditEntity(
                entityType = "SOURCE", entityId = storedSource.id, action = "SOURCE_VERSION_IMPORTED",
                details = "version=" + input.sourceVersion + "; sha256=" + fingerprint + "; items=" + input.claims.size,
                occurredAtEpochMs = now
            ))
            KnowledgeImportResult.Imported(batchId, revisions)
        }
    }

    suspend fun reviseClaimStatus(claimId: String, status: ClaimStatus, notes: String): Boolean =
        database.withTransaction {
            val previous = dao.latestClaim(claimId) ?: return@withTransaction false
            val now = Instant.now().toEpochMilli()
            val nextRevision = previous.copy(
                rowId = 0,
                revision = previous.revision + 1,
                status = status.name,
                notes = notes,
                checkedAtEpochMs = now,
                createdAtEpochMs = now
            )
            val newRowId = dao.insertClaimRevision(nextRevision)
            val links = dao.sourcesForClaimRow(previous.rowId)
            if (links.isNotEmpty()) {
                dao.insertClaimSourceLinks(links.map { ClaimSourceLinkEntity(newRowId, it.sourceId) })
            }
            dao.insertAudit(KnowledgeAuditEntity(
                entityType = "CLAIM",
                entityId = claimId,
                action = "STATUS_REVIEWED",
                details = "from=" + previous.status + "; to=" + status.name + "; revision=" + nextRevision.revision + "; notes=" + notes,
                occurredAtEpochMs = now
            ))
            true
        }

    suspend fun resolveConflict(conflictId: String, resolution: String): Boolean =
        database.withTransaction {
            require(resolution.isNotBlank())
            val now = Instant.now().toEpochMilli()
            val changed = dao.updateConflictResolution(conflictId, ConflictStatus.RESOLVED.name, resolution, now)
            if (changed == 1) {
                dao.insertAudit(KnowledgeAuditEntity(
                    entityType = "CONFLICT",
                    entityId = conflictId,
                    action = "RESOLVED",
                    details = resolution,
                    occurredAtEpochMs = now
                ))
            }
            changed == 1
        }

    suspend fun claimHistory(claimId: String) = dao.claimHistory(claimId)
    suspend fun auditHistory() = dao.auditHistory()
    suspend fun importHistory() = dao.importHistory()
}

private fun KnowledgeSource.toEntity() = KnowledgeSourceEntity(
    id, title, url, publisher, language, sourceType.name, publishedAt?.toEpochMilli(),
    accessedAt.toEpochMilli(), evidenceGroup
)

private fun KnowledgeClaim.toRevisionEntity(revision: Int, now: Long) = KnowledgeClaimRevisionEntity(
    claimId = id, revision = revision, subject = subject, predicate = predicate, value = value,
    gameVersion = gameVersion, language = language, publishedAtEpochMs = publishedAt?.toEpochMilli(),
    checkedAtEpochMs = checkedAt.toEpochMilli(), status = status.name, notes = notes, createdAtEpochMs = now
)

private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
    .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
