package org.futo.voiceinput.shared.tinyasr

import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptTest {
    @Test
    fun `no speech gives empty text`() {
        assertEquals("", Transcript().text)
        assertEquals("", Transcript().apply { addWords("[]") }.text)
    }

    @Test
    fun `words from several lists are separated by spaces`() {
        val transcript = Transcript()
        transcript.addWords("""[{"text":"Mañana","start":0.5,"end":0.9},{"text":"tengo","start":1.0,"end":1.2}]""")
        transcript.addWords("""[{"text":"un","start":1.2,"end":1.3},{"text":"meeting.","start":1.3,"end":1.8}]""")
        assertEquals("Mañana tengo un meeting.", transcript.text)
    }

    @Test
    fun `joined words have no space before them`() {
        val transcript = Transcript()
        transcript.addWords("""[{"text":"15","start":0,"end":1},{"text":"%","start":1,"end":2,"join":true}]""")
        assertEquals("15%", transcript.text)
    }
}
