package com.unpainllama.netflix.data.tmdb.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.unpainllama.netflix.data.tmdb.api.TmdbService
import com.unpainllama.netflix.data.tmdb.mapping.TmdbDomainMapper
import com.unpainllama.netflix.data.tmdb.mapping.TmdbImageUrlFactory
import com.unpainllama.netflix.data.tmdb.network.MissingTmdbCredentialProvider
import com.unpainllama.netflix.data.tmdb.network.TmdbAuthenticationInterceptor
import com.unpainllama.netflix.data.tmdb.network.TmdbCredentialProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TmdbCredentialModule {
    @Binds
    @Singleton
    abstract fun bindTmdbCredentialProvider(
        provider: MissingTmdbCredentialProvider
    ): TmdbCredentialProvider
}

@Module
@InstallIn(SingletonComponent::class)
object TmdbNetworkModule {
    @Provides
    @Singleton
    fun provideTmdbJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideTmdbOkHttpClient(provider: TmdbCredentialProvider): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(TmdbAuthenticationInterceptor(provider))
            .build()

    @Provides
    @Singleton
    fun provideTmdbRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(TMDbApiBaseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideTmdbService(retrofit: Retrofit): TmdbService =
        retrofit.create(TmdbService::class.java)

    @Provides
    @Singleton
    fun provideTmdbImageUrlFactory(): TmdbImageUrlFactory = TmdbImageUrlFactory()

    @Provides
    @Singleton
    fun provideTmdbDomainMapper(images: TmdbImageUrlFactory): TmdbDomainMapper =
        TmdbDomainMapper(images)

    private const val TMDbApiBaseUrl = "https://api.themoviedb.org/3/"
}
