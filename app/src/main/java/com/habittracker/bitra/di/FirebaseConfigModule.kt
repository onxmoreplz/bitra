package com.habittracker.bitra.di

import android.content.Context
import com.habittracker.bitra.R
import com.habittracker.bitra.core.data.repository.GoogleWebClientId
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** google-services 플러그인이 app/google-services.json 에서 만든 값을 core:data 에 넘긴다. */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseConfigModule {

    @Provides
    fun provideGoogleWebClientId(@ApplicationContext context: Context): GoogleWebClientId =
        GoogleWebClientId(context.getString(R.string.default_web_client_id))
}
