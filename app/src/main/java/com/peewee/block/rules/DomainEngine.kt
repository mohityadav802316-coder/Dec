package com.peewee.block.rules

import com.peewee.block.database.DomainEntity
import com.peewee.block.database.DomainListTypes

data class DomainCheckResult(
    val normalizedHost: String,
    val isBlocked: Boolean,
    val reason: String,
    val matchedRule: String? = null,
    val category: String? = null
)

object DomainEngine {
    private val adultTlds = listOf(".xxx", ".porn", ".adult", ".sex", ".sexy")
    private val domainRegex = Regex("^([a-z0-9-]+\\.)+[a-z]{2,}$")
    private val blockedKeywords = Regex(
        "(^|[^\\p{L}\\p{M}])(porn|porno|xxx|xnxx|xvideos|hentai|nsfw|sex ?video|blue ?film|nude ?video|पोर्न|सेक्स वीडियो|ब्लू फिल्म)($|[^\\p{L}\\p{M}])"
    )

    fun normalizeDomain(raw: String): String {
        val trimmed = raw.trim().lowercase()
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
        return withoutScheme.trimEnd('.').removePrefix("www.")
    }

    fun isValidDomain(raw: String): Boolean {
        val normalized = normalizeDomain(raw)
        return normalized.length in 3..253 && domainRegex.matches(normalized)
    }

    fun evaluate(rawInput: String, rules: List<DomainEntity>): DomainCheckResult {
        val normalizedText = rawInput.trim().lowercase().replace('+', ' ').replace("%20", " ")
        val host = normalizeDomain(normalizedText)
        val byDomain = rules.associateBy { it.domainName }

        // 1. Allowlist always wins for exact or parent domain match
        if (host.isNotEmpty()) {
            val allowMatch = findHierarchyMatch(host, byDomain) { it.listType == DomainListTypes.ALLOWLIST }
            if (allowMatch != null) {
                return DomainCheckResult(
                    normalizedHost = host,
                    isBlocked = false,
                    reason = "Allowlist में स्वीकृत",
                    matchedRule = allowMatch.domainName,
                    category = allowMatch.category
                )
            }
        }

        // 2. Exact & subdomain match against blocklist / custom entries
        if (host.isNotEmpty()) {
            val blockMatch = findHierarchyMatch(host, byDomain) {
                it.listType == DomainListTypes.BLOCKLIST || it.listType == DomainListTypes.CUSTOM
            }
            if (blockMatch != null) {
                return DomainCheckResult(
                    normalizedHost = host,
                    isBlocked = true,
                    reason = if (blockMatch.domainName == host) "Exact domain नियम से ब्लॉक" else "Subdomain नियम से ब्लॉक",
                    matchedRule = blockMatch.domainName,
                    category = blockMatch.category
                )
            }
        }

        // 3. Adult TLD rule
        if (adultTlds.any { host.endsWith(it) }) {
            return DomainCheckResult(
                normalizedHost = host,
                isBlocked = true,
                reason = "Adult TLD नियम से ब्लॉक",
                matchedRule = adultTlds.first { host.endsWith(it) },
                category = "ADULT_TLD"
            )
        }

        // 4. Keyword pattern match for in-app URL checks
        if (blockedKeywords.containsMatchIn(normalizedText)) {
            return DomainCheckResult(
                normalizedHost = host,
                isBlocked = true,
                reason = "Keyword सुरक्षा नियम से ब्लॉक",
                category = "KEYWORD_PATTERN"
            )
        }

        return DomainCheckResult(
            normalizedHost = host,
            isBlocked = false,
            reason = "कोई ब्लॉक नियम मैच नहीं हुआ"
        )
    }

    private fun findHierarchyMatch(
        host: String,
        lookup: Map<String, DomainEntity>,
        predicate: (DomainEntity) -> Boolean
    ): DomainEntity? {
        return generateSequence(host) { current ->
            if ('.' in current) current.substringAfter('.') else null
        }.mapNotNull { candidate ->
            lookup[candidate]?.takeIf(predicate)
        }.firstOrNull()
    }
}
