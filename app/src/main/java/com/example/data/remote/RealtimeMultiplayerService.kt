package com.example.data.remote

import android.util.Log
import com.example.data.model.OnlineOpponent
import com.example.data.model.Question
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed class DuelNetworkEvent {
    data class PlayerJoined(val opponent: OnlineOpponent, val roomCode: String) : DuelNetworkEvent()
    data class MatchStarted(
        val host: OnlineOpponent,
        val roomCode: String,
        val questions: List<Question>
    ) : DuelNetworkEvent()
    data class OpponentAnswered(
        val questionIndex: Int,
        val isCorrect: Boolean,
        val selectedOption: String,
        val timeTakenSec: Float,
        val pointsEarned: Int,
        val newTotalScore: Int
    ) : DuelNetworkEvent()
    data class LiveReactionReceived(val emoji: String, val senderId: String) : DuelNetworkEvent()
    data class NextQuestionSync(val questionIndex: Int) : DuelNetworkEvent()
    data class MatchLeave(val senderId: String) : DuelNetworkEvent()
    data class QuickMatchOffer(val senderId: String, val roomCode: String, val opponent: OnlineOpponent) : DuelNetworkEvent()
    data class QuickMatchAccepted(val roomCode: String, val opponent: OnlineOpponent) : DuelNetworkEvent()
}

class RealtimeMultiplayerService(
    private val networkMonitor: NetworkMonitor
) {
    private val TAG = "RealtimeMultiplayer"
    private val BASE_NTFY_URL = "https://ntfy.sh"
    private val MATCHMAKING_TOPIC = "man_ana_matchmaking_hub_v1"

    val localPlayerId: String = UUID.randomUUID().toString().take(8)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // Infinite read timeout for SSE stream
        .build()

    private val _incomingEvents = MutableSharedFlow<DuelNetworkEvent>(extraBufferCapacity = 64)
    val incomingEvents: SharedFlow<DuelNetworkEvent> = _incomingEvents.asSharedFlow()

    private var activeStreamJob: Job? = null
    private var matchmakingJob: Job? = null
    private var currentSubscribedTopic: String? = null

    /**
     * Subscribe to a specific room's real-time event stream.
     */
    fun subscribeToRoom(roomCode: String, scope: CoroutineScope) {
        val topic = "man_ana_duel_$roomCode"
        if (currentSubscribedTopic == topic && activeStreamJob?.isActive == true) return

        unsubscribe()
        currentSubscribedTopic = topic

        activeStreamJob = scope.launch(Dispatchers.IO) {
            connectEventStream(topic)
        }
    }

    /**
     * Connects to ntfy SSE/JSON stream.
     */
    private suspend fun connectEventStream(topic: String) {
        val streamUrl = "$BASE_NTFY_URL/$topic/json"
        Log.d(TAG, "Connecting to realtime stream: $streamUrl")

        while (kotlin.coroutines.coroutineContext.isActive) {
            try {
                val request = Request.Builder()
                    .url(streamUrl)
                    .header("Accept", "text/event-stream")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Stream response unsuccessful: ${response.code}")
                        kotlinx.coroutines.delay(2000)
                        return@use
                    }

                    val inputStream = response.body?.byteStream() ?: return@use
                    val reader = BufferedReader(InputStreamReader(inputStream))

                    var line: String?
                    while (kotlin.coroutines.coroutineContext.isActive) {
                        line = reader.readLine() ?: break
                        if (line.isNotBlank()) {
                            parseAndDispatchJsonLine(line)
                        }
                    }
                }
            } catch (e: CancellationException) {
                Log.d(TAG, "Stream subscription cancelled for topic $topic")
                break
            } catch (e: Exception) {
                Log.e(TAG, "Error in realtime stream on topic $topic: ${e.message}")
                kotlinx.coroutines.delay(2000)
            }
        }
    }

    private suspend fun parseAndDispatchJsonLine(rawLine: String) {
        try {
            val root = JSONObject(rawLine)
            val eventType = root.optString("event")
            if (eventType == "message") {
                val messageText = root.optString("message")
                if (messageText.isNotBlank()) {
                    parseGamePacket(messageText)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing stream line: ${e.message}")
        }
    }

    private suspend fun parseGamePacket(packetJson: String) {
        try {
            val json = JSONObject(packetJson)
            val senderId = json.optString("senderId")
            // Ignore messages sent by ourselves
            if (senderId == localPlayerId) return

            val type = json.optString("type")
            when (type) {
                "PLAYER_JOINED" -> {
                    val roomCode = json.optString("roomCode")
                    val oppObj = json.getJSONObject("opponent")
                    val opponent = parseOpponent(oppObj)
                    _incomingEvents.emit(DuelNetworkEvent.PlayerJoined(opponent, roomCode))
                }
                "START_MATCH" -> {
                    val roomCode = json.optString("roomCode")
                    val hostObj = json.getJSONObject("host")
                    val host = parseOpponent(hostObj)
                    val questionsJson = json.getJSONArray("questions")
                    val questions = parseQuestions(questionsJson)
                    _incomingEvents.emit(DuelNetworkEvent.MatchStarted(host, roomCode, questions))
                }
                "PLAYER_ANSWER" -> {
                    val questionIndex = json.optInt("questionIndex")
                    val isCorrect = json.optBoolean("isCorrect")
                    val selectedOption = json.optString("selectedOption")
                    val timeTakenSec = json.optDouble("timeTakenSec", 0.0).toFloat()
                    val pointsEarned = json.optInt("pointsEarned")
                    val newTotalScore = json.optInt("newTotalScore")
                    _incomingEvents.emit(
                        DuelNetworkEvent.OpponentAnswered(
                            questionIndex = questionIndex,
                            isCorrect = isCorrect,
                            selectedOption = selectedOption,
                            timeTakenSec = timeTakenSec,
                            pointsEarned = pointsEarned,
                            newTotalScore = newTotalScore
                        )
                    )
                }
                "LIVE_REACTION" -> {
                    val emoji = json.optString("emoji")
                    _incomingEvents.emit(DuelNetworkEvent.LiveReactionReceived(emoji, senderId))
                }
                "NEXT_ROUND_SYNC" -> {
                    val nextIndex = json.optInt("nextQuestionIndex")
                    _incomingEvents.emit(DuelNetworkEvent.NextQuestionSync(nextIndex))
                }
                "MATCH_LEAVE" -> {
                    _incomingEvents.emit(DuelNetworkEvent.MatchLeave(senderId))
                }
                "QUICK_MATCH_SEEK" -> {
                    val roomCode = json.optString("roomCode")
                    val oppObj = json.getJSONObject("opponent")
                    val opponent = parseOpponent(oppObj)
                    _incomingEvents.emit(DuelNetworkEvent.QuickMatchOffer(senderId, roomCode, opponent))
                }
                "QUICK_MATCH_ACCEPT" -> {
                    val roomCode = json.optString("roomCode")
                    val oppObj = json.getJSONObject("opponent")
                    val opponent = parseOpponent(oppObj)
                    _incomingEvents.emit(DuelNetworkEvent.QuickMatchAccepted(roomCode, opponent))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing packet: ${e.message}")
        }
    }

    private fun parseOpponent(obj: JSONObject): OnlineOpponent {
        return OnlineOpponent(
            id = obj.optString("id", UUID.randomUUID().toString()),
            name = obj.optString("name", "منافس أونلاين"),
            avatar = obj.optString("avatar", "🎮"),
            countryFlag = obj.optString("countryFlag", "🌍"),
            countryName = obj.optString("countryName", "عربي"),
            trophies = obj.optInt("trophies", 100),
            rankTitle = obj.optString("rankTitle", "لاعب متميز"),
            pingMs = obj.optInt("pingMs", 35)
        )
    }

    private fun parseQuestions(arr: JSONArray): List<Question> {
        val list = mutableListOf<Question>()
        for (i in 0 until arr.length()) {
            val qObj = arr.getJSONObject(i)
            val cluesArr = qObj.getJSONArray("clues")
            val clues = mutableListOf<String>()
            for (c in 0 until cluesArr.length()) {
                clues.add(cluesArr.getString(c))
            }
            val optsArr = qObj.getJSONArray("options")
            val options = mutableListOf<String>()
            for (o in 0 until optsArr.length()) {
                options.add(optsArr.getString(o))
            }

            list.add(
                Question(
                    id = qObj.optInt("id", i + 1),
                    category = com.example.data.model.GameCategory.ALL,
                    difficulty = com.example.data.model.GameDifficulty.MEDIUM,
                    clues = clues,
                    extraClue = qObj.optString("extraClue", ""),
                    correctAnswer = qObj.optString("correctAnswer", ""),
                    options = options,
                    explanation = qObj.optString("explanation", "")
                )
            )
        }
        return list
    }

    /**
     * Publish game packet to a specific room topic.
     */
    suspend fun publishPacket(roomCode: String, packet: JSONObject): Boolean = withContext(Dispatchers.IO) {
        if (!networkMonitor.isConnected()) return@withContext false

        packet.put("senderId", localPlayerId)
        val topic = "man_ana_duel_$roomCode"
        val url = "$BASE_NTFY_URL/$topic"

        try {
            val mediaType = "text/plain; charset=utf-8".toMediaType()
            val body = packet.toString().toRequestBody(mediaType)
            val request = Request.Builder()
                .url(url)
                .post(body)
                .header("Title", "Duel Event")
                .build()

            client.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed publishing packet to $topic: ${e.message}")
            return@withContext false
        }
    }

    /**
     * Publish join event when player enters room.
     */
    suspend fun sendPlayerJoined(roomCode: String, localOpponentInfo: OnlineOpponent) {
        val oppObj = JSONObject().apply {
            put("id", localPlayerId)
            put("name", localOpponentInfo.name)
            put("avatar", localOpponentInfo.avatar)
            put("countryFlag", localOpponentInfo.countryFlag)
            put("countryName", localOpponentInfo.countryName)
            put("trophies", localOpponentInfo.trophies)
            put("rankTitle", localOpponentInfo.rankTitle)
            put("pingMs", 28)
        }
        val packet = JSONObject().apply {
            put("type", "PLAYER_JOINED")
            put("roomCode", roomCode)
            put("opponent", oppObj)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Host broadcasts match start with full question payload.
     */
    suspend fun sendStartMatch(roomCode: String, hostInfo: OnlineOpponent, questions: List<Question>) {
        val hostObj = JSONObject().apply {
            put("id", localPlayerId)
            put("name", hostInfo.name)
            put("avatar", hostInfo.avatar)
            put("countryFlag", hostInfo.countryFlag)
            put("countryName", hostInfo.countryName)
            put("trophies", hostInfo.trophies)
            put("rankTitle", hostInfo.rankTitle)
            put("pingMs", 24)
        }

        val questionsArray = JSONArray()
        for (q in questions) {
            val qObj = JSONObject().apply {
                put("id", q.id)
                val cluesArr = JSONArray()
                q.clues.forEach { cluesArr.put(it) }
                put("clues", cluesArr)
                put("extraClue", q.extraClue)
                put("correctAnswer", q.correctAnswer)
                val optsArr = JSONArray()
                q.options.forEach { optsArr.put(it) }
                put("options", optsArr)
                put("explanation", q.explanation)
            }
            questionsArray.put(qObj)
        }

        val packet = JSONObject().apply {
            put("type", "START_MATCH")
            put("roomCode", roomCode)
            put("host", hostObj)
            put("questions", questionsArray)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Broadcast live answer submission in real-time.
     */
    suspend fun sendAnswerSubmitted(
        roomCode: String,
        questionIndex: Int,
        isCorrect: Boolean,
        selectedOption: String,
        timeTakenSec: Float,
        pointsEarned: Int,
        newTotalScore: Int
    ) {
        val packet = JSONObject().apply {
            put("type", "PLAYER_ANSWER")
            put("roomCode", roomCode)
            put("questionIndex", questionIndex)
            put("isCorrect", isCorrect)
            put("selectedOption", selectedOption)
            put("timeTakenSec", timeTakenSec)
            put("pointsEarned", pointsEarned)
            put("newTotalScore", newTotalScore)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Send live floating emoji reaction.
     */
    suspend fun sendLiveReaction(roomCode: String, emoji: String) {
        val packet = JSONObject().apply {
            put("type", "LIVE_REACTION")
            put("roomCode", roomCode)
            put("emoji", emoji)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Sync transition to next question.
     */
    suspend fun sendNextQuestionSync(roomCode: String, nextQuestionIndex: Int) {
        val packet = JSONObject().apply {
            put("type", "NEXT_ROUND_SYNC")
            put("roomCode", roomCode)
            put("nextQuestionIndex", nextQuestionIndex)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Broadcast match leave.
     */
    suspend fun sendMatchLeave(roomCode: String) {
        val packet = JSONObject().apply {
            put("type", "MATCH_LEAVE")
            put("roomCode", roomCode)
        }
        publishPacket(roomCode, packet)
    }

    /**
     * Start listening and broadcasting on Quick Match queue.
     */
    fun startQuickMatchQueue(
        scope: CoroutineScope,
        localPlayerInfo: OnlineOpponent,
        suggestedRoomCode: String
    ) {
        matchmakingJob?.cancel()
        matchmakingJob = scope.launch(Dispatchers.IO) {
            val oppObj = JSONObject().apply {
                put("id", localPlayerId)
                put("name", localPlayerInfo.name)
                put("avatar", localPlayerInfo.avatar)
                put("countryFlag", localPlayerInfo.countryFlag)
                put("countryName", localPlayerInfo.countryName)
                put("trophies", localPlayerInfo.trophies)
                put("rankTitle", localPlayerInfo.rankTitle)
            }
            val seekPacket = JSONObject().apply {
                put("type", "QUICK_MATCH_SEEK")
                put("senderId", localPlayerId)
                put("roomCode", suggestedRoomCode)
                put("opponent", oppObj)
            }

            // Post seek request to global hub
            try {
                val mediaType = "text/plain; charset=utf-8".toMediaType()
                val body = seekPacket.toString().toRequestBody(mediaType)
                val request = Request.Builder()
                    .url("$BASE_NTFY_URL/$MATCHMAKING_TOPIC")
                    .post(body)
                    .build()
                client.newCall(request).execute().close()
            } catch (e: Exception) {
                Log.e(TAG, "Quick match broadcast error: ${e.message}")
            }

            // Listen for matches on the matchmaking topic
            connectEventStream(MATCHMAKING_TOPIC)
        }
    }

    fun stopQuickMatchQueue() {
        matchmakingJob?.cancel()
        matchmakingJob = null
    }

    fun unsubscribe() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        currentSubscribedTopic = null
    }
}
