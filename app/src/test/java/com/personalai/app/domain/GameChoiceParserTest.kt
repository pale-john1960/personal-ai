package com.personalai.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameChoiceParserTest {
    @Test
    fun `numbered list at the end becomes choices`() {
        val reply = "The lamp blinks twice.\n\n1. Steer toward the lighthouse\n2) Search the cabin\n3 - Ring the bell"
        val parsed = GameChoiceParser.parse(reply)
        assertEquals("The lamp blinks twice.", parsed.text)
        assertEquals(listOf("Steer toward the lighthouse", "Search the cabin", "Ring the bell"), parsed.choices)
    }

    @Test
    fun `bold choices and a closing question are handled`() {
        val reply = "Scene text.\n\n**1.** **Hide**\n**2.** Run\n\nWhat do you do?"
        val parsed = GameChoiceParser.parse(reply)
        assertEquals(listOf("Hide", "Run"), parsed.choices)
        assertTrue(parsed.text.startsWith("Scene text."))
        assertTrue(parsed.text.endsWith("What do you do?"))
    }

    @Test
    fun `plain prose is never eaten`() {
        val reply = "You walk for an hour. The road bends left, then right, and the sun sets behind the hills."
        assertEquals(GameChoiceParser.Result(reply, emptyList()), GameChoiceParser.parse(reply))
    }

    @Test
    fun `a reply that is only a list stays untouched`() {
        val reply = "1. One\n2. Two\n3. Three"
        assertEquals(GameChoiceParser.Result(reply, emptyList()), GameChoiceParser.parse(reply))
    }
}
