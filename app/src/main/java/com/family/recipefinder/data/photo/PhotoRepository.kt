package com.family.recipefinder.data.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.family.recipefinder.data.SuggestionRepository
import com.family.recipefinder.model.Recipe
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface PhotoResult {
    data class Found(val photo: CommonsPhoto, val bitmap: Bitmap) : PhotoResult

    /** Wikimedia has no photograph that is surely of this dish. */
    data object NotFound : PhotoResult

    /** No internet, or Wikimedia didn't answer. */
    data object Failed : PhotoResult
}

/** Where the screens get their photos; the previews and tests supply their own. */
interface DishPhotos {
    /** What is known without waiting, so that going back to a screen doesn't flicker. */
    fun peek(recipe: Recipe): PhotoResult?

    /** @param keep for favourites: the photo is stored for good and opens offline. */
    suspend fun find(recipe: Recipe, keep: Boolean): PhotoResult
}

class PhotoRepository internal constructor(
    private val client: CommonsClient,
    private val keptDir: File,
    private val cacheDir: File,
) : DishPhotos {

    constructor(keptDir: File, cacheDir: File) : this(CommonsClient(), keptDir, cacheDir)

    private val memory = LruCache<String, PhotoResult>(12)

    /** One at a time: Wikimedia asks apps not to send requests in parallel. */
    private val turns = Semaphore(1)

    override fun peek(recipe: Recipe): PhotoResult? = memory.get(key(recipe))

    override suspend fun find(recipe: Recipe, keep: Boolean): PhotoResult = withContext(Dispatchers.IO) {
        val key = key(recipe)
        val result = read(keptDir, key)
            ?: read(cacheDir, key)?.also { if (keep) copyToKept(key) }
            ?: memory.get(key).takeIf { it == PhotoResult.NotFound }
            ?: turns.withPermit { download(recipe, key, if (keep) keptDir else cacheDir) }
        if (result != PhotoResult.Failed) memory.put(key, result)
        result
    }

    suspend fun forget(recipe: Recipe) = withContext(Dispatchers.IO) {
        val key = key(recipe)
        files(keptDir, key).toList().forEach { it.delete() }
    }

    private suspend fun download(recipe: Recipe, key: String, dir: File): PhotoResult = try {
        val photo = listOf(recipe.title, recipe.knownAs).filter { it.isNotBlank() }.distinctBy { PhotoPicker.words(it) }
            .firstNotNullOfOrNull { name -> PhotoPicker.pick(name, recipe.isVeg, client.search(name)) }
        if (photo == null) {
            PhotoResult.NotFound
        } else {
            val (image, details) = files(dir, key)
            dir.mkdirs()
            // The details are written last: without them a half-written image is ignored.
            image.writeBytes(client.get(photo.imageUrl))
            details.writeText(Json.encodeToString(photo))
            read(dir, key) ?: PhotoResult.NotFound
        }
    } catch (_: IOException) {
        PhotoResult.Failed
    }

    private fun read(dir: File, key: String): PhotoResult.Found? {
        val (image, details) = files(dir, key)
        if (!details.exists()) return null
        return try {
            decode(image)?.let { PhotoResult.Found(Json.decodeFromString(details.readText()), it) }
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
    }

    private fun copyToKept(key: String) {
        try {
            files(cacheDir, key).toList().zip(files(keptDir, key).toList()).forEach { (from, to) -> from.copyTo(to, overwrite = true) }
        } catch (_: IOException) {
            // Not vital: it is looked up again the next time the favourite is opened.
        }
    }

    private fun decode(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MIN_WIDTH) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun files(dir: File, key: String) = File(dir, "$key.jpg") to File(dir, "$key.json")

    /** The veg flag matters: a veg and a chicken biryani must not share a photo. Two recipes for one dish do. */
    private fun key(recipe: Recipe) =
        SuggestionRepository.titleKey(recipe.title).hashCode().toUInt().toString(16) + if (recipe.isVeg) "v" else "n"

    private companion object {
        const val MIN_WIDTH = 800
    }
}
