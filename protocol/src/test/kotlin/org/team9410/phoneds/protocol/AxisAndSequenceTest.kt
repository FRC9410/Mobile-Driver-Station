package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.math.abs

class AxisAndSequenceTest {
    @Test
    fun axisBytes() {
        assertEquals((-128).toByte(), Axis.toByte(-1f))
        assertEquals((-64).toByte(), Axis.toByte(-0.5f))
        assertEquals(0.toByte(), Axis.toByte(0f))
        assertEquals(64.toByte(), Axis.toByte(0.5f))
        assertEquals(127.toByte(), Axis.toByte(1f))
    }

    @Test
    fun axisClampsOutOfRange() {
        assertEquals(127.toByte(), Axis.toByte(2f))
        assertEquals((-128).toByte(), Axis.toByte(-5f))
        assertEquals(127.toByte(), Axis.toByte(Float.POSITIVE_INFINITY))
        assertEquals((-128).toByte(), Axis.toByte(Float.NEGATIVE_INFINITY))
        assertEquals(0.toByte(), Axis.toByte(Float.NaN))
    }

    @Test
    fun fullScaleReadsBackExactly() {
        assertEquals(1f, Axis.fromByte(Axis.toByte(1f)))
        assertEquals(-1f, Axis.fromByte(Axis.toByte(-1f)))
        assertEquals(0f, Axis.fromByte(Axis.toByte(0f)))
    }

    @Test
    fun roundTripErrorUnderOneStep() {
        var v = -1f
        while (v <= 1f) {
            val back = Axis.fromByte(Axis.toByte(v))
            assert(abs(back - v) <= 1f / 127f) { "v=$v back=$back" }
            v += 0.001f
        }
    }

    @Test
    fun smallValuesKeepTheirSign() {
        assert(Axis.toByte(0.01f) >= 0)
        assert(Axis.toByte(-0.01f) <= 0)
    }

    @Test
    fun sequenceCountsUp() {
        val s = SequenceCounter()
        assertEquals(listOf(0, 1, 2), List(3) { s.next() })
    }

    @Test
    fun sequenceWraps() {
        val s = SequenceCounter(65534)
        assertEquals(listOf(65534, 65535, 0, 1), List(4) { s.next() })
    }
}
