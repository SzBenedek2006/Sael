package dev.benedek.sael.data.model

import android.net.Uri


data class Album(
	val id: Long,
	val title: String?,
	val artist: String?,
	val duration: Long,
	val year: Long,
	val artworkUri: Uri,
	val path: String?,
	val tracks: List<Track> // TODO
)
