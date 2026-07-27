package com.fretpro.training

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VoicingTrainingStoreTest {
    @Test
    fun voicingRoundTripsThroughStorageFormat() {
        val voicing = listOf<Int?>(null, 6, 5, 3, 3, 3)

        assertEquals(voicing, decodeVoicing(encodeVoicing(voicing)))
    }

    @Test
    fun malformedStoredVoicingsAreIgnored() {
        assertNull(decodeVoicing("x,3,2"))
        assertNull(decodeVoicing("x,3,nope,0,1,0"))
        assertNull(decodeVoicing("x,3,-1,0,1,0"))
    }
}
