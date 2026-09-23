package com.primeacis.citycolor.game

/**
 * A 2D point in the map's own coordinate space (a `[0, CityMapGenerator.SIZE]`
 * square) — not a Compose `Offset`, so this whole `game` package stays plain
 * Kotlin/JVM-testable with no Android dependency. `ui/GameScreen.kt` maps
 * these into actual pixel `Offset`s when drawing.
 */
data class Point(val x: Float, val y: Float)

/** One city district: its filled outline (a convex polygon, CCW or CW — draw order only) and its centroid. */
data class Region(
    val id: Int,
    val polygon: List<Point>,
    val centroid: Point
)

/** A generated city map: every district plus which other districts it shares a border with. */
data class CityMap(
    val regions: List<Region>,
    val adjacency: Map<Int, Set<Int>>
)
