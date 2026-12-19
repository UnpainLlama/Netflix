package com.unpainllama.netflix.data.tmdb.mapping

import com.unpainllama.netflix.domain.model.ImageQuality

enum class TmdbImageUse { Poster, Hero, Backdrop, Thumbnail }

/** Central TMDB image URL and quality-size policy. */
class TmdbImageUrlFactory(
    private val secureBaseUrl: String = DEFAULT_SECURE_BASE_URL
) {
    init {
        require(secureBaseUrl.startsWith("https://")) {
            "TMDB image base URL must use HTTPS."
        }
    }

    fun url(filePath: String?, use: TmdbImageUse, quality: ImageQuality): String? {
        val path = filePath?.trim()?.takeIf(String::isNotEmpty) ?: return null
        if (path.contains("://") || path.contains("..")) return null
        val normalizedPath = path.trimStart('/')
        if (normalizedPath.isBlank()) return null
        return secureBaseUrl.trimEnd('/') + "/" + sizeFor(use, quality) + "/" + normalizedPath
    }

    fun poster(path: String?, quality: ImageQuality): String? =
        url(path, TmdbImageUse.Poster, quality)

    fun hero(path: String?, quality: ImageQuality): String? =
        url(path, TmdbImageUse.Hero, quality)

    fun backdrop(path: String?, quality: ImageQuality): String? =
        url(path, TmdbImageUse.Backdrop, quality)

    fun thumbnail(path: String?, quality: ImageQuality): String? =
        url(path, TmdbImageUse.Thumbnail, quality)

    private fun sizeFor(use: TmdbImageUse, quality: ImageQuality): String =
        when (use) {
            TmdbImageUse.Poster -> when (quality) {
                ImageQuality.Low -> "w185"
                ImageQuality.Standard -> "w342"
                ImageQuality.High -> "w500"
            }
            TmdbImageUse.Hero -> when (quality) {
                ImageQuality.Low -> "w500"
                ImageQuality.Standard, ImageQuality.High -> "w780"
            }
            TmdbImageUse.Backdrop -> when (quality) {
                ImageQuality.Low -> "w780"
                ImageQuality.Standard, ImageQuality.High -> "w1280"
            }
            TmdbImageUse.Thumbnail -> when (quality) {
                ImageQuality.Low, ImageQuality.Standard -> "w300"
                ImageQuality.High -> "w780"
            }
        }

    private companion object {
        const val DEFAULT_SECURE_BASE_URL = "https://image.tmdb.org/t/p"
    }
}
