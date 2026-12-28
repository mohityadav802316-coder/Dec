package com.peewee.block.networkfree

import android.content.Context
import com.peewee.block.database.DomainEntity
import com.peewee.block.database.DomainListTypes
import com.peewee.block.database.VerificationStatuses
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

class LocalBackupManager(private val context: Context) {
    private val backupDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    private val latestBackupFile: File
        get() = File(backupDir, "domains_latest_backup.json")

    fun sha256(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeDomainsChecksum(domains: List<DomainEntity>): String {
        val canonical = domains
            .sortedBy { it.domainName }
            .joinToString("\n") { "${it.domainName}|${it.listType}|${it.category}|${it.verificationStatus}" }
        return sha256(canonical)
    }

    fun exportToJson(domains: List<DomainEntity>, version: Int): String {
        val array = JSONArray()
        domains.forEach { d ->
            array.put(
                JSONObject().apply {
                    put("domain_name", d.domainName)
                    put("category", d.category)
                    put("source", d.source)
                    put("verification_status", d.verificationStatus)
                    put("list_type", d.listType)
                    put("created_at", d.createdAt)
                    put("updated_at", d.updatedAt)
                    put("user_modified", d.userModified)
                }
            )
        }
        return JSONObject().apply {
            put("schema", "peewee_block_v2")
            put("version", version)
            put("exported_at", System.currentTimeMillis())
            put("count", domains.size)
            put("checksum", computeDomainsChecksum(domains))
            put("domains", array)
        }.toString(2)
    }

    fun parseFromJson(jsonText: String): Result<List<DomainEntity>> = runCatching {
        val root = JSONObject(jsonText)
        val array = root.getJSONArray("domains")
        val now = System.currentTimeMillis()
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val name = item.optString("domain_name").trim().lowercase().removePrefix("www.")
                if (name.isEmpty()) continue
                add(
                    DomainEntity(
                        domainName = name,
                        category = item.optString("category", "CUSTOM"),
                        source = item.optString("source", "IMPORTED_JSON"),
                        verificationStatus = item.optString(
                            "verification_status",
                            VerificationStatuses.UNVERIFIED
                        ),
                        listType = item.optString("list_type", DomainListTypes.BLOCKLIST),
                        createdAt = item.optLong("created_at", now),
                        updatedAt = item.optLong("updated_at", now),
                        userModified = item.optBoolean("user_modified", true)
                    )
                )
            }
        }
    }

    fun saveSnapshot(domains: List<DomainEntity>, version: Int): File {
        val json = exportToJson(domains, version)
        latestBackupFile.writeText(json, Charsets.UTF_8)
        return latestBackupFile
    }

    fun hasSnapshot(): Boolean = latestBackupFile.exists() && latestBackupFile.length() > 0L

    fun loadSnapshot(): Result<List<DomainEntity>> {
        if (!hasSnapshot()) return Result.failure(IllegalStateException("कोई लोकल बैकअप उपलब्ध नहीं है"))
        return parseFromJson(latestBackupFile.readText(Charsets.UTF_8))
    }

    fun loadBundledSeed(): List<DomainEntity> {
        val now = System.currentTimeMillis()
        return runCatching {
            context.assets.open("seed_domains.csv").bufferedReader().useLines { lines ->
                lines.drop(1)
                    .mapNotNull { line ->
                        val parts = line.split(',')
                        if (parts.size < 5) return@mapNotNull null
                        val name = parts[0].trim().lowercase().removePrefix("www.")
                        if (name.isEmpty()) return@mapNotNull null
                        DomainEntity(
                            domainName = name,
                            category = parts[1].trim(),
                            source = parts[2].trim(),
                            verificationStatus = parts[3].trim(),
                            listType = parts[4].trim(),
                            createdAt = now,
                            updatedAt = now,
                            userModified = false
                        )
                    }.toList()
            }
        }.getOrDefault(emptyList())
    }
}
