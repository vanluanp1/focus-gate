package com.focusgate.app.system.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import com.focusgate.app.R
import com.focusgate.app.domain.model.FocusSoundProfile
import com.focusgate.app.domain.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plays crisp Focus Gate harmonic chimes, custom user-picked Android ringtones,
 * and purposeful haptic vibration patterns to reinforce focus & interrupt distractions.
 */
@Singleton
class FocusSoundEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private var activePlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var stopRingtoneRunnable: Runnable? = null

    fun resolveAlertSoundUri(settings: ReminderSettings, isSessionEnd: Boolean): Uri? {
        return when (settings.soundProfile) {
            FocusSoundProfile.SILENT -> null
            FocusSoundProfile.FOCUS_CHIME -> rawUri(
                if (isSessionEnd) R.raw.chime_session_complete else R.raw.chime_mid_checkin
            )
            FocusSoundProfile.ATTENTIVE_BELL -> rawUri(R.raw.chime_mid_checkin)
            FocusSoundProfile.SYSTEM_RINGTONE -> {
                val parsed = settings.customRingtoneUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                parsed ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
        }
    }

    fun rawUri(@RawRes resId: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$resId")

    fun playWarningPause(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(longArrayOf(0L, 75L, 60L, 110L), intArrayOf(0, 200, 0, 240))
        }
        if (settings.soundEffectsEnabled && settings.soundProfile != FocusSoundProfile.SILENT) {
            playRawChime(R.raw.chime_warning_pause)
        }
    }

    fun playCautionNudge(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(longArrayOf(0L, 55L), intArrayOf(0, 170))
        }
        if (settings.soundEffectsEnabled && settings.soundProfile != FocusSoundProfile.SILENT) {
            playRawChime(R.raw.chime_warning_pause)
        }
    }

    fun playPositiveConfirm(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(longArrayOf(0L, 28L), intArrayOf(0, 130))
        }
        if (settings.soundEffectsEnabled && settings.soundProfile != FocusSoundProfile.SILENT) {
            playRawChime(R.raw.chime_focus_start)
        }
    }

    fun playSessionStart(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(longArrayOf(0L, 40L, 45L, 65L), intArrayOf(0, 160, 0, 220))
        }
        if (settings.soundEffectsEnabled && settings.soundProfile != FocusSoundProfile.SILENT) {
            playRawChime(R.raw.chime_focus_start)
        }
    }

    fun playSessionCompleteAlert(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(
                longArrayOf(0L, 160L, 100L, 180L, 100L, 260L),
                intArrayOf(0, 220, 0, 240, 0, 255)
            )
        }
        playUriOrRaw(settings, isSessionEnd = true)
    }

    fun previewNotificationRingtone(settings: ReminderSettings) {
        if (settings.hapticFeedbackEnabled) {
            vibrateWaveform(longArrayOf(0L, 80L, 60L, 120L), intArrayOf(0, 200, 0, 230))
        }
        playUriOrRaw(settings, isSessionEnd = true)
    }

    fun previewWarningChime() {
        vibrateWaveform(longArrayOf(0L, 75L, 60L, 110L), intArrayOf(0, 200, 0, 240))
        playRawChime(R.raw.chime_warning_pause)
    }

    fun stopPlayback() {
        runOnMain {
            stopPlaybackOnMain()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun stopPlaybackOnMain() {
        stopRingtoneRunnable?.let { mainHandler.removeCallbacks(it) }
        stopRingtoneRunnable = null
        val player = activePlayer
        activePlayer = null
        if (player != null) {
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        val ringtone = activeRingtone
        activeRingtone = null
        if (ringtone != null) {
            runCatching { ringtone.stop() }
        }
    }

    private fun playUriOrRaw(settings: ReminderSettings, isSessionEnd: Boolean) {
        val uri = resolveAlertSoundUri(settings, isSessionEnd) ?: return
        if (settings.soundProfile == FocusSoundProfile.SYSTEM_RINGTONE) {
            runOnMain {
                stopPlaybackOnMain()
                runCatching {
                    val ringtone = RingtoneManager.getRingtone(context, uri)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone?.isLooping = false
                    }
                    activeRingtone = ringtone
                    ringtone?.play()
                    val autoStop = Runnable {
                        runCatching {
                            if (activeRingtone === ringtone) {
                                ringtone?.stop()
                                activeRingtone = null
                            }
                        }
                    }
                    stopRingtoneRunnable = autoStop
                    mainHandler.postDelayed(autoStop, 4_000L)
                }
            }
        } else {
            val resId = if (settings.soundProfile == FocusSoundProfile.ATTENTIVE_BELL || !isSessionEnd) {
                R.raw.chime_mid_checkin
            } else {
                R.raw.chime_session_complete
            }
            playRawChime(resId)
        }
    }

    private fun playRawChime(@RawRes resId: Int) {
        runOnMain {
            stopPlaybackOnMain()
            val player = MediaPlayer()
            val started = runCatching {
                val afd = context.resources.openRawResourceFd(resId) ?: return@runCatching false
                afd.use {
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                player.setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                }
                player.setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                    true
                }
                player.prepare()
                player.start()
                activePlayer = player
                true
            }.getOrDefault(false)
            if (!started) {
                runCatching { player.release() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(VibratorManager::class.java)
                mgr?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                vibrator.vibrate(timings, -1)
            }
        }
    }
}
