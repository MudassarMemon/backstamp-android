package com.retroactive.timestamper.domain

object BatchTitleEdit {
    const val MAX_LENGTH = 48

    fun sanitize(raw: String): String = raw.take(MAX_LENGTH)

    fun save(draft: String): String = sanitize(draft).trim()

    fun clear(): String = ""
}
