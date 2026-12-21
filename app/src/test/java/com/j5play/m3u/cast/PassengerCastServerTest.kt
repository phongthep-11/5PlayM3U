package com.j5play.m3u.cast

import com.j5play.m3u.data.ContinueWatchingItem
import com.j5play.m3u.data.M3uChannel
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassengerCastServerTest {

    @Test
    fun generatesValidQrMatrixForPassengerCastUrl() {
        val matrix = QrCodeRenderer.generateMatrix("http://192.168.43.1:8755/?pin=4829")
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 25)
        // Must contain both dark and light modules
        assertTrue(matrix.modules.any { it })
        assertTrue(matrix.modules.any { !it })
        assertNull(QrCodeRenderer.generateMatrix("   "))
    }

    @Test
    fun validatesPinsAndPrivateLanIpv4Addresses() {
        val pin = PassengerCastServer.generatePin()
        assertEquals(4, pin.length)
        assertTrue(pin.all { it.isDigit() })

        assertTrue(PassengerCastServer.isPinAuthorized("4829", "4829"))
        assertTrue(PassengerCastServer.isPinAuthorized(" 4829 ", "4829"))
        assertFalse(PassengerCastServer.isPinAuthorized("4820", "4829"))
        assertFalse(PassengerCastServer.isPinAuthorized("", "4829"))
        assertFalse(PassengerCastServer.isPinAuthorized(null, "4829"))

        assertTrue(PassengerCastServer.isPrivateLanIpv4("192.168.1.50"))
        assertTrue(PassengerCastServer.isPrivateLanIpv4("10.0.0.5"))
        assertTrue(PassengerCastServer.isPrivateLanIpv4("172.16.10.2"))
        assertFalse(PassengerCastServer.isPrivateLanIpv4("127.0.0.1"))
        assertFalse(PassengerCastServer.isPrivateLanIpv4("8.8.8.8"))
        assertFalse(PassengerCastServer.isPrivateLanIpv4("172.32.0.1"))
    }

    @Test
    fun parsesPassengerActionPayloadsCleanly() {
        val openPrimary = PassengerCastServer.parseActionJson(
            """{"action":"open_url","url":"https://www.viu.com","title":"Viu","desktopMode":false,"targetPane":"primary"}"""
        )
        assertEquals(PassengerCastAction.OpenUrl("https://www.viu.com", "Viu", false, false), openPrimary)

        val openSplit = PassengerCastServer.parseActionJson(
            """{"action":"open_url","url":"รีวิว JAECOO 5","targetPane":"secondary"}"""
        )
        assertEquals(PassengerCastAction.OpenUrl("รีวิว JAECOO 5", null, false, true), openSplit)

        val karaoke = PassengerCastServer.parseActionJson("""{"action":"karaoke","query":"ทรงอย่างแบด"}""")
        assertEquals(PassengerCastAction.SearchKaraoke("ทรงอย่างแบด"), karaoke)

        val playCh = PassengerCastServer.parseActionJson("""{"action":"play_channel","channelId":"ch-33"}""")
        assertEquals(PassengerCastAction.PlayChannel("ch-33"), playCh)

        val ctrl = PassengerCastServer.parseActionJson("""{"action":"control","command":"seek_fwd"}""")
        assertEquals(PassengerCastAction.Control("seek_fwd", 0), ctrl)

        assertNull(PassengerCastServer.parseActionJson("""{"action":"unknown"}"""))
        assertNull(PassengerCastServer.parseActionJson("not-json"))
    }

    @Test
    fun servesHtmlRejectsMissingPinAndExecutesAuthorizedActionsOverHttp() {
        val received = CopyOnWriteArrayList<PassengerCastAction>()
        val snapshot = PassengerCastStatusSnapshot(
            mode = "WEB",
            title = "YouTube",
            url = "https://m.youtube.com",
            isPlaying = true,
            splitScreenEnabled = false,
            nightDimmer = "OFF",
            sleepTimerRemainingSec = 0L,
            channels = listOf(M3uChannel(id = "c1", playlistId = "p1", name = "Thai PBS", url = "https://example.com/1.m3u8")),
            favoriteChannelIds = setOf("c1"),
            continueWatching = listOf(ContinueWatchingItem(id = "cw1", title = "Movie Ep 1", url = "https://viu.com/1", positionSeconds = 120L))
        )

        val server = PassengerCastServer(
            statusProvider = { snapshot },
            onAction = { action ->
                received.add(action)
                "ok-handled"
            }
        )

        val port = server.start(preferredPort = 0).getOrThrow()
        try {
            // 1. GET / serves self-contained Thai HTML page
            val htmlConn = (URL("http://127.0.0.1:$port/").openConnection() as HttpURLConnection)
            assertEquals(200, htmlConn.responseCode)
            val html = htmlConn.inputStream.bufferedReader().use { it.readText() }
            assertTrue(html.contains("J5PlayM3U รีโมทผู้โดยสาร"))
            htmlConn.disconnect()

            // 2. GET /api/status without PIN returns 401
            val unauthConn = (URL("http://127.0.0.1:$port/api/status").openConnection() as HttpURLConnection)
            assertEquals(401, unauthConn.responseCode)
            unauthConn.disconnect()

            // 3. GET /api/status with valid X-J5-Pin returns 200 JSON with channels & continueWatching
            val statusConn = (URL("http://127.0.0.1:$port/api/status").openConnection() as HttpURLConnection).apply {
                setRequestProperty("X-J5-Pin", server.pin)
            }
            assertEquals(200, statusConn.responseCode)
            val statusJson = JSONObject(statusConn.inputStream.bufferedReader().use { it.readText() })
            assertEquals("YouTube", statusJson.getString("title"))
            assertEquals(1, statusJson.getJSONArray("channels").length())
            assertEquals(1, statusJson.getJSONArray("continueWatching").length())
            statusConn.disconnect()

            // 4. POST /api/action with valid PIN executes action
            val postConn = (URL("http://127.0.0.1:$port/api/action").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("X-J5-Pin", server.pin)
                setRequestProperty("Content-Type", "application/json")
            }
            val payload = """{"action":"open_url","url":"https://m.youtube.com","title":"YouTube","targetPane":"primary"}"""
            postConn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            assertEquals(200, postConn.responseCode)
            val respJson = JSONObject(postConn.inputStream.bufferedReader().use { it.readText() })
            assertTrue(respJson.getBoolean("ok"))
            assertEquals("ok-handled", respJson.getString("message"))
            postConn.disconnect()

            assertEquals(1, received.size)
            assertEquals(
                PassengerCastAction.OpenUrl("https://m.youtube.com", "YouTube", false, false),
                received.first()
            )
        } finally {
            server.stop()
        }
    }
}
