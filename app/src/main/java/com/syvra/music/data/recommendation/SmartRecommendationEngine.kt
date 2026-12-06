package com.syvra.music.data.recommendation

import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongPlayStatEntity

data class RecommendationSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val emptyHint: String
)

/**
 * Lightweight, 100% on-device recommendation engine.
 * Learns from play counts, recent listening history, favorites, top artists, and genres.
 */
object SmartRecommendationEngine {

    fun generate(
        songs: List<Song>,
        favoriteIds: Set<Long>,
        history: List<ListeningHistoryEntity>,
        stats: List<SongPlayStatEntity>
    ): List<RecommendationSection> {
        if (songs.isEmpty()) return emptyList()

        val songMap = songs.associateBy { it.id }
        val statMap = stats.associateBy { it.songId }

        val recentlyPlayed = history.mapNotNull { songMap[it.songId] }.distinctBy { it.id }.take(15)
        val frequentlyPlayed = songs
            .filter { (statMap[it.id]?.playCount ?: 0) >= 2 }
            .sortedByDescending { statMap[it.id]?.playCount ?: 0 }
            .take(15)

        // Top artists weighted by play counts + favorites
        val artistScores = mutableMapOf<String, Int>()
        songs.forEach { song ->
            val plays = statMap[song.id]?.playCount ?: 0
            val favBonus = if (song.id in favoriteIds) 3 else 0
            val score = plays * 2 + favBonus
            if (score > 0) {
                artistScores[song.artist] = (artistScores[song.artist] ?: 0) + score
            }
        }
        val topArtists = artistScores.entries.sortedByDescending { it.value }.take(4).map { it.key }.toSet()
        val favouriteArtistSongs = if (topArtists.isNotEmpty()) {
            songs.filter { it.artist in topArtists }.take(15)
        } else {
            emptyList()
        }

        // Preferred genres from played/favorite tracks
        val preferredGenres = songs
            .filter { it.id in favoriteIds || (statMap[it.id]?.playCount ?: 0) > 0 }
            .map { it.genre }
            .filter { it != "General" && it != "Unknown Genre" }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
            .toSet()

        val basedOnListening = songs.filter { song ->
            val plays = statMap[song.id]?.playCount ?: 0
            plays == 0 && (song.artist in topArtists || song.genre in preferredGenres)
        }.take(15)

        // Made for You: weighted blend of favorites, top-artist tracks, and high-play tracks
        val madeForYou = (songs.filter { it.id in favoriteIds } +
            frequentlyPlayed +
            favouriteArtistSongs +
            songs.sortedByDescending { it.dateAddedSec }.take(5))
            .distinctBy { it.id }
            .take(15)

        // Rediscover Your Music: tracks with 0 plays or not played recently
        val recentIds = recentlyPlayed.map { it.id }.toSet()
        val rediscover = songs
            .filter { it.id !in recentIds && (statMap[it.id]?.playCount ?: 0) == 0 }
            .sortedBy { it.dateAddedSec }
            .take(15)

        return listOf(
            RecommendationSection(
                id = "made_for_you",
                title = "Made for You",
                subtitle = "Personalized mix from your local library",
                songs = madeForYou,
                emptyHint = "Play or favorite a few songs to personalize this mix."
            ),
            RecommendationSection(
                id = "recently_played",
                title = "Recently Played",
                subtitle = "Jump back into your latest tracks",
                songs = recentlyPlayed,
                emptyHint = "Songs you play will appear here."
            ),
            RecommendationSection(
                id = "fav_artists",
                title = "Your Favourite Artists",
                subtitle = if (topArtists.isEmpty()) "Top artists based on your plays" else topArtists.joinToString(", "),
                songs = favouriteArtistSongs,
                emptyHint = "Listen to your favorite artists to build this collection."
            ),
            RecommendationSection(
                id = "based_on_listening",
                title = "Based on Your Listening",
                subtitle = "More from artists and genres you enjoy",
                songs = basedOnListening,
                emptyHint = "Play more tracks so SYVRA can suggest similar local songs."
            ),
            RecommendationSection(
                id = "rediscover",
                title = "Rediscover Your Music",
                subtitle = "Hidden gems waiting in your library",
                songs = rediscover,
                emptyHint = "You've explored your entire library!"
            ),
            RecommendationSection(
                id = "frequently_played",
                title = "Frequently Played",
                subtitle = "Your most replayed local tracks",
                songs = frequentlyPlayed,
                emptyHint = "Songs you replay multiple times show up here."
            )
        )
    }
}
