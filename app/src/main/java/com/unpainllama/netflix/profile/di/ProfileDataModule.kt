package com.unpainllama.netflix.profile.di

import com.unpainllama.netflix.domain.repository.ProfileRepository
import com.unpainllama.netflix.profile.data.LocalProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ProfileDataModule {
    @Binds
    @Singleton
    abstract fun bindProfileRepository(
        repository: LocalProfileRepository
    ): ProfileRepository
}
