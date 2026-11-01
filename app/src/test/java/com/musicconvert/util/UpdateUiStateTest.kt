package com.musicconvert.util

import com.musicconvert.ui.UpdateUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class UpdateUiStateTest {
    private val newer = UpdateChecker.Result.Newer("0.2.0", "更新", "公告")

    @Test fun ignoreSurvivesRecreationAndExpiresAtTwelveHours() = runBlocking {
        var saved = "" to 0L
        var clock = 1000L
        fun state() = UpdateUiState({ saved }, { version, time -> saved = version to time }, { clock }) { newer }
        val first = state()
        first.check("0.1.0")
        first.ignore()
        val restarted = state()
        clock += 12 * 60 * 60 * 1000L - 1
        restarted.check("0.1.0")
        assertNull(restarted.available)
        restarted.check("0.1.0", manual = true)
        assertEquals(newer, restarted.available)
        restarted.dismiss()
        clock++
        restarted.check("0.1.0")
        assertEquals(newer, restarted.available)
    }

    @Test fun differentBuildAndForcedUpdateBypassIgnore() = runBlocking {
        var saved = "" to 0L
        var result = newer.copy(versionCode = 10)
        val state = UpdateUiState({ saved }, { version, time -> saved = version to time }, { 1000L }) { result }
        state.check("0.1.0")
        state.ignore()
        result = newer.copy(versionCode = 11)
        state.check("0.1.0")
        assertEquals(result, state.available)
        result = newer.copy(versionCode = 10, forceUpdate = true)
        state.check("0.1.0")
        state.ignore()
        assertEquals(result, state.available)
    }

    @Test fun ignoredVersionAppearsAgainOnNextCheck() = runBlocking {
        val state = UpdateUiState { newer }
        state.check("0.1.0")
        assertEquals(newer, state.available)
        state.dismiss()
        assertNull(state.available)
        state.check("0.1.0")
        assertEquals(newer, state.available)
    }

    @Test fun automaticFailureIsQuietButManualFailureHasFeedback() = runBlocking {
        val state = UpdateUiState { UpdateChecker.Result.Failed("网络失败") }
        state.check("0.1.0")
        assertEquals("", state.status)
        assertNull(state.available)
        state.check("0.1.0", manual = true)
        assertEquals("网络失败", state.status)
        assertFalse(state.checking)
    }

    @Test fun automaticAndManualChecksDoNotRace() = runBlocking {
        val response = CompletableDeferred<UpdateChecker.Result>()
        var calls = 0
        val state = UpdateUiState { calls++; response.await() }
        val automatic = launch { state.check("0.1.0") }
        yield()
        state.check("0.1.0", manual = true)
        response.complete(newer)
        automatic.join()
        assertEquals(1, calls)
        assertEquals(newer, state.available)
    }

    @Test fun cancellationAllowsASecondCheck() = runBlocking {
        var calls = 0
        val state = UpdateUiState {
            if (++calls == 1) throw CancellationException()
            UpdateChecker.Result.Latest()
        }
        try { state.check("0.1.0") } catch (_: CancellationException) { }
        assertFalse(state.checking)
        state.check("0.1.0", manual = true)
        assertEquals("已是最新版本", state.status)
        assertNull(state.available)
    }
}
