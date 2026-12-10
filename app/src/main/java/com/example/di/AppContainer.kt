package com.example.di

import android.content.Context
import com.example.R
import com.example.data.firebase.UserLibraryRepository
import com.example.data.remote.MovieBoxApiClient
import com.example.data.remote.MovieBoxSettingsStore
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore: MovieBoxSettingsStore by lazy {
        MovieBoxSettingsStore(appContext)
    }

    val movieBoxApi: MovieBoxApiClient by lazy {
        MovieBoxApiClient(settingsStore)
    }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    val userLibraryRepository: UserLibraryRepository by lazy {
        UserLibraryRepository(firestore)
    }
}
