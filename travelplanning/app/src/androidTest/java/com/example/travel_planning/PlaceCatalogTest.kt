package com.example.travel_planning

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.example.travel_planning.network.Api
import com.example.travel_planning.network.downloadPlacesJson
import com.example.travel_planning.utils.loadJsonListFromInternal
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Retrofit
import java.io.File

class PlaceCatalogTest {
    @Test
    fun keepsLastValidCatalogUntilAnotherValidDownload() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File.createTempFile("catalog-", ".test", target.cacheDir)
        check(directory.delete() && directory.mkdir())
        val context = object : ContextWrapper(target) {
            override fun getFilesDir(): File = directory
        }
        val responses = listOf(
            """{"places":[{"id":"old","name":"Museum"}]}""",
            """{"places":[]}""",
            """{"places":[{"id":"new","name":"Park"},{"id":"broken"}]}""",
            """{"places":[{"id":"new","name":"Park"},{"id":"new","name":"Duplicate"}]}""",
            """{"places":[{"id":"new","name":"Park"}]}"""
        ).iterator()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(responses.next().toResponseBody())
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(client)
            .build()
            .create(Api::class.java)

        try {
            assertEquals(listOf("old"), downloadPlacesJson(api, context)?.map { it.id })
            repeat(3) {
                assertNull(downloadPlacesJson(api, context))
                assertEquals(listOf("old"), loadJsonListFromInternal(context, "places.json").map { it.id })
            }
            assertEquals(listOf("new"), downloadPlacesJson(api, context)?.map { it.id })
            assertEquals(listOf("new"), loadJsonListFromInternal(context, "places.json").map { it.id })
        } finally {
            directory.deleteRecursively()
        }
    }
}
