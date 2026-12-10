package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object SearchRoute

@Serializable
object LibraryRoute

@Serializable
object SettingsRoute

@Serializable
data class DetailRoute(
    val subjectId: String,
    val detailPath: String = "",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val subjectType: Int = 1,
    val releaseYear: String = "",
    val rating: Double = 0.0,
)

@Serializable
data class PlayerRoute(
    val subjectId: String,
    val detailPath: String = "",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val subjectType: Int = 1,
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",
    val startPositionMs: Long = 0L,
)
