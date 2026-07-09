package com.github.takahashishuuhei.mp.playback

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the single ExoPlayer instance and MediaSession so playback survives the app
 * being backgrounded or the screen turning off. The AB-repeat polling loop lives here
 * (not in the Activity/ViewModel) so it keeps working while the UI isn't visible.
 */
class PlaybackService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var pointAMs: Long? = null
    private var pointBMs: Long? = null

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                pointAMs = null
                pointBMs = null
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && (pointAMs == null || pointBMs == null)) {
                    player.seekTo(0)
                    player.play()
                }
            }
        })
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(AbSessionCallback())
            .build()
        startAbLoop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = mediaSession

    private fun startAbLoop() {
        serviceScope.launch {
            while (isActive) {
                delay(AB_POLL_INTERVAL_MS)
                val a = pointAMs
                val b = pointBMs
                if (a != null && b != null && b > a && player.isPlaying && player.currentPosition >= b) {
                    player.seekTo(a)
                }
            }
        }
    }

    private inner class AbSessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val base = super.onConnect(session, controller)
            val sessionCommands = base.availableSessionCommands.buildUpon()
                .add(SessionCommand(COMMAND_SET_AB_POINTS, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.accept(sessionCommands, base.availablePlayerCommands)
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == COMMAND_SET_AB_POINTS) {
                val a = args.getLong(EXTRA_POINT_A, -1L)
                val b = args.getLong(EXTRA_POINT_B, -1L)
                pointAMs = a.takeIf { it >= 0 }
                pointBMs = b.takeIf { it >= 0 }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession.release()
        player.release()
        super.onDestroy()
    }

    companion object {
        const val COMMAND_SET_AB_POINTS = "com.github.takahashishuuhei.mp.SET_AB_POINTS"
        const val EXTRA_POINT_A = "pointA"
        const val EXTRA_POINT_B = "pointB"
        private const val AB_POLL_INTERVAL_MS = 100L
    }
}
