package dev.benedek.sael.services

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dev.benedek.sael.activities.MainActivity

class PlaybackService : MediaSessionService() {
	private var mediaSession: MediaSession? = null


	override fun onCreate() {
		super.onCreate()
		val player = ExoPlayer.Builder(this).build()

		val intent = Intent(this, MainActivity::class.java).apply {
			// flags:
			// - Single top (launch or bring to foreground)
			// - Clear top (returns all activities above)
			flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
		}

		val pendingIntent = PendingIntent.getActivity(
			this,
			0,
			intent,
			// flags:
			// - Immutable (affecting the send method only?)
			// - Update current (idk., is it necessary?)
			PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
		)

		/**
		 * Getting the media session.
		 * Any customization of the session notification should go here(?)
		 */
		mediaSession = MediaSession.Builder(this, player)
			.setSessionActivity(pendingIntent)
			.build()
	}

	override fun onDestroy() {
		mediaSession?.run {
			player.release()
			release()
			mediaSession = null
		}
		super.onDestroy()
	}

	// TODO: Why is this needed? why can't be accessed directly?
	override fun onGetSession(p0: MediaSession.ControllerInfo): MediaSession? = mediaSession
}