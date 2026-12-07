package es.alejandro.grandarbiter.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackTest {

    @Test fun body_leavesRoomToWrite_thenTheVersions() {
        val body = feedbackBody("1.10.1", 20, "16", 36, "vivo", "V2250")
        assertTrue(body.startsWith("\n\n\n--\n"))
        assertEquals("\n\n\n--\nApp: 1.10.1 (20)\nAndroid: 16 (API 36)\nDevice: vivo V2250\n", body)
    }

    @Test fun body_modelThatAlreadyNamesTheMaker_isNotRepeated() =
        assertTrue(feedbackBody("1.10.1", 20, "17", 37, "Google", "Google Pixel 9").contains("Device: Google Pixel 9\n"))
}
