package com.example.service

import android.os.SystemClock
import com.example.audio.WorkoutSoundEngine
import com.example.data.PulseRepository
import com.example.data.entity.IntervalPresetEntity
import com.example.model.ActiveSessionType
import com.example.model.SoundPreset
import com.example.model.TimerPhase
import com.example.model.TimerStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveTimerUiState(
    val sessionType: ActiveSessionType = ActiveSessionType.NONE,
    val title: String = "",
    val phase: TimerPhase = TimerPhase.IDLE,
    val remainingMillis: Long = 0L,
    val stepDurationMillis: Long = 1L,
    val stepIndex: Int = 0,
    val totalSteps: Int = 0,
    val currentRound: Int = 1,
    val totalRounds: Int = 1,
    val currentCycle: Int = 1,
    val totalCycles: Int = 1,
    val currentRepeat: Int = 1,
    val totalRepeats: Int = 1,
    val nextPhaseLabel: String = "",
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isComplete: Boolean = false,
    val soundPresetId: String = SoundPreset.GYM_BELL.id,
    val customSoundUri: String? = null,
    val vibrate: Boolean = true,
    val countdownBeeps: Boolean = true,
    val totalRemainingMillis: Long = 0L
) {
    val progress: Float
        get() = if (stepDurationMillis <= 0L) 0f
        else (1f - (remainingMillis.toFloat() / stepDurationMillis.toFloat())).coerceIn(0f, 1f)
}

class TimerEngine(
    private val soundEngine: WorkoutSoundEngine,
    private val repository: PulseRepository,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private var steps: List<TimerStep> = emptyList()
    private var currentStepIndex: Int = 0
    private var stepEndElapsedRealtime: Long = 0L
    private var lastCountdownBeepSecond: Int = -1
    private var lastNotificationSecond: Long = -1L

    var onServiceStateChanged: ((shouldRunForeground: Boolean) -> Unit)? = null
    var onNotificationUpdate: ((ActiveTimerUiState) -> Unit)? = null

    private val _state = MutableStateFlow(ActiveTimerUiState())
    val state: StateFlow<ActiveTimerUiState> = _state.asStateFlow()

    fun startInterval(preset: IntervalPresetEntity) {
        val builtSteps = buildIntervalSteps(preset)
        if (builtSteps.isEmpty()) return

        steps = builtSteps
        currentStepIndex = 0
        lastCountdownBeepSecond = -1
        lastNotificationSecond = -1L

        val first = steps.first()
        stepEndElapsedRealtime = SystemClock.elapsedRealtime() + first.durationMillis

        _state.value = ActiveTimerUiState(
            sessionType = ActiveSessionType.INTERVAL,
            title = preset.name,
            phase = first.phase,
            remainingMillis = first.durationMillis,
            stepDurationMillis = first.durationMillis,
            stepIndex = 0,
            totalSteps = steps.size,
            currentRound = first.round,
            totalRounds = first.totalRounds,
            currentCycle = first.cycle,
            totalCycles = first.totalCycles,
            nextPhaseLabel = nextStepPreview(0),
            isRunning = true,
            isPaused = false,
            isComplete = false,
            soundPresetId = preset.soundPreset,
            customSoundUri = preset.customSoundUri,
            vibrate = preset.vibrate,
            countdownBeeps = preset.countdownBeeps,
            totalRemainingMillis = calculateTotalRemaining(0, first.durationMillis)
        )

        triggerPhaseFeedback(first.phase, preset.soundPreset, preset.customSoundUri, preset.vibrate)
        onServiceStateChanged?.invoke(true)
        startTicker()
    }

    fun startQuickTimer(
        title: String,
        durationSeconds: Int,
        repeatCount: Int = 1,
        repeatGapMinutes: Int = 0,
        soundPresetId: String,
        customSoundUri: String?,
        vibrate: Boolean
    ) {
        val safeDurationMs = (durationSeconds.coerceAtLeast(1)) * 1000L
        val safeRepeats = repeatCount.coerceIn(1, 99)
        val gapMs = (repeatGapMinutes.coerceAtLeast(0)) * 60_000L

        val builtSteps = mutableListOf<TimerStep>()
        for (i in 1..safeRepeats) {
            builtSteps.add(
                TimerStep(
                    phase = TimerPhase.WORK,
                    durationMillis = safeDurationMs,
                    round = i,
                    totalRounds = safeRepeats,
                    cycle = 1,
                    totalCycles = 1,
                    subtitle = if (safeRepeats > 1) "Countdown $i of $safeRepeats" else "Countdown"
                )
            )
            if (i < safeRepeats && gapMs > 0L) {
                builtSteps.add(
                    TimerStep(
                        phase = TimerPhase.REPEAT_WAIT,
                        durationMillis = gapMs,
                        round = i,
                        totalRounds = safeRepeats,
                        cycle = 1,
                        totalCycles = 1,
                        subtitle = "Next ring in ${repeatGapMinutes}m"
                    )
                )
            }
        }

        steps = builtSteps
        currentStepIndex = 0
        lastCountdownBeepSecond = -1
        lastNotificationSecond = -1L

        val first = steps.first()
        stepEndElapsedRealtime = SystemClock.elapsedRealtime() + first.durationMillis

        _state.value = ActiveTimerUiState(
            sessionType = ActiveSessionType.QUICK_TIMER,
            title = title,
            phase = first.phase,
            remainingMillis = first.durationMillis,
            stepDurationMillis = first.durationMillis,
            stepIndex = 0,
            totalSteps = steps.size,
            currentRound = 1,
            totalRounds = safeRepeats,
            currentRepeat = 1,
            totalRepeats = safeRepeats,
            nextPhaseLabel = nextStepPreview(0),
            isRunning = true,
            isPaused = false,
            isComplete = false,
            soundPresetId = soundPresetId,
            customSoundUri = customSoundUri,
            vibrate = vibrate,
            countdownBeeps = repository.settings.value.countdownBeeps,
            totalRemainingMillis = calculateTotalRemaining(0, first.durationMillis)
        )

        onServiceStateChanged?.invoke(true)
        startTicker()
    }

    fun pause() {
        val current = _state.value
        if (!current.isRunning || current.isComplete) return
        tickJob?.cancel()
        val remaining = (stepEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        val updated = current.copy(
            remainingMillis = remaining,
            totalRemainingMillis = calculateTotalRemaining(currentStepIndex, remaining),
            isRunning = false,
            isPaused = true
        )
        _state.value = updated
        onNotificationUpdate?.invoke(updated)
    }

    fun resume() {
        val current = _state.value
        if (!current.isPaused || current.isComplete || steps.isEmpty()) return
        stepEndElapsedRealtime = SystemClock.elapsedRealtime() + current.remainingMillis
        val updated = current.copy(isRunning = true, isPaused = false)
        _state.value = updated
        onServiceStateChanged?.invoke(true)
        onNotificationUpdate?.invoke(updated)
        startTicker()
    }

    fun skipStep() {
        val current = _state.value
        if (current.sessionType == ActiveSessionType.NONE || current.isComplete) return
        advanceToNextStep()
    }

    fun resetCurrentSession() {
        val current = _state.value
        if (steps.isEmpty()) return
        tickJob?.cancel()
        currentStepIndex = 0
        lastCountdownBeepSecond = -1
        val first = steps.first()
        _state.value = current.copy(
            phase = first.phase,
            remainingMillis = first.durationMillis,
            stepDurationMillis = first.durationMillis,
            stepIndex = 0,
            currentRound = first.round,
            currentCycle = first.cycle,
            currentRepeat = 1,
            nextPhaseLabel = nextStepPreview(0),
            isRunning = false,
            isPaused = true,
            isComplete = false,
            totalRemainingMillis = calculateTotalRemaining(0, first.durationMillis)
        )
        onNotificationUpdate?.invoke(_state.value)
    }

    fun stop() {
        tickJob?.cancel()
        steps = emptyList()
        currentStepIndex = 0
        lastCountdownBeepSecond = -1
        _state.value = ActiveTimerUiState()
        onServiceStateChanged?.invoke(false)
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val current = _state.value
                if (!current.isRunning || current.isComplete) break

                val remaining = (stepEndElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                val secLeft = ((remaining + 999L) / 1000L).toInt()

                if (current.countdownBeeps &&
                    repository.settings.value.countdownBeeps &&
                    secLeft in 1..3 &&
                    secLeft != lastCountdownBeepSecond &&
                    current.stepDurationMillis >= 4000L
                ) {
                    lastCountdownBeepSecond = secLeft
                    soundEngine.playCountdownTick(repository.settings.value.useAlarmStream)
                    if (current.vibrate && repository.settings.value.vibrateEnabled) {
                        soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.TICK)
                    }
                }

                val updated = current.copy(
                    remainingMillis = remaining,
                    totalRemainingMillis = calculateTotalRemaining(currentStepIndex, remaining)
                )
                _state.value = updated

                val notifSec = (remaining + 999L) / 1000L
                if (notifSec != lastNotificationSecond) {
                    lastNotificationSecond = notifSec
                    onNotificationUpdate?.invoke(updated)
                }

                if (remaining <= 0L) {
                    advanceToNextStep()
                } else {
                    delay(80L)
                }
            }
        }
    }

    private fun advanceToNextStep() {
        val current = _state.value
        val nextIndex = currentStepIndex + 1
        lastCountdownBeepSecond = -1

        if (nextIndex >= steps.size) {
            tickJob?.cancel()
            val doneState = current.copy(
                phase = TimerPhase.COMPLETE,
                remainingMillis = 0L,
                totalRemainingMillis = 0L,
                nextPhaseLabel = "Workout complete",
                isRunning = false,
                isPaused = false,
                isComplete = true
            )
            _state.value = doneState

            soundEngine.playCompletionFanfare(
                current.soundPresetId,
                current.customSoundUri,
                repository.settings.value.useAlarmStream
            )
            if (current.vibrate && repository.settings.value.vibrateEnabled) {
                soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.ALARM)
            }

            notificationHelper.showTimerCompleteNotification(
                title = "${current.title} Complete",
                message = if (current.sessionType == ActiveSessionType.INTERVAL) {
                    "Finished ${current.totalRounds} rounds × ${current.totalCycles} cycles!"
                } else {
                    "Timer finished."
                }
            )
            onServiceStateChanged?.invoke(false)
            return
        }

        currentStepIndex = nextIndex
        val step = steps[nextIndex]
        stepEndElapsedRealtime = SystemClock.elapsedRealtime() + step.durationMillis

        val updated = current.copy(
            phase = step.phase,
            remainingMillis = step.durationMillis,
            stepDurationMillis = step.durationMillis,
            stepIndex = nextIndex,
            currentRound = step.round,
            totalRounds = step.totalRounds,
            currentCycle = step.cycle,
            totalCycles = step.totalCycles,
            currentRepeat = if (current.sessionType == ActiveSessionType.QUICK_TIMER) step.round else current.currentRepeat,
            nextPhaseLabel = nextStepPreview(nextIndex),
            isRunning = true,
            isPaused = false,
            isComplete = false,
            totalRemainingMillis = calculateTotalRemaining(nextIndex, step.durationMillis)
        )
        _state.value = updated
        triggerPhaseFeedback(step.phase, current.soundPresetId, current.customSoundUri, current.vibrate)
        onNotificationUpdate?.invoke(updated)
    }

    private fun triggerPhaseFeedback(
        phase: TimerPhase,
        soundPresetId: String,
        customSoundUri: String?,
        vibrate: Boolean
    ) {
        val useAlarm = repository.settings.value.useAlarmStream
        when (phase) {
            TimerPhase.PREPARE -> {
                soundEngine.playCountdownTick(useAlarm)
            }
            TimerPhase.WORK -> {
                soundEngine.playSound(soundPresetId, customSoundUri, useAlarm)
                if (vibrate && repository.settings.value.vibrateEnabled) {
                    soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.WORK_START)
                }
            }
            TimerPhase.REST, TimerPhase.CYCLE_REST -> {
                soundEngine.playSound(SoundPreset.ZEN_CHIME.id, null, useAlarm)
                if (vibrate && repository.settings.value.vibrateEnabled) {
                    soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.STANDARD)
                }
            }
            TimerPhase.REPEAT_WAIT -> {
                soundEngine.playSound(soundPresetId, customSoundUri, useAlarm)
                if (vibrate && repository.settings.value.vibrateEnabled) {
                    soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.ALARM)
                }
            }
            else -> Unit
        }
    }

    private fun nextStepPreview(index: Int): String {
        val next = steps.getOrNull(index + 1) ?: return "Finish"
        val sec = (next.durationMillis / 1000L).toInt()
        val label = when (next.phase) {
            TimerPhase.PREPARE -> "Prepare"
            TimerPhase.WORK -> "Work"
            TimerPhase.REST -> "Rest"
            TimerPhase.CYCLE_REST -> "Set Rest"
            TimerPhase.REPEAT_WAIT -> "Repeat Wait"
            else -> next.phase.label
        }
        return "Next: $label (${sec}s)"
    }

    private fun calculateTotalRemaining(stepIdx: Int, currentRemainingMs: Long): Long {
        var total = currentRemainingMs.coerceAtLeast(0L)
        for (i in (stepIdx + 1) until steps.size) {
            total += steps[i].durationMillis
        }
        return total
    }

    private fun buildIntervalSteps(preset: IntervalPresetEntity): List<TimerStep> {
        val list = mutableListOf<TimerStep>()
        val safeRounds = preset.rounds.coerceAtLeast(1)
        val safeCycles = preset.cycles.coerceAtLeast(1)

        if (preset.prepareSeconds > 0) {
            list.add(
                TimerStep(
                    phase = TimerPhase.PREPARE,
                    durationMillis = preset.prepareSeconds * 1000L,
                    round = 1,
                    totalRounds = safeRounds,
                    cycle = 1,
                    totalCycles = safeCycles,
                    subtitle = "Get ready"
                )
            )
        }

        for (cycle in 1..safeCycles) {
            for (round in 1..safeRounds) {
                if (preset.workSeconds > 0) {
                    list.add(
                        TimerStep(
                            phase = TimerPhase.WORK,
                            durationMillis = preset.workSeconds * 1000L,
                            round = round,
                            totalRounds = safeRounds,
                            cycle = cycle,
                            totalCycles = safeCycles,
                            subtitle = "Round $round of $safeRounds"
                        )
                    )
                }
                if (round < safeRounds && preset.restSeconds > 0) {
                    list.add(
                        TimerStep(
                            phase = TimerPhase.REST,
                            durationMillis = preset.restSeconds * 1000L,
                            round = round,
                            totalRounds = safeRounds,
                            cycle = cycle,
                            totalCycles = safeCycles,
                            subtitle = "Recover"
                        )
                    )
                }
            }
            if (cycle < safeCycles && preset.cycleRestSeconds > 0) {
                list.add(
                    TimerStep(
                        phase = TimerPhase.CYCLE_REST,
                        durationMillis = preset.cycleRestSeconds * 1000L,
                        round = safeRounds,
                        totalRounds = safeRounds,
                        cycle = cycle,
                        totalCycles = safeCycles,
                        subtitle = "Set $cycle complete"
                    )
                )
            }
        }
        return list
    }
}
