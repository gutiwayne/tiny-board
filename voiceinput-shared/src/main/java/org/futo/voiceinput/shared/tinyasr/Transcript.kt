package org.futo.voiceinput.shared.tinyasr

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Builds the text of a dictation from the JSON word lists that TinyASR returns. */
class Transcript {
    private val builder = StringBuilder()

    val text: String get() = builder.toString().trim()

    fun addWords(json: String) {
        for (element in Json.parseToJsonElement(json).jsonArray) {
            val word = element.jsonObject
            val text = word["text"]?.jsonPrimitive?.content ?: continue
            val join = word["join"]?.jsonPrimitive?.booleanOrNull == true
            if (builder.isNotEmpty() && !join) builder.append(' ')
            builder.append(text)
        }
    }
}
