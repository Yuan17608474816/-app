package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.Speaker
import com.voicenote.auto.domain.model.Transcript
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(
    tableName = "transcript",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class TranscriptEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val engine: String,
    val fullText: String,
    val segmentsJson: String,    // JSON-serialized List<Segment>
    val speakersJson: String?,   // JSON-serialized List<Speaker>
    val estimatedAccuracy: Float,
    val createdAt: Long
)

private val json = Json { ignoreUnknownKeys = true }

fun TranscriptEntity.toDomain(): Transcript = Transcript(
    id = id,
    taskId = taskId,
    engine = engine,
    fullText = fullText,
    segments = json.decodeFromString<List<Segment>>(segmentsJson),
    speakers = speakersJson?.let { json.decodeFromString<List<Speaker>>(it) },
    estimatedAccuracy = estimatedAccuracy,
    createdAt = createdAt
)

fun Transcript.toEntity(): TranscriptEntity = TranscriptEntity(
    id = id,
    taskId = taskId,
    engine = engine,
    fullText = fullText,
    segmentsJson = json.encodeToString(segments),
    speakersJson = speakers?.let { json.encodeToString(it) },
    estimatedAccuracy = estimatedAccuracy,
    createdAt = createdAt
)
