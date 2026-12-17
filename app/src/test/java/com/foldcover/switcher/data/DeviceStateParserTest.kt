package com.foldcover.switcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceStateParserTest {

    @Test
    fun parseSamsungFoldPrintStates() {
        val sample = """
            Supported states: [
              DeviceState{identifier=0, name='CLOSE', app_accessible=true},
              DeviceState{identifier=1, name='TENT', app_accessible=true},
              DeviceState{identifier=2, name='HALF_FOLDED', app_accessible=true},
              DeviceState{identifier=3, name='OPEN', app_accessible=true},
              DeviceState{identifier=4, name='REAR_DISPLAY', app_accessible=true}
            ]
        """.trimIndent()

        val states = DeviceStateParser.parseSupportedStates(sample)
        assertEquals(5, states.size)
        assertEquals(0, states[0].id)
        assertEquals("CLOSE", states[0].name)
        assertEquals(StateCategory.COVER_CLOSED, states[0].category)
        assertTrue(states[0].isRecommendedCover)
        assertEquals(StateCategory.REAR_OR_TENT, states[1].category)
        assertEquals(StateCategory.REAR_OR_TENT, states[4].category)
    }

    @Test
    fun parseVivoFoldPrintStates() {
        val sample = """
            Supported states: [
              DeviceState{identifier=0, name='CLOSED'},
              DeviceState{identifier=1, name='HALF_OPENED'},
              DeviceState{identifier=2, name='OPENED'},
              DeviceState{identifier=3, name='REAR_DISPLAY_STATE'}
            ]
        """.trimIndent()

        val states = DeviceStateParser.parseSupportedStates(sample)
        assertEquals(4, states.size)
        assertEquals(0, DeviceStateParser.pickRecommendedCoverStateId(states))
        assertEquals(StateCategory.REAR_OR_TENT, states[3].category)
    }

    @Test
    fun parseCurrentStateOverridden() {
        val sample = """
            Base state: DeviceState{identifier=3, name='OPEN'}
            Committed state: DeviceState{identifier=0, name='CLOSE'}
        """.trimIndent()

        val current = DeviceStateParser.parseCurrentState(sample)
        assertEquals(3, current.baseStateId)
        assertEquals(0, current.committedStateId)
        assertTrue(current.isOverridden)
    }

    @Test
    fun parseCurrentStateNormal() {
        val sample = """
            Base state: DeviceState{identifier=3, name='OPEN'}
            Committed state: DeviceState{identifier=3, name='OPEN'}
        """.trimIndent()

        val current = DeviceStateParser.parseCurrentState(sample)
        assertEquals(3, current.baseStateId)
        assertEquals(3, current.committedStateId)
        assertFalse(current.isOverridden)
    }
}
