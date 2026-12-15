package com.familymed.app.security

import android.content.Context
import android.net.Uri
import com.familymed.app.data.BackupPayload
import com.familymed.app.data.FamilyMedRepository
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Packages SQLite snapshot JSON + all report attachments into a ZIP in memory,
 * then encrypts the entire archive with AES-256-GCM (.medbak).
 * Plaintext never touches cloud drives or external storage.
 */
object BackupManager {
    private val gson = Gson()

    fun reportsDir(context: Context): File =
        File(context.filesDir, "reports").apply { mkdirs() }

    suspend fun exportEncryptedBackup(
        context: Context,
        repository: FamilyMedRepository,
        password: String,
        targetUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = repository.exportSnapshot()
            val jsonBytes = gson.toJson(payload).toByteArray(Charsets.UTF_8)

            val zipBuffer = ByteArrayOutputStream()
            val dir = reportsDir(context)
            var fileCount = 0

            ZipOutputStream(zipBuffer).use { zos ->
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(jsonBytes)
                zos.closeEntry()

                payload.attachments.forEach { attachment ->
                    val file = File(dir, attachment.fileName)
                    if (file.exists() && file.isFile) {
                        zos.putNextEntry(ZipEntry("reports/${attachment.fileName}"))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        fileCount++
                    }
                }

                // Also package custom member avatar photos stored in reports/
                payload.members.forEach { member ->
                    val key = member.avatarKey.orEmpty()
                    if (key.startsWith("file:")) {
                        val avatarFileName = key.removePrefix("file:")
                        val file = File(dir, avatarFileName)
                        if (file.exists() && file.isFile) {
                            zos.putNextEntry(ZipEntry("reports/$avatarFileName"))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            }

            val encrypted = CryptoManager.encrypt(zipBuffer.toByteArray(), password)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(encrypted)
                out.flush()
            } ?: error("无法写入目标文件")

            fileCount
        }
    }

    suspend fun importEncryptedBackup(
        context: Context,
        repository: FamilyMedRepository,
        password: String,
        sourceUri: Uri
    ): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("无法读取备份文件")

            val plainZip = CryptoManager.decrypt(encrypted, password)
            val dir = reportsDir(context)
            var payload: BackupPayload? = null

            ZipInputStream(ByteArrayInputStream(plainZip)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name == "data.json" -> {
                                val json = zis.readBytes().toString(Charsets.UTF_8)
                                payload = gson.fromJson(json, BackupPayload::class.java)
                            }
                            entry.name.startsWith("reports/") -> {
                                val safeName = File(entry.name).name
                                if (safeName.isNotEmpty()) {
                                    val outFile = File(dir, safeName)
                                    outFile.outputStream().use { zis.copyTo(it) }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val parsed = payload ?: error("备份包内缺少 data.json")
            repository.replaceAllFromSnapshot(parsed)
            parsed
        }
    }
}
