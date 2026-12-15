
package com.example.travel_planning.network

import android.content.Context
import android.graphics.BitmapFactory
import com.example.travel_planning.utils.AtomicFiles
import com.example.travel_planning.utils.Place
import com.example.travel_planning.utils.parsePlaces
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit


suspend fun downloadPlacesJson(
    api: Api,
    context: Context
): List<Place>? {
    return withContext(Dispatchers.IO) {
        try {
            val response = api.getPlaces()

            if (!response.isSuccessful) {
                Log.e("JSON", "Ошибка загрузки: ${response.code()}")
                return@withContext null
            }

            val body = response.body()?.string()
                ?: return@withContext null

            val jsonObject = com.google.gson.JsonParser
                .parseString(body)
                .asJsonObject

            val placesArray = jsonObject.getAsJsonArray("places")
                ?: return@withContext null

            val places = parsePlaces(placesArray)
            if (places.isEmpty() || places.size != placesArray.size() ||
                places.distinctBy { it.id }.size != places.size
            ) {
                Log.w("JSON", "Получен пустой или неполный каталог мест")
                return@withContext null
            }

            val file = File(context.filesDir, "places.json")
            AtomicFiles.write(file, placesArray.toString())

            Log.d("JSON", "Места сохранены: ${places.size}")

            places
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("JSON", "Ошибка загрузки мест: ${e.message}", e)
            null
        }
    }
}

suspend fun downloadMetroStationsJson(
    api: Api,
    context: Context
): Boolean {
    return withContext(Dispatchers.IO) {
        try {
            val response = api.getMetroStations()

            if (!response.isSuccessful) {
                Log.e("JSON", "Ошибка загрузки станций: ${response.code()}")
                return@withContext false
            }

            val body = response.body()?.string()
                ?: return@withContext false

            val jsonObject = com.google.gson.JsonParser
                .parseString(body)
                .asJsonObject

            val stationsArray = jsonObject.getAsJsonArray("stations")
                ?: return@withContext false

            val file = File(context.filesDir, "metro_stations.json")
            AtomicFiles.write(file, stationsArray.toString())

            Log.d("JSON", "Станции метро сохранены: ${stationsArray.size()}")

            true
        } catch (e: Exception) {
            Log.e("JSON", "Ошибка загрузки станций метро: ${e.message}", e)
            false
        }
    }
}

private val imageClient = OkHttpClient.Builder()
    .callTimeout(15, TimeUnit.SECONDS)
    .build()
private val imageLocks = List(16) { Mutex() }

suspend fun downloadImage(context: Context, relativePath: String): File? {
    return withContext(Dispatchers.IO) {
        try {
            val originalPath = relativePath.trim().trimStart('/').removePrefix("data/")
            val url = ServerUrls.image(relativePath)
            val cacheDir = File(context.filesDir, "place_images").canonicalFile
            val file = File(cacheDir, originalPath.removePrefix("static/")).canonicalFile
            require(file.path.startsWith(cacheDir.path + File.separator))
            val legacyFile = File(context.filesDir, originalPath)
            val request = Request.Builder().url(url).build()
            imageLocks[Math.floorMod(file.hashCode(), imageLocks.size)].withLock {
                if (file.isImage()) return@withLock file
                if (legacyFile.isImage()) return@withLock legacyFile
                imageClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body ?: return@use null
                    val parent = requireNotNull(file.parentFile)
                    parent.mkdirs()
                    val temporary = File.createTempFile("photo-", ".tmp", parent)
                    try {
                        body.byteStream().use { input ->
                            temporary.outputStream().use { output -> input.copyTo(output) }
                        }
                        ensureActive()
                        if (!temporary.isImage() || !temporary.renameTo(file)) null else file
                    } finally {
                        temporary.delete()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Images", "Не удалось загрузить фото", e)
            null
        }
    }
}

private fun File.isImage(): Boolean {
    if (!isFile) return false
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    return options.outWidth > 0 && options.outHeight > 0
}
