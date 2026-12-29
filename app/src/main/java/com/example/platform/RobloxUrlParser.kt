package com.example.platform

import android.net.Uri

data class ParsedRobloxTarget(
    val placeId: String = "",
    val jobId: String = "",
    val safeUrl: String = "",
    val isValid: Boolean = true,
    val errorMessage: String? = null,
)

object RobloxUrlParser {
    private val ALLOWED_HOSTS = setOf(
        "www.roblox.com",
        "roblox.com",
        "web.roblox.com",
        "ro.blox.com",
    )

    private val GAMES_PATH_REGEX = Regex("""/games/(\d+)""")
    private val DIGITS_ONLY_REGEX = Regex("""^\d{3,15}$""")

    fun parseInput(rawInput: String): ParsedRobloxTarget {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ParsedRobloxTarget()

        // Pure numeric Place ID
        if (DIGITS_ONLY_REGEX.matches(trimmed)) {
            return ParsedRobloxTarget(
                placeId = trimmed,
                safeUrl = buildExperienceUri(trimmed, "").toString(),
            )
        }

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            ?: return ParsedRobloxTarget(isValid = false, errorMessage = "Invalid URL format")

        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        return when (scheme) {
            "roblox" -> {
                val placeId = uri.getQueryParameter("placeId")?.filter { it.isDigit() }.orEmpty()
                val jobId = uri.getQueryParameter("gameInstanceId").orEmpty()
                ParsedRobloxTarget(
                    placeId = placeId,
                    jobId = jobId,
                    safeUrl = trimmed,
                )
            }

            "https" -> {
                if (host !in ALLOWED_HOSTS) {
                    ParsedRobloxTarget(
                        isValid = false,
                        errorMessage = "Only official roblox.com or roblox:// links are allowed",
                    )
                } else {
                    val pathMatch = GAMES_PATH_REGEX.find(uri.path.orEmpty())
                    val extractedPlaceId = pathMatch?.groupValues?.getOrNull(1)
                        ?: uri.getQueryParameter("placeId")?.filter { it.isDigit() }.orEmpty()
                    val jobId = uri.getQueryParameter("gameInstanceId").orEmpty()
                    ParsedRobloxTarget(
                        placeId = extractedPlaceId,
                        jobId = jobId,
                        safeUrl = trimmed,
                    )
                }
            }

            else -> ParsedRobloxTarget(
                isValid = false,
                errorMessage = "Enter a numeric Place ID, roblox:// deep link, or https://www.roblox.com link",
            )
        }
    }

    fun buildExperienceUri(placeId: String, jobId: String): Uri {
        val cleanPlace = placeId.trim().filter { it.isDigit() }
        val builder = Uri.Builder()
            .scheme("roblox")
            .authority("experiences")
            .appendPath("start")
            .appendQueryParameter("placeId", cleanPlace)
        val cleanJob = jobId.trim()
        if (cleanJob.isNotEmpty()) {
            builder.appendQueryParameter("gameInstanceId", cleanJob)
        }
        return builder.build()
    }

    fun buildCompanionWebUri(placeId: String, serverUrl: String): Uri {
        val parsed = if (serverUrl.isNotBlank()) parseInput(serverUrl) else null
        if (parsed != null && parsed.isValid && parsed.safeUrl.startsWith("https://")) {
            return Uri.parse(parsed.safeUrl)
        }
        val cleanPlace = placeId.trim().filter { it.isDigit() }
        return if (cleanPlace.isNotEmpty()) {
            Uri.parse("https://www.roblox.com/games/$cleanPlace")
        } else {
            Uri.parse("https://www.roblox.com/home")
        }
    }
}
