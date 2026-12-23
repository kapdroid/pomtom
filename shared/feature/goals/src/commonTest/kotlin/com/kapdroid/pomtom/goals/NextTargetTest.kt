package com.kapdroid.pomtom.goals

import com.kapdroid.pomtom.goals.presentation.nextTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class NextTargetTest {
    private fun walk(from: Int, up: Boolean, steps: Int) = generateSequence(from) { nextTarget(it, up) }.take(steps + 1).toList()

    @Test fun `every small goal can be reached`() {
        assertEquals(listOf(25, 20, 15, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 1), walk(25, up = false, steps = 13))
        assertEquals(listOf(8, 9, 10, 15, 20), walk(8, up = true, steps = 4))
    }

    @Test fun `an odd target never jumps below ten`() = assertEquals(listOf(12, 10, 9), walk(12, up = false, steps = 2))
}
