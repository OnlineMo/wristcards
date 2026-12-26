package de.mcdax.wristcards

import org.junit.Assert.assertEquals
import org.junit.Test

class TextLogicTest {
    /** Applies [inlineBullets] like toAnnotated, only as plain text. */
    private fun bullets(raw: String): String {
        val marks = inlineBullets(raw)
        val out = StringBuilder()
        var skip = 0
        for (i in raw.indices) {
            if (skip > 0) { skip--; continue }
            when (marks[i]) {
                Bullet.SEPARATOR -> { out.append("\n• "); skip = 2; continue }
                Bullet.AFTER_COLON -> { out.append("\n• "); continue }
                Bullet.BEFORE -> out.append("• ")
                null -> Unit
            }
            out.append(raw[i])
        }
        return out.toString()
    }

    @Test fun `middle-dot list after colon`() {
        assertEquals("Nenne:\n• Rot\n• Grün\n• Blau", bullets("Nenne: Rot · Grün · Blau"))
    }

    @Test fun `middle-dot list without intro`() {
        assertEquals("• Rot\n• Blau", bullets("Rot · Blau"))
    }

    @Test fun `multiplication dot in a formula stays`() {
        assertEquals("F = m · a", bullets("F = m · a"))
        assertEquals("Fläche: a · b", bullets("Fläche: a · b"))
    }

    @Test fun `line that is already a list item is not split again`() {
        assertEquals("• F = m · a", bullets("• F = m · a"))
        assertEquals("• Rot · Blau", bullets("• Rot · Blau"))
    }

    @Test fun `text without middle dot stays`() {
        assertEquals("Hallo: Welt", bullets("Hallo: Welt"))
    }

    private fun answer(question: String, answer: String, questionAudio: List<String?> = emptyList(), audio: List<String?> = emptyList()) =
        answerPart(answer, audio, shownLines(question, questionAudio))

    @Test fun `answer side starts after hr id=answer if the part before it repeats the question`() {
        assertEquals("Antwort", answer("Frage", "Frage<hr id=answer>Antwort"))
        assertEquals("ohne", answer("Frage", "ohne"))
        assertEquals("Antwort", answer("Frage", "<hr id=answer>Antwort"))
        // Other tags, spaces and comments, or only a part of the question.
        assertEquals("b", answer("<div class=\"front\">\n  a&nbsp;<b>c</b>\n</div><div>Hint</div>", "<style>.x{}</style><!-- front --><p>a c</p>\n<hr id=\"answer\"/>b"))
        assertEquals("b", answer("a<img src=\"x.png\">", "a<br><img class=\"big\" src=\"x.png\"><hr id=answer>b"))
    }

    @Test fun `answer side keeps what is only there before hr id=answer`() {
        fun kept(question: String, page: String) = assertEquals(page, answer(question, page))
        kept("食べる", "食べる<div>たべる</div><hr id=\"answer\"/>to eat")
        kept("食べる", "食べる たべる<hr id=answer>to eat")
        kept("食べる", "<ruby>食<rt>た</rt></ruby>べる<hr id=answer>to eat")
        kept("The <span class=cloze>[...]</span> is", "The <span class=cloze>cell</span> is<hr id=answer>more")
        kept("a", "a<img src=\"x.png\"><hr id=answer>b")
        // A line of its own that is only a piece of a word of the question.
        kept("unhappy", "unhappy<br>happy<hr id=answer>b")
    }

    @Test fun `audio before hr id=answer is kept unless the question has it`() {
        val page = "a[anki:play:a:0]<hr id=answer>b"
        assertEquals(page, answer("a", page, audio = listOf("a.mp3")))
        assertEquals("b", answer("a[anki:play:q:0]", page, listOf("a.mp3"), listOf("a.mp3")))
        assertEquals(page, answer("a[anki:play:q:0]", page, listOf("a.mp3"), listOf("b.mp3")))
        // Text to speech has no file.
        assertEquals("b", answer("a", page, audio = listOf(null)))
    }
}
