package com.trailmap.ui

import com.trailmap.data.SurfaceType
import com.trailmap.data.UseType
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Filters sheet's pick-not-toggle rule ([pickChoice]), on the surface and use rows. */
class FilterPickTest {
    private val all = TrailsUiState().selectedSurfaces // paved, gravel, dirt and the untagged kind

    @Test fun aTapOnTheDefaultNarrowsToThatSurface() {
        assertEquals(setOf(SurfaceType.GRAVEL), pickChoice(all, SurfaceType.GRAVEL, all, SURFACE_CHOICES))
    }

    @Test fun aSecondTapAddsAndTappingTheLastOneRestoresEverything() {
        val gravel = pickChoice(all, SurfaceType.GRAVEL, all, SURFACE_CHOICES)
        val two = pickChoice(gravel, SurfaceType.DIRT, all, SURFACE_CHOICES)
        assertEquals(setOf(SurfaceType.GRAVEL, SurfaceType.DIRT), two)
        val one = pickChoice(two, SurfaceType.GRAVEL, all, SURFACE_CHOICES)
        assertEquals(setOf(SurfaceType.DIRT), one)
        assertEquals(all, pickChoice(one, SurfaceType.DIRT, all, SURFACE_CHOICES))
    }

    @Test fun pickingEveryShownSurfaceIsTheDefaultAgain() {
        // Gravel, Paved, Dirt one by one must land on the default set, untagged kind included:
        // otherwise the chips draw as nothing chosen while untagged trails stay hidden, and the
        // next tap takes a surface away.
        var s = all
        for (choice in listOf(SurfaceType.GRAVEL, SurfaceType.PAVED, SurfaceType.DIRT)) s = pickChoice(s, choice, all, SURFACE_CHOICES)
        assertEquals(all, s)
        assertEquals(setOf(SurfaceType.GRAVEL), pickChoice(s, SurfaceType.GRAVEL, all, SURFACE_CHOICES))
    }

    @Test fun usesPickTheSameWay() {
        val every = UseType.entries.toSet()
        val walk = pickChoice(every, UseType.WALK, every)
        assertEquals(setOf(UseType.WALK), walk)
        val walkBike = pickChoice(walk, UseType.BIKE, every)
        assertEquals(setOf(UseType.WALK, UseType.BIKE), walkBike)
        assertEquals(every, pickChoice(walkBike, UseType.HORSE, every))
    }
}
