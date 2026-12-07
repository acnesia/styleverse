package com.acnesia.styleverse.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class RestoreSummary(val clothing: Int, val looks: Int)

/** Local ZIP backup. The provider API key and encrypted secret preferences are deliberately excluded. */
class BackupManager(private val context: Context, private val repository: StyleverseRepository) {
    fun export(uri: Uri): Int {
        val clothes = kotlinx.coroutines.runBlocking { repository.allClothing() }
        val looks = kotlinx.coroutines.runBlocking { repository.allLooks() }
        val photoEntries = mutableListOf<Pair<String, File>>()
        val clothingJson = JSONArray()
        clothes.forEach { item ->
            val storedPhoto = item.imagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile }
            val archivePath = storedPhoto?.let { file ->
                val path = "photos/${item.id}-${file.name.substringAfterLast('/') .take(100)}"
                photoEntries += path to file
                path
            }.orEmpty()
            clothingJson.put(JSONObject()
                .put("id", item.id)
                .put("name", item.name)
                .put("category", item.category)
                .put("primaryColor", item.primaryColor)
                .put("secondaryColor", item.secondaryColor)
                .put("pattern", item.pattern)
                .put("material", item.material)
                .put("fit", item.fit)
                .put("style", item.style)
                .put("season", item.season)
                .put("formality", item.formality)
                .put("favorite", item.isFavorite)
                .put("laundry", item.isLaundry)
                .put("lastWornEpoch", item.lastWornEpoch)
                .put("createdAt", item.createdAt)
                .put("photo", archivePath))
        }
        val looksJson = JSONArray()
        looks.forEach { look ->
            looksJson.put(JSONObject()
                .put("title", look.title)
                .put("style", look.style)
                .put("occasion", look.occasion)
                .put("itemIds", JSONArray(look.ids()))
                .put("score", look.score)
                .put("explanation", look.explanation)
                .put("source", look.source)
                .put("rating", look.rating)
                .put("wornAt", look.wornAt)
                .put("createdAt", look.createdAt))
        }
        val manifest = JSONObject()
            .put("format", "styleverse-backup")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("clothing", clothingJson)
            .put("looks", looksJson)
        context.contentResolver.openOutputStream(uri)?.use { output ->
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                photoEntries.forEach { (entryName, file) ->
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } ?: throw IllegalStateException("Impossible d'écrire le fichier de sauvegarde.")
        return clothes.size
    }

    fun restore(uri: Uri): RestoreSummary {
        val imageByArchivePath = mutableMapOf<String, String>()
        var manifestText: String? = null
        var totalPhotoBytes = 0L
        val photoDir = File(context.filesDir, "clothing").apply { mkdirs() }
        val incoming = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Impossible de lire la sauvegarde.")
        ZipInputStream(BufferedInputStream(incoming)).use { zip ->
            var entry = zip.nextEntry
            var count = 0
            while (entry != null) {
                count++
                require(count <= 2000) { "La sauvegarde contient trop d'éléments." }
                val name = entry.name
                require(!name.startsWith('/') && !name.contains("..")) { "Chemin incorrect dans la sauvegarde." }
                when {
                    name == "backup.json" -> {
                        val bytes = zip.readBounded(5L * 1024 * 1024)
                        manifestText = String(bytes, Charsets.UTF_8)
                    }
                    name.startsWith("photos/") && !entry.isDirectory -> {
                        val target = File(photoDir, "restored_${UUID.randomUUID()}.jpg")
                        try {
                            target.outputStream().use { out ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val size = zip.read(buffer)
                                    if (size < 0) break
                                    totalPhotoBytes += size
                                    require(totalPhotoBytes <= 300L * 1024 * 1024) { "Les photos de cette sauvegarde dépassent 300 Mo." }
                                    out.write(buffer, 0, size)
                                }
                            }
                        } catch (error: Exception) {
                            target.delete()
                            throw error
                        }
                        imageByArchivePath[name] = target.absolutePath
                    }
                    else -> throw IllegalArgumentException("La sauvegarde contient un élément non reconnu.")
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val root = JSONObject(manifestText ?: throw IllegalArgumentException("Le fichier ne contient pas une sauvegarde StyleVerse."))
        require(root.optString("format") == "styleverse-backup" && root.optInt("version") == 1) {
            "Cette version de sauvegarde n'est pas prise en charge."
        }
        val ids = mutableMapOf<Long, Long>()
        val clothes = root.optJSONArray("clothing") ?: JSONArray()
        require(clothes.length() <= 5000) { "La sauvegarde contient trop de vêtements." }
        for (i in 0 until clothes.length()) {
            val row = clothes.getJSONObject(i)
            val oldId = row.optLong("id")
            val photo = row.optString("photo").takeIf { it.startsWith("photos/") }?.let(imageByArchivePath::get).orEmpty()
            val newId = kotlinx.coroutines.runBlocking {
                repository.saveClothing(
                    ClothingEntity(
                        name = row.optString("name", "Vêtement"),
                        category = row.optString("category", "Accessoires"),
                        primaryColor = row.optString("primaryColor", "Inconnue"),
                        secondaryColor = row.optString("secondaryColor", ""),
                        pattern = row.optString("pattern", "Uni"),
                        material = row.optString("material", ""),
                        fit = row.optString("fit", ""),
                        style = row.optString("style", "Casual"),
                        season = row.optString("season", "Toutes saisons"),
                        formality = row.optInt("formality", 2).coerceIn(1, 5),
                        imagePath = photo,
                        isFavorite = row.optBoolean("favorite"),
                        isLaundry = row.optBoolean("laundry"),
                        lastWornEpoch = row.optLong("lastWornEpoch"),
                        createdAt = row.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            ids[oldId] = newId
        }
        val savedLooks = root.optJSONArray("looks") ?: JSONArray()
        require(savedLooks.length() <= 5000) { "La sauvegarde contient trop de looks." }
        var restoredLookCount = 0
        for (i in 0 until savedLooks.length()) {
            val row = savedLooks.getJSONObject(i)
            val oldIds = row.optJSONArray("itemIds") ?: JSONArray()
            val mapped = (0 until oldIds.length()).mapNotNull { index -> ids[oldIds.optLong(index)] }
            if (mapped.isEmpty()) continue
            kotlinx.coroutines.runBlocking {
                repository.saveLook(
                    LookEntity(
                        title = row.optString("title", "Look importé"),
                        style = row.optString("style", "Casual"),
                        occasion = row.optString("occasion", "Quotidien"),
                        itemIds = mapped.joinToString(","),
                        score = row.optInt("score", 0).coerceIn(0, 100),
                        explanation = row.optString("explanation", ""),
                        source = "Importé",
                        rating = row.optInt("rating", 0).coerceIn(-1, 1),
                        wornAt = row.optLong("wornAt"),
                        createdAt = row.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            restoredLookCount++
        }
        return RestoreSummary(clothes.length(), restoredLookCount)
    }

    private fun ZipInputStream.readBounded(maxBytes: Long): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val size = read(buffer)
            if (size < 0) break
            total += size
            require(total <= maxBytes) { "Le fichier de sauvegarde est trop volumineux." }
            output.write(buffer, 0, size)
        }
        return output.toByteArray()
    }
}
