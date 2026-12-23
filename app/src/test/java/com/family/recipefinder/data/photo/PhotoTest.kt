package com.family.recipefinder.data.photo

import android.app.Application
import android.graphics.Bitmap
import com.family.recipefinder.TestData.tomatoPappu
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], application = Application::class)
class PhotoTest {

    @get:Rule
    val folder = TemporaryFolder()
    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    private fun file(title: String, rank: Int = 1, uploaded: String = "2015-01-01T00:00:00Z", camera: Boolean = false, notes: String = "", mime: String = "image/jpeg") =
        CommonsFile("File:$title.jpg", rank, mime, "https://x/$title.jpg", "https://p", uploaded, camera, "Someone", "CC BY 2.0", notes)

    private fun picked(dish: String, vararg files: CommonsFile, veg: Boolean = true) =
        PhotoPicker.pick(dish, veg, files.toList())?.imageUrl?.removePrefix("https://x/")?.removeSuffix(".jpg")

    @Test
    fun `only real photographs`() {
        assertTrue(PhotoPicker.isRealPhoto(file("Dosa")))
        assertFalse("Recent, no camera", PhotoPicker.isRealPhoto(file("Dosa", uploaded = "2024-05-01T00:00:00Z")))
        assertTrue("Recent, with a camera", PhotoPicker.isRealPhoto(file("Dosa", uploaded = "2024-05-01T00:00:00Z", camera = true)))
        assertFalse(PhotoPicker.isRealPhoto(file("Dosa", mime = "image/png")))
        listOf("AI-generated images", "Made with Midjourney", "Created by AI", "Google Gemini", "DALL-E 3").forEach {
            assertFalse(it, PhotoPicker.isRealPhoto(file("Dosa", camera = true, notes = it)))
        }
        assertTrue("Names that only look like AI", PhotoPicker.isRealPhoto(file("Dosa", notes = "Taken in Chennai by Aishwarya")))
    }

    @Test
    fun `the name must match, and the closest wins`() {
        assertEquals("Tomato pappu", picked("Tomato Pappu", file("Tomato pappu and rice meal", 1), file("Tomato pappu", 9)))
        assertNull(picked("Tomato Pappu", file("Mango pappu"), file("Tomatoes")))
        assertNull(picked("Rava Dosa", file("Rava dosa mix packet")))
        assertEquals("Masala dosas 01", picked("Masala Dosa", file("Masala dosas 01")))
    }

    @Test
    fun `a veg dish never gets a meat photo`() {
        assertNull(picked("Biryani", file("Chicken Biryani")))
        assertEquals("Chicken Biryani", picked("Biryani", file("Chicken Biryani"), veg = false))
    }

    private val pappuJson
        get() = """{"query":{"pages":[{"title":"File:Tomato pappu.jpg","index":1,"imageinfo":[{"mime":"image/jpeg","timestamp":"2016-01-01T00:00:00Z",
            "thumburl":"${server.url("/p.jpg")}","url":"x","descriptionurl":"https://commons.wikimedia.org/wiki/File:Tomato_pappu.jpg","commonmetadata":[],
            "extmetadata":{"Artist":{"value":"<a href='x'>Asha &amp; co</a>"},"LicenseShortName":{"value":"CC BY-SA 4.0"}}}]},{"title":"File:Odd"},7]}}"""

    private fun jpeg() = Buffer().write(
        ByteArrayOutputStream().also { Bitmap.createBitmap(960, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray(),
    )

    private fun repository() = PhotoRepository(
        CommonsClient(api = server.url("/api").toString()), folder.root.resolve("kept"), folder.root.resolve("cache"),
    )

    @Test
    fun `finds, credits and keeps a favourite's photo for offline use`() = runBlocking {
        server.enqueue(MockResponse(body = pappuJson))
        server.enqueue(MockResponse.Builder().body(jpeg()).build())
        val found = repository().find(tomatoPappu, keep = false) as PhotoResult.Found
        assertEquals("Asha & co", found.photo.author)
        assertEquals("CC BY-SA 4.0", found.photo.licence)
        assertEquals("Tomato Pappu filetype:bitmap", server.takeRequest().url.queryParameter("gsrsearch"))

        // Saving it, then a cleared cache and no connection
        repository().find(tomatoPappu, keep = true)
        folder.root.resolve("cache").deleteRecursively()
        server.close()
        assertTrue(repository().find(tomatoPappu, keep = true) is PhotoResult.Found)

        repository().forget(tomatoPappu)
        assertEquals(PhotoResult.Failed, repository().find(tomatoPappu, keep = false))
    }

    @Test
    fun `tries the better-known name, then says there is none`() = runBlocking {
        repeat(2) { server.enqueue(MockResponse(body = """{"batchcomplete":true}""")) }
        assertEquals(PhotoResult.NotFound, repository().find(tomatoPappu.copy(knownAs = "Tomato dal"), keep = false))
        assertEquals(listOf("Tomato Pappu filetype:bitmap", "Tomato dal filetype:bitmap"), List(2) { server.takeRequest().url.queryParameter("gsrsearch") })
    }

    @Test
    fun `waits when asked to, but not for long`() = runBlocking {
        server.enqueue(MockResponse.Builder().code(429).addHeader("Retry-After", "1").build())
        server.enqueue(MockResponse(body = """{"batchcomplete":true}"""))
        assertEquals(PhotoResult.NotFound, repository().find(tomatoPappu, keep = false))
        server.enqueue(MockResponse.Builder().code(429).addHeader("Retry-After", "600").build())
        assertEquals(PhotoResult.Failed, repository().find(tomatoPappu, keep = false))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `server trouble is not the same as no photo`() = runBlocking {
        server.enqueue(MockResponse(code = 503))
        assertEquals(PhotoResult.Failed, repository().find(tomatoPappu, keep = false))
        server.enqueue(MockResponse(body = "<html>"))
        assertEquals(PhotoResult.Failed, repository().find(tomatoPappu, keep = false))
    }
}
