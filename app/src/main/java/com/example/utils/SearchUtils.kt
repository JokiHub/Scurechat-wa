package com.example.utils

import com.example.data.ContactEntity

object SearchUtils {
    /**
     * Normalizes a phone number by keeping digits only and converting leading '0' to '62'
     * so Indonesian local format (0812...) matches international format (+62812... / 62812...).
     */
    fun normalizePhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            else -> digits
        }
    }

    /**
     * Derives the canonical lowercase username slug used across CuitCuit profiles.
     */
    fun toUsernameSlug(name: String): String {
        return name.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "pengguna" }
    }

    /**
     * Checks whether a phone string matches the given search query, supporting
     * raw substring, digit-only (ignoring spaces/dashes/plus), and 0 <-> 62 normalization.
     */
    fun matchesPhone(phone: String, query: String): Boolean {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) return true
        if (phone.contains(trimmedQuery, ignoreCase = true)) return true

        val queryDigits = trimmedQuery.filter { it.isDigit() }
        if (queryDigits.length < 3) return false

        val phoneDigits = phone.filter { it.isDigit() }
        if (phoneDigits.contains(queryDigits)) return true

        val normPhone = normalizePhoneDigits(phone)
        val normQuery = normalizePhoneDigits(trimmedQuery)
        return normPhone.contains(normQuery)
    }

    /**
     * Checks whether a username matches the given query, allowing optional leading '@'
     * and matching either hyphenated slug form or compact alphanumeric form.
     */
    fun matchesUsername(username: String, query: String): Boolean {
        val cleanQuery = query.trim().removePrefix("@").lowercase()
        if (cleanQuery.isEmpty()) return true

        val cleanUsername = username.trim().removePrefix("@").lowercase()
        if (cleanUsername.contains(cleanQuery)) return true

        val compactQuery = cleanQuery.replace(Regex("[^a-z0-9]"), "")
        val compactUsername = cleanUsername.replace(Regex("[^a-z0-9]"), "")
        return compactQuery.isNotEmpty() && compactUsername.contains(compactQuery)
    }

    /**
     * Matches a ContactEntity against a user search query by name, phone number,
     * username (with or without '@'), or about/bio text.
     */
    fun matchesContact(contact: ContactEntity, query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true

        val usernameSlug = toUsernameSlug(contact.name)
        val simpleSlug = contact.name.trim().lowercase().replace(" ", "-")

        return contact.name.contains(trimmed, ignoreCase = true) ||
            contact.about.contains(trimmed, ignoreCase = true) ||
            matchesPhone(contact.phone, trimmed) ||
            matchesUsername(usernameSlug, trimmed) ||
            matchesUsername(simpleSlug, trimmed)
    }
}
