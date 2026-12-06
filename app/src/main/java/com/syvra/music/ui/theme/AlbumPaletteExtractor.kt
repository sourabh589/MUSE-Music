package com.syvra.music.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExtractedAlbumColors(
    val primary: Color?,
    val secondary: Color?
)

/**
 * Extracts subtle, refined colors from the current song's album art for the Liquid Glass backdrop.
 */
object AlbumPaletteExtractor {

    suspend fun extract(context: Context, albumArtUri: Uri?): ExtractedAlbumColors =
        withContext(Dispatchers.IO) {
            if (albumArtUri == null) return@withContext ExtractedAlbumColors(null, null)
            try {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bitmap = context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                } ?: return@withContext ExtractedAlbumColors(null, null)

                val palette = Palette.from(bitmap).generate()
                bitmap.recycle()

                val primaryInt = palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                val secondaryInt = palette.darkMutedSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb

                ExtractedAlbumColors(
                    primary = primaryInt?.let { Color(it) },
                    secondary = secondaryInt?.let { Color(it) }
                )
            } catch (_: Exception) {
                ExtractedAlbumColors(null, null)
            }
        }
}
