package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult

/**
 * Repository for cloud backup operations.
 *
 * Abstracts over different cloud providers (Baidu, OneDrive, Nutstore, WebDAV).
 * Handles auth, upload, retry, and status tracking.
 */
interface CloudRepository {

    /** Check if a cloud provider is configured and authenticated */
    suspend fun isAuthenticated(provider: String): Boolean

    /** Authenticate with a cloud provider (may launch browser/OAuth flow) */
    suspend fun authenticate(provider: String): AppResult<Unit>

    /** Upload a file to the configured cloud provider */
    suspend fun uploadFile(localPath: String, remotePath: String): AppResult<String>

    /** Upload an entire folder recursively */
    suspend fun uploadFolder(localDir: String, remoteDir: String): AppResult<Unit>

    /** Check if a remote path exists */
    suspend fun remotePathExists(remotePath: String): AppResult<Boolean>

    /** Get available cloud providers */
    fun getAvailableProviders(): List<CloudProvider>

    /** Get currently configured provider */
    fun getConfiguredProvider(): CloudProvider?

    /** Disconnect from cloud provider */
    suspend fun disconnect(provider: String): AppResult<Unit>
}

data class CloudProvider(
    val id: String,
    val displayName: String,
    val icon: String,
    val isConfigured: Boolean
)
