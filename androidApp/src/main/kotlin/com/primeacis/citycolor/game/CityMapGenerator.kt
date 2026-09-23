package com.primeacis.citycolor.game

import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Builds the map-region visual (§1 of PLAN.md): irregular, non-overlapping
 * districts tiling a square, where two districts touch iff they share a
 * border — exactly a planar graph (district = node, shared border = edge)
 * dressed up as a city map instead of dots and lines.
 *
 * Approach: a Voronoi diagram computed by intersecting half-planes (no
 * Fortune's-algorithm sweep needed — our region counts are small, so the
 * O(n^2) pairwise clip is fast), seeded from a jittered grid so sites are
 * spread out and districts come out reasonably blob-shaped rather than
 * needle-thin slivers, then a couple of Lloyd-relaxation passes (recompute
 * from each cell's own centroid) to round the shapes out further.
 *
 * Everything here is deterministic from `(regionCount, seed)` — a [Level]
 * only needs to store those two numbers, not the geometry itself, and
 * replaying the same level always reproduces byte-identical districts.
 */
object CityMapGenerator {

    /** Side length of the square map coordinate space; `ui/GameScreen.kt` scales this to actual pixels. */
    const val SIZE = 1000f

    private const val EPS = 1e-4f

    /** Two vertices closer than this (in map units, on a [SIZE]-wide map) are treated as the same point. */
    private const val VERTEX_MERGE_DIST_SQ = 4f // (2 units)^2

    fun generate(regionCount: Int, seed: Long, relaxationIterations: Int = 2): CityMap {
        require(regionCount >= 1) { "regionCount must be at least 1" }
        val random = Random(seed)
        var sites = jitteredGridSeeds(regionCount, random)
        var map = computeVoronoi(sites)
        repeat(relaxationIterations) {
            sites = map.regions.map { it.centroid }
            map = computeVoronoi(sites)
        }
        return map
    }

    private fun jitteredGridSeeds(count: Int, random: Random): List<Point> {
        val cols = ceil(sqrt(count.toDouble())).toInt().coerceAtLeast(1)
        val rows = ceil(count.toDouble() / cols).toInt().coerceAtLeast(1)
        val cellW = SIZE / cols
        val cellH = SIZE / rows
        val cells = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until rows) for (c in 0 until cols) cells.add(r to c)
        cells.shuffle(random)
        return cells.take(count).map { (r, c) ->
            val jx = cellW * 0.15f + random.nextFloat() * cellW * 0.7f
            val jy = cellH * 0.15f + random.nextFloat() * cellH * 0.7f
            Point(c * cellW + jx, r * cellH + jy)
        }
    }

    private fun computeVoronoi(sites: List<Point>): CityMap {
        val boundary = listOf(
            Point(0f, 0f), Point(SIZE, 0f), Point(SIZE, SIZE), Point(0f, SIZE)
        )
        val polygons = sites.indices.map { i ->
            var poly = boundary
            for (j in sites.indices) {
                if (j == i) continue
                poly = clipHalfPlane(poly, sites[i], sites[j])
                if (poly.isEmpty()) break
            }
            cleanupPolygon(poly)
        }
        val adjacency = adjacencyFromSharedEdges(polygons)
        val regions = polygons.mapIndexed { i, poly -> Region(id = i, polygon = poly, centroid = centroidOf(poly)) }
        return CityMap(regions, adjacency)
    }

    /** Sutherland-Hodgman clip of [poly] to the half-plane "closer to [siteI] than to [siteJ]". */
    private fun clipHalfPlane(poly: List<Point>, siteI: Point, siteJ: Point): List<Point> {
        if (poly.isEmpty()) return poly
        val n = poly.size
        val out = mutableListOf<Point>()
        for (idx in 0 until n) {
            val a = poly[idx]
            val b = poly[(idx + 1) % n]
            val aIn = distSq(a, siteI) <= distSq(a, siteJ) + EPS
            val bIn = distSq(b, siteI) <= distSq(b, siteJ) + EPS
            if (aIn) out.add(a)
            if (aIn != bIn) out.add(intersectBisector(a, b, siteI, siteJ))
        }
        return out
    }

    /** Point on segment a→b where distance to [siteI] equals distance to [siteJ] (the perpendicular bisector). */
    private fun intersectBisector(a: Point, b: Point, siteI: Point, siteJ: Point): Point {
        fun f(p: Point) = distSq(p, siteI) - distSq(p, siteJ)
        val fa = f(a)
        val fb = f(b)
        val t = if (kotlin.math.abs(fb - fa) < 1e-9f) 0f else (fa / (fa - fb)).coerceIn(0f, 1f)
        return Point(a.x + t * (b.x - a.x), a.y + t * (b.y - a.y))
    }

    /** Drops consecutive near-duplicate vertices left behind by clipping numerically close to a corner/edge. */
    private fun cleanupPolygon(poly: List<Point>): List<Point> {
        if (poly.size < 3) return poly
        val out = mutableListOf<Point>()
        for (p in poly) {
            if (out.isEmpty() || distSq(out.last(), p) > 1e-3f) out.add(p)
        }
        if (out.size > 1 && distSq(out.first(), out.last()) <= 1e-3f) out.removeAt(out.lastIndex)
        return out
    }

    /**
     * Two districts are adjacent iff their final polygons share an edge —
     * i.e. an edge in polygon i has (near-)identical endpoints, in either
     * order, to an edge in polygon j. Since both polygons are each clipped
     * against the *full* set of other sites, a real shared Voronoi border
     * is reproduced identically (up to float rounding) from both sides, so
     * this endpoint match is a reliable way to detect adjacency without
     * having to track clip-plane ownership during clipping itself.
     */
    private fun adjacencyFromSharedEdges(polygons: List<List<Point>>): Map<Int, Set<Int>> {
        val adjacency = polygons.indices.associateWith { mutableSetOf<Int>() }
        for (i in polygons.indices) {
            val pi = polygons[i]
            if (pi.size < 2) continue
            for (j in i + 1 until polygons.size) {
                val pj = polygons[j]
                if (pj.size < 2) continue
                if (sharesEdge(pi, pj)) {
                    adjacency.getValue(i).add(j)
                    adjacency.getValue(j).add(i)
                }
            }
        }
        return adjacency.mapValues { it.value.toSet() }
    }

    private fun sharesEdge(pi: List<Point>, pj: List<Point>): Boolean {
        for (a in pi.indices) {
            val a1 = pi[a]
            val a2 = pi[(a + 1) % pi.size]
            for (b in pj.indices) {
                val b1 = pj[b]
                val b2 = pj[(b + 1) % pj.size]
                val matchesForward = distSq(a1, b1) <= VERTEX_MERGE_DIST_SQ && distSq(a2, b2) <= VERTEX_MERGE_DIST_SQ
                val matchesReversed = distSq(a1, b2) <= VERTEX_MERGE_DIST_SQ && distSq(a2, b1) <= VERTEX_MERGE_DIST_SQ
                if (matchesForward || matchesReversed) return true
            }
        }
        return false
    }

    private fun centroidOf(poly: List<Point>): Point {
        if (poly.isEmpty()) return Point(SIZE / 2f, SIZE / 2f)
        var cx = 0f
        var cy = 0f
        for (p in poly) {
            cx += p.x
            cy += p.y
        }
        return Point(cx / poly.size, cy / poly.size)
    }

    private fun distSq(p: Point, q: Point): Float {
        val dx = p.x - q.x
        val dy = p.y - q.y
        return dx * dx + dy * dy
    }
}
