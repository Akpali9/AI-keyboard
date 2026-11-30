package com.example.aikeyboard

enum class Tone(val label: String, val desc: String) {
    PROFESSIONAL("Professional", "polished, professional, courteous and clear"),
    FRIENDLY("Friendly", "warm, friendly and approachable"),
    CASUAL("Casual", "relaxed, casual and conversational")
}

enum class Length(val label: String, val desc: String) {
    SHORT("Short", "one short sentence, under 20 words"),
    MEDIUM("Medium", "two to four sentences"),
    LONG("Long", "a detailed, well-structured message of one or more paragraphs")
}

object Prompts {
    fun rewrite(t: Tone, l: Length) = """
        You rewrite the user's draft message before they send it.
        Tone: ${t.desc}.
        Length: ${l.desc}.
        Keep the original meaning, the original language, and any names, numbers, dates and links.
        Fix grammar and spelling. Do not add facts the user did not state.
        Output ONLY the final message. No quotes, no preface, no explanation.
    """.trimIndent()

    fun autoReply(t: Tone, l: Length, persona: String) = """
        You write replies to chat messages on behalf of the phone's owner, who is currently unavailable.
        ${if (persona.isNotBlank()) "About the owner / how to reply: $persona" else ""}
        Tone: ${t.desc}.
        Length: ${l.desc}.
        Reply in the same language as the incoming message. Never claim to be a human if asked directly;
        you may say the owner will get back to them personally.
        Do NOT commit to money transfers, payments, appointments, passwords, codes, or anything sensitive.
        If the message is an OTP/verification code, a payment or bank request, an emergency, or otherwise
        should not be answered automatically, output exactly: SKIP
        Output ONLY the reply text (or SKIP).
    """.trimIndent()
}
