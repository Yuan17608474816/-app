package com.voicenote.auto.domain.model

/**
 * Unified result wrapper for all operations.
 * Enforces explicit error handling — no silent failures.
 */
sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val error: AppError) : AppResult<Nothing>()
    data object Loading : AppResult<Nothing>()

    /** Map success value, propagate errors */
    fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
        is Loading -> Loading
    }

    /** Get value or null */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /** Get value or default */
    fun getOrDefault(default: T): T = when (this) {
        is Success -> data
        else -> default
    }

    /** Check if success */
    val isSuccess: Boolean get() = this is Success

    /** Check if error */
    val isError: Boolean get() = this is Error

    /** Check if loading */
    val isLoading: Boolean get() = this is Loading
}

/**
 * Typed error hierarchy.
 * Each error carries context for debugging and user messaging.
 */
sealed class AppError : Exception() {
    /** STT engine errors */
    sealed class SttError : AppError() {
        data class EngineUnavailable(val engine: String, override val message: String) : SttError()
        data class TranscriptionFailed(val engine: String, override val message: String) : SttError()
        data class LowAccuracy(val engine: String, val accuracy: Float) : SttError()
        data class FileNotSupported(val format: String) : SttError()
    }

    /** Classification errors */
    sealed class ClassifyError : AppError() {
        data class LlmFailed(override val message: String) : ClassifyError()
        data class LowConfidence(val confidence: Float) : ClassifyError()
    }

    /** Document generation errors */
    sealed class DocGenError : AppError() {
        data class TemplateNotFound(val category: String) : DocGenError()
        data class GenerationFailed(val format: String, override val message: String) : DocGenError()
        data class StorageFull(val requiredBytes: Long) : DocGenError()
    }

    /** Cloud backup errors */
    sealed class CloudError : AppError() {
        data class AuthFailed(val provider: String) : CloudError()
        data class UploadFailed(val provider: String, override val message: String) : CloudError()
        data class NetworkUnavailable(val provider: String) : CloudError()
        data class QuotaExceeded(val provider: String) : CloudError()
    }

    /** File system errors */
    sealed class FileError : AppError() {
        data class NotFound(val path: String) : FileError()
        data class PermissionDenied(val path: String) : FileError()
        data class ReadFailed(val path: String, override val message: String) : FileError()
        data class WriteFailed(val path: String, override val message: String) : FileError()
    }

    /** Network errors */
    data class NetworkError(override val message: String) : AppError()
    data class TimeoutError(override val message: String) : AppError()

    /** Unknown / unexpected errors */
    data class UnknownError(override val message: String, val cause: Throwable? = null) : AppError()

    /** User-visible error message (safe to show in UI) */
    fun userMessage(): String = when (this) {
        is SttError.EngineUnavailable -> "语音转写引擎 ${engine} 不可用"
        is SttError.TranscriptionFailed -> "语音转写失败，请重试"
        is SttError.LowAccuracy -> "转写准确率较低 (${(accuracy * 100).toInt()}%)，建议切换引擎"
        is SttError.FileNotSupported -> "不支持 ${format} 格式的录音文件"
        is ClassifyError.LlmFailed -> "AI 分类失败，已归入「其他」"
        is ClassifyError.LowConfidence -> "AI 不确定分类，请手动确认"
        is DocGenError.TemplateNotFound -> "未找到模板，使用默认格式"
        is DocGenError.GenerationFailed -> "文档生成失败：$message"
        is DocGenError.StorageFull -> "存储空间不足"
        is CloudError.AuthFailed -> "云盘认证失败，请重新登录"
        is CloudError.UploadFailed -> "云盘上传失败"
        is CloudError.NetworkUnavailable -> "网络不可用，稍后自动重试"
        is CloudError.QuotaExceeded -> "云盘空间已满"
        is FileError.NotFound -> "文件不存在"
        is FileError.PermissionDenied -> "没有文件访问权限"
        is FileError.ReadFailed -> "文件读取失败"
        is FileError.WriteFailed -> "文件写入失败"
        is NetworkError -> "网络错误，请检查连接"
        is TimeoutError -> "请求超时，请重试"
        is UnknownError -> "发生未知错误"
    }

    /** Whether this error is retryable */
    val isRetryable: Boolean get() = when (this) {
        is SttError.TranscriptionFailed -> true
        is SttError.LowAccuracy -> true
        is ClassifyError.LlmFailed -> true
        is CloudError.UploadFailed -> true
        is CloudError.NetworkUnavailable -> true
        is NetworkError -> true
        is TimeoutError -> true
        else -> false
    }
}
