package com.thesis.fursight.feature.users.di

import com.thesis.fursight.feature.users.data.local.UserProfileStore
import com.thesis.fursight.feature.users.data.remote.UserProfileRemoteDataSource
import com.thesis.fursight.feature.users.data.repository.DefaultUserProfileRepository
import com.thesis.fursight.feature.users.domain.repository.UserProfileRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val userModule = module {
    single { UserProfileStore(androidContext()) }
    single { UserProfileRemoteDataSource() }
    single<UserProfileRepository> { DefaultUserProfileRepository(androidContext(), get()) }
}