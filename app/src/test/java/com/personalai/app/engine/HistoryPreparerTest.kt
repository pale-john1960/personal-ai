package com.personalai.app.engine

import com.personalai.app.domain.AiModel
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryPreparerTest {
    private fun request(
        history: List<Turn>,
        userText: String = "current question",
        contextSize: Int = 4096,
    ) = GenerateRequest(
        model = AiModel(name = "m", contextSize = contextSize),
        systemPrompt = "system",
        history = history,
        userText = userText,
        scenarioId = "general",
    )

    @Test
    fun `the current user turn is not repeated`() {
        val history = listOf(Turn(true, "hi"), Turn(false, "hello"), Turn(true, "current question"))
        val prepared = HistoryPreparer.prepare(request(history))
        assertEquals(listOf(Turn(true, "hi"), Turn(false, "hello")), prepared)
    }

    @Test
    fun `a trailing user turn that differs from the live message is kept`() {
        val history = listOf(Turn(false, "hello"), Turn(true, "something else"))
        assertEquals(history, HistoryPreparer.prepare(request(history)))
    }

    @Test
    fun `blank turns are dropped and same-role turns are merged`() {
        val history = listOf(
            Turn(false, "hello"),
            Turn(false, "are you there?"),
            Turn(true, ""),
            Turn(true, "yes"),
        )
        val prepared = HistoryPreparer.prepare(request(history))
        assertEquals(2, prepared.size)
        assertEquals("hello\n\nare you there?", prepared[0].text)
        assertEquals(Turn(true, "yes"), prepared[1])
    }

    @Test
    fun `history is trimmed to the context budget from the oldest turn`() {
        val big = "x".repeat(1000)
        val history = (1..40).flatMap { i ->
            listOf(Turn(true, "q$i $big"), Turn(false, "a$i $big"))
        }
        val prepared = HistoryPreparer.prepare(request(history, contextSize = 2048))
        // 2048 tokens * 3 chars * 3/4 = 4608 chars: the last few turns only.
        assert(prepared.sumOf { it.text.length } <= 4608) { "budget exceeded" }
        assert(prepared.isNotEmpty())
        assertEquals("q40 ${big}", prepared[prepared.size - 2].text)
        // Always ends on an assistant turn so the live user turn alternates.
        assertEquals(false, prepared.last().isUser)
    }

    @Test
    fun `reply reservation shrinks the budget`() {
        val turns = (1..30).map { Turn(if (it % 2 == 1) true else false, "t$it " + "y".repeat(900)) }
        val without = HistoryPreparer.prepare(request(turns, contextSize = 2048))
        val withReservation = HistoryPreparer.prepare(request(turns, contextSize = 2048), reservedForReplyTokens = 1024)
        assert(withReservation.size < without.size)
    }
}
