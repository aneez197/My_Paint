package com.aneez.SketchStudio.core.drawingengine

import com.aneez.SketchStudio.core.drawingengine.model.Point
import com.aneez.SketchStudio.core.drawingengine.snapping.SnappingEngine
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for coordinate and angle snapping algorithms.
 */
class SnappingEngineTest {

    @Test
    fun testSnapPointEnabled() {
        val point = Point(12f, 38f)
        val snapped = SnappingEngine.snapPoint(point, gridSize = 20f, isEnabled = true)
        
        // 12 is closer to 20 than 0 -> snaps to 20
        assertEquals(20f, snapped.x)
        // 38 is closer to 40 than 20 -> snaps to 40
        assertEquals(40f, snapped.y)
    }

    @Test
    fun testSnapPointDisabled() {
        val point = Point(12f, 38f)
        val snapped = SnappingEngine.snapPoint(point, gridSize = 20f, isEnabled = false)
        
        assertEquals(12f, snapped.x)
        assertEquals(38f, snapped.y)
    }

    @Test
    fun testSnapRotation() {
        val rotation = 42f
        
        // Snaps to nearest 15 degrees (30, 45, 60, etc.) -> 42 snaps to 45
        val snapped = SnappingEngine.snapRotation(rotation, snapIntervalDegrees = 15f, isEnabled = true)
        assertEquals(45f, snapped)
        
        val snappedDisabled = SnappingEngine.snapRotation(rotation, snapIntervalDegrees = 15f, isEnabled = false)
        assertEquals(42f, snappedDisabled)
    }
}
