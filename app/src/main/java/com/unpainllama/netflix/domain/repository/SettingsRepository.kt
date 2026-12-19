package com.unpainllama.netflix.domain.repository

import com.unpainllama.netflix.domain.model.AppSettings
import com.unpainllama.netflix.domain.model.CredentialStatus
import com.unpainllama.netflix.domain.model.CredentialTestResult
import com.unpainllama.netflix.domain.model.DatabaseStatus
import com.unpainllama.netflix.domain.model.ImageQuality
import com.unpainllama.netflix.domain.model.TmdbCredentialInput
import kotlinx.coroutines.flow.Flow

/** DataStore/Keystore settings contract. No credential value is exposed by observations. */
interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun updateLanguage(languageTag: String)
    suspend fun updateRegion(regionCode: String)
    suspend fun updateImageQuality(quality: ImageQuality)

    suspend fun getCredentialStatus(): CredentialStatus
    suspend fun testCredential(credential: TmdbCredentialInput): CredentialTestResult
    suspend fun saveCredential(credential: TmdbCredentialInput)
    suspend fun clearCredential()

    suspend fun clearImageCache()
    suspend fun clearHttpCache()
    suspend fun getDatabaseStatus(): DatabaseStatus
}
