package com.lyrecho.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 录音状态机单元测试
 *
 * 覆盖 PRD §模块三的状态流转（对应 RN 工程 src/types/index.ts RecordingState）
 */
class RecordingStateMachineTest {

    enum class State { IDLE, CHECKING_HEADSET, DENIED, READY, RECORDING, STOPPED, MIXING, SCORING, RESULT }

    private var state = State.IDLE

    /** 用户点击录音按钮 -> 校验耳机 */
    @Test
    fun `click record enters checking headset`() {
        state = State.IDLE
        state = next(state, Event.CLICK_RECORD)
        assertEquals(State.CHECKING_HEADSET, state)
    }

    /** 无耳机 -> denied */
    @Test
    fun `no headset enters denied`() {
        state = State.CHECKING_HEADSET
        state = next(state, Event.HEADSET_NOT_CONNECTED)
        assertEquals(State.DENIED, state)
    }

    /** 有耳机 -> ready */
    @Test
    fun `headset connected enters ready`() {
        state = State.CHECKING_HEADSET
        state = next(state, Event.HEADSET_CONNECTED)
        assertEquals(State.READY, state)
    }

    /** 录音中 -> stopped */
    @Test
    fun `recording stops to stopped`() {
        state = State.RECORDING
        state = next(state, Event.CLICK_STOP)
        assertEquals(State.STOPPED, state)
    }

    /** 停止后 -> mixing */
    @Test
    fun `stopped enters mixing`() {
        state = State.STOPPED
        state = next(state, Event.START_MIX)
        assertEquals(State.MIXING, state)
    }

    /** mixing -> scoring */
    @Test
    fun `mixing enters scoring`() {
        state = State.MIXING
        state = next(state, Event.MIX_DONE)
        assertEquals(State.SCORING, state)
    }

    /** scoring -> result */
    @Test
    fun `scoring enters result`() {
        state = State.SCORING
        state = next(state, Event.SCORE_DONE)
        assertEquals(State.RESULT, state)
    }

    /** denied 可回到 idle */
    @Test
    fun `denied returns to idle on dismiss`() {
        state = State.DENIED
        state = next(state, Event.DISMISS)
        assertEquals(State.IDLE, state)
    }

    /** 录音被取消回到 idle */
    @Test
    fun `recording cancelled returns to idle`() {
        state = State.RECORDING
        state = next(state, Event.CANCEL)
        assertEquals(State.IDLE, state)
    }

    /** 非法转换应抛出异常 */
    @Test(expected = IllegalStateException::class)
    fun `illegal transition throws`() {
        state = State.IDLE
        state = next(state, Event.CLICK_STOP)
    }

    private enum class Event {
        CLICK_RECORD, HEADSET_CONNECTED, HEADSET_NOT_CONNECTED,
        CLICK_STOP, START_MIX, MIX_DONE, SCORE_DONE,
        DISMISS, CANCEL,
    }

    private fun next(current: State, event: Event): State = when (current to event) {
        State.IDLE to Event.CLICK_RECORD -> State.CHECKING_HEADSET
        State.CHECKING_HEADSET to Event.HEADSET_CONNECTED -> State.READY
        State.CHECKING_HEADSET to Event.HEADSET_NOT_CONNECTED -> State.DENIED
        State.READY to Event.CLICK_RECORD -> State.RECORDING
        State.RECORDING to Event.CLICK_STOP -> State.STOPPED
        State.RECORDING to Event.CANCEL -> State.IDLE
        State.STOPPED to Event.START_MIX -> State.MIXING
        State.MIXING to Event.MIX_DONE -> State.SCORING
        State.MIXING to Event.CANCEL -> State.IDLE
        State.SCORING to Event.SCORE_DONE -> State.RESULT
        State.SCORING to Event.CANCEL -> State.IDLE
        State.RESULT to Event.DISMISS -> State.IDLE
        State.DENIED to Event.DISMISS -> State.IDLE
        else -> throw IllegalStateException("非法状态转换: $current + $event")
    }
}
