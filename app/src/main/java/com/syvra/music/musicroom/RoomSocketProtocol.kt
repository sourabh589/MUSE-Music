package com.syvra.music.musicroom

import org.json.JSONArray
import org.json.JSONObject

/**
 * Newline-delimited JSON control protocol for SYVRA Wi-Fi Music Room.
 * Uses Android's built-in org.json to avoid external serialization overhead.
 */
sealed class RoomMessage {
    data class JoinRequest(
        val guestId: String,
        val guestName: String,
        val roomCode: String
    ) : RoomMessage()

    data class JoinResponse(
        val accepted: Boolean,
        val reason: String = "",
        val roomName: String = "",
        val httpPort: Int = RoomConstants.DEFAULT_HTTP_PORT,
        val clockUdpPort: Int = RoomConstants.DEFAULT_CLOCK_UDP_PORT
    ) : RoomMessage()

    data class ParticipantsUpdate(
        val participants: List<RoomParticipant>
    ) : RoomMessage()

    data class TrackLoad(
        val streamUrl: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val positionMs: Long,
        val isPlaying: Boolean,
        val speed: Float,
        val playAtHostTimeMs: Long
    ) : RoomMessage()

    data class PlaybackSync(
        val isPlaying: Boolean,
        val positionMs: Long,
        val speed: Float,
        val hostTimestampMs: Long,
        val forceSeek: Boolean
    ) : RoomMessage()

    data object RoomClosed : RoomMessage()
}

object RoomProtocolCodec {

    fun encode(message: RoomMessage): String {
        val json = JSONObject()
        when (message) {
            is RoomMessage.JoinRequest -> {
                json.put("type", "JOIN_REQ")
                json.put("guestId", message.guestId)
                json.put("guestName", message.guestName)
                json.put("roomCode", message.roomCode)
            }
            is RoomMessage.JoinResponse -> {
                json.put("type", "JOIN_RES")
                json.put("accepted", message.accepted)
                json.put("reason", message.reason)
                json.put("roomName", message.roomName)
                json.put("httpPort", message.httpPort)
                json.put("clockUdpPort", message.clockUdpPort)
            }
            is RoomMessage.ParticipantsUpdate -> {
                json.put("type", "PARTICIPANTS")
                val arr = JSONArray()
                message.participants.forEach { p ->
                    arr.put(
                        JSONObject()
                            .put("id", p.id)
                            .put("name", p.name)
                            .put("isHost", p.isHost)
                            .put("rttMs", p.rttMs)
                    )
                }
                json.put("list", arr)
            }
            is RoomMessage.TrackLoad -> {
                json.put("type", "TRACK_LOAD")
                json.put("streamUrl", message.streamUrl)
                json.put("title", message.title)
                json.put("artist", message.artist)
                json.put("album", message.album)
                json.put("durationMs", message.durationMs)
                json.put("positionMs", message.positionMs)
                json.put("isPlaying", message.isPlaying)
                json.put("speed", message.speed.toDouble())
                json.put("playAtHostTimeMs", message.playAtHostTimeMs)
            }
            is RoomMessage.PlaybackSync -> {
                json.put("type", "SYNC")
                json.put("isPlaying", message.isPlaying)
                json.put("positionMs", message.positionMs)
                json.put("speed", message.speed.toDouble())
                json.put("hostTimestampMs", message.hostTimestampMs)
                json.put("forceSeek", message.forceSeek)
            }
            RoomMessage.RoomClosed -> {
                json.put("type", "ROOM_CLOSED")
            }
        }
        return json.toString()
    }

    fun decode(rawLine: String): RoomMessage? {
        return try {
            val json = JSONObject(rawLine)
            when (json.optString("type")) {
                "JOIN_REQ" -> RoomMessage.JoinRequest(
                    guestId = json.getString("guestId"),
                    guestName = json.getString("guestName"),
                    roomCode = json.getString("roomCode")
                )
                "JOIN_RES" -> RoomMessage.JoinResponse(
                    accepted = json.getBoolean("accepted"),
                    reason = json.optString("reason", ""),
                    roomName = json.optString("roomName", ""),
                    httpPort = json.optInt("httpPort", RoomConstants.DEFAULT_HTTP_PORT),
                    clockUdpPort = json.optInt("clockUdpPort", RoomConstants.DEFAULT_CLOCK_UDP_PORT)
                )
                "PARTICIPANTS" -> {
                    val arr = json.optJSONArray("list") ?: JSONArray()
                    val list = mutableListOf<RoomParticipant>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list += RoomParticipant(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            isHost = obj.optBoolean("isHost", false),
                            rttMs = obj.optLong("rttMs", 0L)
                        )
                    }
                    RoomMessage.ParticipantsUpdate(list)
                }
                "TRACK_LOAD" -> RoomMessage.TrackLoad(
                    streamUrl = json.getString("streamUrl"),
                    title = json.optString("title", "Shared Track"),
                    artist = json.optString("artist", "Unknown Artist"),
                    album = json.optString("album", "Music Room"),
                    durationMs = json.optLong("durationMs", 0L),
                    positionMs = json.optLong("positionMs", 0L),
                    isPlaying = json.optBoolean("isPlaying", true),
                    speed = json.optDouble("speed", 1.0).toFloat(),
                    playAtHostTimeMs = json.optLong("playAtHostTimeMs", 0L)
                )
                "SYNC" -> RoomMessage.PlaybackSync(
                    isPlaying = json.optBoolean("isPlaying", false),
                    positionMs = json.optLong("positionMs", 0L),
                    speed = json.optDouble("speed", 1.0).toFloat(),
                    hostTimestampMs = json.optLong("hostTimestampMs", 0L),
                    forceSeek = json.optBoolean("forceSeek", false)
                )
                "ROOM_CLOSED" -> RoomMessage.RoomClosed
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
