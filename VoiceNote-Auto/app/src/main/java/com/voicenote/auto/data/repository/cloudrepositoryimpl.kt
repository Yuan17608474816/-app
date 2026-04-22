package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.CloudProvider
import com.voicenote.auto.domain.repository.CloudRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudRepositoryImpl @Inject constructor() : CloudRepository {

    override suspend fun isAuthenticated(provider: String): Boolean = false

    override suspend fun authenticate(provider: String): AppResult<Unit> =
        AppResult.Error(AppError.CloudError.AuthFailed(provider))

    override suspend fun uploadFile(localPath: String, remotePath: String): AppResult<String> =
        AppResult.Error(AppError.CloudError.UploadFailed("none", "Not implemented"))

    override suspend fun uploadFolder(localDir: String, remoteDir: String): AppResult<Unit> =
        AppResult.Error(AppError.CloudError.UploadFailed("none", "Not implemented"))

    override suspend fun remotePathExists(remotePath: String): AppResult<Boolean> =
        AppResult.Success(false)

    override fun getAvailableProviders(): List<CloudProvider> = listOf(
        CloudProvider("baidu", "百度网盘", "☁️", false),
        CloudProvider("onedrive", "OneDrive", "💠", false),
        CloudProvider("nutstore", "坚果云", "🌰", false),
        CloudProvider("webdav", "WebDAV", "🔗", false)
    )

    override fun getConfiguredProvider(): CloudProvider? = null

    override suspend fun disconnect(provider: String): AppResult<Unit> =
        AppResult.Success(Unit)
}
