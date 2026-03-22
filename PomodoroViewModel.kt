package com.focusapp.timer

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimerState {
    STOPPED, RUNNING, PAUSED
}

enum class SessionType {
    FOCUS, SHORT_BREAK, LONG_BREAK
}

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val focusDurationMs = 25 * 60 * 1000L // 25 minutes
    private val shortBreakDurationMs = 5 * 60 * 1000L // 5 minutes
    
    // User Preferences Repository for gamification persistence
    private val repository = UserPreferencesRepository(application)
    
    // Extracted directly from DataStore flow into StateFlow for compose
    val studyStreak: StateFlow<Int> = repository.studyStreak.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val productivityScore: StateFlow<Int> = repository.productivityScore.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private val _timerState = MutableStateFlow(TimerState.STOPPED)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _sessionType = MutableStateFlow(SessionType.FOCUS)
    val sessionType: StateFlow<SessionType> = _sessionType.asStateFlow()

    // Expose the Service's state
    val timeLeftMs: StateFlow<Long> = TimerService.timeLeftMs

    init {
        // Observers of the TimerService
        viewModelScope.launch {
            TimerService.isRunning.collect { isRunning ->
                if (isRunning) {
                    _timerState.value = TimerState.RUNNING
                } else if (_timerState.value == TimerState.RUNNING) {
                    _timerState.value = TimerState.PAUSED
                }
            }
        }

        viewModelScope.launch {
            TimerService.timeLeftMs.collect { time ->
                if (time <= 0L && _timerState.value == TimerState.RUNNING) {
                    handleSessionComplete()
                    _timerState.value = TimerState.STOPPED
                }
            }
        }
    }

    fun toggleTimer(context: Context) {
        val intent = Intent(context, TimerService::class.java)
        when (_timerState.value) {
            TimerState.RUNNING -> {
                intent.action = TimerService.ACTION_PAUSE
                context.startService(intent)
            }
            TimerState.PAUSED, TimerState.STOPPED -> {
                intent.action = TimerService.ACTION_START
                context.startService(intent)
            }
        }
    }

    fun stopTimer(context: Context) {
        val intent = Intent(context, TimerService::class.java)
        intent.action = TimerService.ACTION_STOP
        context.startService(intent)
        
        _timerState.value = TimerState.STOPPED
        resetTime()
    }

    private fun handleSessionComplete() {
        if (_sessionType.value == SessionType.FOCUS) {
            // Focus completed! Increase persistent stats.
            viewModelScope.launch {
                repository.incrementStreak()
                repository.addScore(50)
                repository.addFocusTime((focusDurationMs / 60000).toInt())
            }
            
            // Switch to short break
            _sessionType.value = SessionType.SHORT_BREAK
        } else {
            // Break completed! Back to focus
            _sessionType.value = SessionType.FOCUS
        }
        resetTime()
    }

    private fun resetTime() {
        val duration = if (_sessionType.value == SessionType.FOCUS) focusDurationMs else shortBreakDurationMs
        TimerService.setTime(duration)
    }

    // Helper to format the time on the UI
    fun formatTime(timeMs: Long): String {
        val totalSeconds = timeMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}
