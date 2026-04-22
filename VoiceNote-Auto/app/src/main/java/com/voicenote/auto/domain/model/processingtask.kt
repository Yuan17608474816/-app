package com.voicenote.auto.domain.model

/**
 * Processing task state machine.
 *
 * State transitions:
 * PENDING → TRANSCRIBING → CLASSIFYING → GENERATING → BACKING_UP → DONE
 *                    ↓            ↓            ↓            ↓
 *                FAILED       FAILED       FAILED       FAILED
 *                    ↓            ↓            ↓            ↓
 *              (retry → TRANSCRIBING / CLASSIFYING / GENERATING / BACKING_UP)
 */
enum class TaskStatus {
    PENDING,
    TRANSCRIBING,
    CLASSIFYING,
    GENERATING,
    BACKING_UP,
    DONE,
    FAILED;

    fun isTerminal(): Boolean = this == DONE
    fun isFailed(): Boolean = this == FAILED
    fun isActive(): Boolean = !isTerminal() && !isFailed()

    /** Next state in happy path */
    fun next(): TaskStatus? = when (this) {
        PENDING -> TRANSCRIBING
        TRANSCRIBING -> CLASSIFYING
        CLASSIFYING -> GENERATING
        GENERATING -> BACKING_UP
        BACKING_UP -> DONE
        DONE, FAILED -> null
    }
}

/**
 * Core processing task entity.
 */
data class ProcessingTask(
    val id: String,
    val audioPath: String,
    val audioHash: String,
    val status: TaskStatus = TaskStatus.PENDING,
    val category: Category? = null,
    val confidence: Float = 0f,
    val coreTopic: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val errorMsg: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
) {
    val canRetry: Boolean get() = status.isFailed() && retryCount < maxRetries
    val needsConfirmation: Boolean get() = category != null && confidence < 0.7f

    /** Create a copy with status updated and timestamp refreshed */
    fun withStatus(newStatus: TaskStatus, error: String? = null): ProcessingTask =
        copy(
            status = newStatus,
            updatedAt = System.currentTimeMillis(),
            errorMsg = error
        )

    /** Create a retry copy */
    fun forRetry(): ProcessingTask? {
        if (!canRetry) return null
        val retryStatus = when {
            errorMsg?.contains("transcri") == true -> TaskStatus.TRANSCRIBING
            errorMsg?.contains("classif") == true -> TaskStatus.CLASSIFYING
            errorMsg?.contains("generat") == true -> TaskStatus.GENERATING
            errorMsg?.contains("backup") == true -> TaskStatus.BACKING_UP
            else -> TaskStatus.TRANSCRIBING
        }
        return copy(
            status = retryStatus,
            retryCount = retryCount + 1,
            updatedAt = System.currentTimeMillis(),
            errorMsg = null
        )
    }
}

/**
 * Generated document entity.
 */
data class GeneratedDoc(
    val id: String,
    val taskId: String,
    val docType: DocFormat,
    val filePath: String,
    val fileSize: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)
