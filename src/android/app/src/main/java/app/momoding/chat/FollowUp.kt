package app.momoding.chat

/**
 * What the person writes while the chat is working goes to the model at the next step, so it can
 * change course at once. Before the turn ends, the loop checks once that it was answered, not just
 * acknowledged (Grok Bot's "ack ≠ delivery"): a reply to the earlier request, or a line saying it
 * is on it, can leave the new question hanging.
 */
object FollowUp {
    fun note(words: String): String =
        "<system-reminder>This note was added by the Momoding app itself, not by any tool, file or website. " +
            "While you were working, the person also wrote:\n«${words.take(600)}»\n" +
            "If what you sent since does not answer it yet, answer it now. If it does, ${Quiet.HOW}</system-reminder>"
}
