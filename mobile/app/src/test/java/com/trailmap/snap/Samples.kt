package com.trailmap.snap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.trailmap.data.ElevPoint
import com.trailmap.data.Amenity
import com.trailmap.data.AmenityKind
import com.trailmap.data.ElevationProfile
import com.trailmap.data.GeoPoint
import com.trailmap.data.Ride
import com.trailmap.data.RideTrail
import com.trailmap.data.SurfaceType
import com.trailmap.data.Trail
import com.trailmap.data.UseType
import com.trailmap.data.Geo
import com.trailmap.data.MyVitalsOffer
import com.trailmap.data.PersonalPace
import com.trailmap.data.RecordedTrack
import com.trailmap.data.RideMatchTest
import com.trailmap.data.TrackIndex
import com.trailmap.data.TrailStatus
import com.trailmap.data.TrailVisits
import com.trailmap.ui.ColorBy
import com.trailmap.ui.MapMode
import com.trailmap.ui.MyVitalsUi
import com.trailmap.ui.TrailsUiState
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sample Kansas City state for UI snapshots. Names are real KC trails; the geometry, lengths
 * and elevations are made up — these images review layout, not data.
 */
object Samples {
    private val KC = GeoPoint(39.0997, -94.5786)

    /** A wiggly polyline heading off from [start] at [bearingDeg] for [km]. */
    private fun wiggle(start: GeoPoint, bearingDeg: Double, km: Double, seed: Int): List<GeoPoint> {
        val steps = 40
        val b = Math.toRadians(bearingDeg)
        return (0..steps).map { i ->
            val t = i / steps.toDouble()
            val d = km * t
            val side = 0.35 * sin(t * 6.0 + seed) * (km / 6.0)
            val dx = d * sin(b) + side * cos(b)
            val dy = d * cos(b) - side * sin(b)
            GeoPoint(start.lat + dy / 111.0, start.lon + dx / (111.0 * cos(Math.toRadians(start.lat))))
        }
    }

    private fun trail(
        id: String, name: String, surface: SurfaceType, uses: Set<UseType>,
        dLat: Double, dLon: Double, bearing: Double, km: Double, seed: Int,
        mtb: Int? = null, park: String? = null,
        mix: Map<SurfaceType, Double> = mapOf(surface to 1.0),
        horse: Boolean = false,
        operator: String? = null, website: String? = null,
    ): Trail {
        val start = GeoPoint(KC.lat + dLat, KC.lon + dLon)
        val path = wiggle(start, bearing, km, seed)
        val dist = Math.hypot(dLat * 111.0, dLon * 86.0) * 1000.0
        return Trail(
            id = id, name = name, surface = surface, surfaceMix = mix, uses = uses,
            lengthMeters = Geo.lengthMeters(path),
            distanceMeters = dist, paths = listOf(path), center = path[path.size / 2],
            mtbScale = mtb, level = com.trailmap.data.DifficultyTier.fromScale(mtb), parkName = park, horseTrailPaths = listOf(horse), horseTrail = horse,
            operator = operator, website = website,
        )
    }

    private val both = setOf(UseType.WALK, UseType.BIKE)
    private val walk = setOf(UseType.WALK)

    val trails: List<Trail> = listOf(
        trail("name_trolley_track_trail", "Trolley Track Trail", SurfaceType.GRAVEL, both, -0.03, 0.005, 175.0, 9.0, 1,
            mix = mapOf(SurfaceType.GRAVEL to 0.8, SurfaceType.PAVED to 0.2),
            operator = "Kansas City Parks & Recreation", website = "https://example.org/trolley-track"),
        trail("name_brush_creek_trail", "Brush Creek Trail", SurfaceType.PAVED, both, -0.035, -0.02, 95.0, 6.0, 2),
        trail("name_line_creek_trail", "Line Creek Trail", SurfaceType.PAVED, both, 0.09, -0.04, 20.0, 11.0, 3),
        trail("name_indian_creek_trail", "Indian Creek Trail", SurfaceType.PAVED, both, -0.14, -0.06, 80.0, 14.0, 4,
            mix = mapOf(SurfaceType.PAVED to 0.95, SurfaceType.GRAVEL to 0.05)),
        trail("name_blue_river_trail", "Blue River Parkway Trail", SurfaceType.DIRT, both, -0.12, 0.07, 160.0, 7.0, 5, mtb = 2, park = "Blue River Parkway"),
        trail("name_rocky_ridge", "Rocky Ridge", SurfaceType.DIRT, both, -0.07, 0.09, 40.0, 3.0, 6, mtb = 3, park = "Swope Park"),
        trail("name_swope_park_gnome_trail", "Gnome Trail", SurfaceType.DIRT, both, -0.075, 0.1, 120.0, 2.2, 7, mtb = 1, park = "Swope Park"),
        trail("name_kessler_park_trail", "Kessler Park Trail", SurfaceType.DIRT, walk, 0.02, 0.01, 60.0, 2.5, 8, mtb = 0, park = "Kessler Park"),
        trail("name_little_blue_trace", "Little Blue Trace", SurfaceType.GRAVEL, both, -0.02, 0.2, 5.0, 12.0, 9),
        trail("name_town_of_kansas_bridge", "Town of Kansas Bridge Walk", SurfaceType.PAVED, walk, 0.008, -0.004, 30.0, 0.6, 10),
        trail("name_longview_equestrian_trail", "Longview Equestrian Trail", SurfaceType.DIRT, setOf(UseType.WALK, UseType.HORSE),
            0.05, 0.12, 140.0, 8.0, 11, horse = true),
    )

    val profile: ElevationProfile = run {
        val pts = (0..60).map { i ->
            val d = i * trails[0].lengthMeters / 60.0
            val path = trails[0].paths[0]
            ElevPoint(d, 270.0 + 18 * sin(i / 7.0) + 9 * sin(i / 2.3) + i * 0.35, path[i * (path.size - 1) / 60])
        }
        ElevationProfile(pts, ascentMeters = 64.0, descentMeters = 43.0, minMeters = pts.minOf { it.elevationMeters }, maxMeters = pts.maxOf { it.elevationMeters })
    }

    private fun rt(t: Trail) = RideTrail(t.id, t.name, t.lengthMeters, t.surface.name, t.mtbScale, level = t.level?.name)

    val rides = listOf(
        Ride("r1", "Sunday loop", listOf(rt(trails[0]), rt(trails[1]), rt(trails[9]))),
        Ride("r2", "Swope after work", listOf(rt(trails[5]), rt(trails[6]))),
        Ride("r3", "Long gravel day", listOf(rt(trails[8]), rt(trails[0]), rt(trails[3]))),
    )

    /** Made-up amenities along the Trolley Track Trail (and one far from any trail). */
    val amenities: List<Amenity> = trails[0].paths[0].let { p ->
        listOf(
            Amenity("node_1", AmenityKind.TRAILHEAD, p[2], name = "Brookside Trailhead"),
            Amenity("way_2", AmenityKind.PARKING, p[3], fee = "no"),
            Amenity("way_3", AmenityKind.PARKING, p[p.size / 2], fee = "no"),
            Amenity("node_4", AmenityKind.WATER, p[4]),
            Amenity("node_5", AmenityKind.REPAIR, p[p.size / 2], operator = "BikeWalkKC"),
            Amenity("node_6", AmenityKind.TOILETS, p[p.size - 3], hours = "Apr-Oct 06:00-22:00",
                operator = "Kansas City Parks & Recreation", website = "https://example.org/restrooms", fee = "no"),
            Amenity("node_7", AmenityKind.SHELTER, GeoPoint(KC.lat + 0.4, KC.lon + 0.4)),
        )
    }

    val ui = TrailsUiState(
        trails = trails,
        trailsVersion = 1,
        radiusMeters = (10 * 1609.344).toInt(),
        savedIds = setOf("name_trolley_track_trail", "name_rocky_ridge"),
        rides = rides,
        loadedCenter = KC,
        loadedRadiusMeters = 16000,
        amenities = amenities,
        amenitiesVersion = 1,
        // Not connected, and known not to be: the myvitals screen shows its form.
        myVitals = MyVitalsUi(settingsLoaded = true),
    )

    val uiMtb = ui.copy(
        mode = MapMode.MTB,
        colorBy = ColorBy.DIFFICULTY,
        radiusMeters = (25 * 1609.344).toInt(),
        trails = trails.filter { it.level != null },
        trailsVersion = 2,
    )

    // --- Your activity (myvitals) --------------------------------------------------------
    // Made-up recordings laid along the sample trails, a few metres off their lines as a GPS
    // track would be, so the real matcher finds them. No real track is in here.

    private val now = System.currentTimeMillis()

    /**
     * The recordings' clock, pinned to 2026-11-05 15:40 UTC so the dates and times on the
     * Recorded tab and the activity screen render the same on every record. They came from
     * the wall clock, so recorded_ride.png changed on every run. Sync and condition times keep
     * [now], since the screens measure those against the real clock as they render.
     */
    private const val RECORDED_AT = 1793893200000L
    private const val DAY = 24 * 3600 * 1000L

    /** [path] nudged [metres] north, as a recorded track runs beside the mapped line. */
    private fun beside(path: List<GeoPoint>, metres: Double = 6.0) = path.map { GeoPoint(it.lat + metres / 111_132.0, it.lon) }

    private fun rec(id: String, type: String, name: String?, daysAgo: Double, miles: Double, minutes: Int, vararg legs: List<GeoPoint>) =
        RecordedTrack(
            id, type, name, RECORDED_AT - (daysAgo * DAY).toLong(), minutes * 60, miles * 1609.344,
            RideMatchTest.encode(legs.flatMap { beside(it) }),
        )

    val recorded: List<RecordedTrack> = listOf(
        rec("strava:1", "ebikeride", "Evening Ride", 2.2, 14.2, 98, trails[0].paths[0], trails[1].paths[0]),
        rec("strava:2", "ebikeride", "Indian Creek out and back", 12.0, 11.8, 81, trails[3].paths[0].take(24)),
        rec("fitbit:3", "mountain_biking", "Swope after work", 19.0, 6.1, 67, trails[5].paths[0], trails[6].paths[0]),
        rec("garmin:4", "walking", null, 31.0, 1.1, 24, trails[9].paths[0]),
        rec("garmin:5", "cycling", "Indian Creek", 400.0, 17.9, 131, trails[3].paths[0]),
        rec("garmin:6", "cycling", "Brush Creek spin", 430.0, 8.2, 58, trails[1].paths[0]),
    )

    private val index = TrackIndex(recorded)
    val visits: Map<String, TrailVisits> = trails.mapNotNull { t -> index.visits(t)?.let { t.id to it } }.toMap()

    val conditions = listOf(
        TrailStatus(
            1, "Swope Park", trails[5].paths[0][0].lat - 0.002, trails[5].paths[0][0].lon - 0.002, "closed", "Rain.",
            updatedAt = now - 26 * 3600 * 1000L, checkedAt = now - 4 * 60 * 1000L, url = "https://rainoutline.com/",
        ),
        TrailStatus(
            2, "Blue River Park", trails[4].paths[0][0].lat, trails[4].paths[0][0].lon - 0.003, "delayed", "Few wet spots in the back.",
            updatedAt = now - 3 * 3600 * 1000L, checkedAt = now - 4 * 60 * 1000L,
        ),
        TrailStatus(
            3, "Kessler Park", trails[7].paths[0][0].lat + 0.002, trails[7].paths[0][0].lon, "open", null,
            updatedAt = now - 50 * 3600 * 1000L, checkedAt = now - 4 * 60 * 1000L,
        ),
    )

    private val youFields = { base: TrailsUiState ->
        base.copy(
            myVitals = MyVitalsUi(
                settingsLoaded = true, connected = true, url = "http://myvitals.local:8000",
                lastSync = now - 5 * 60 * 1000L, lastConditionsSync = now - 4 * 60 * 1000L,
            ),
            recorded = recorded,
            visits = visits.filterKeys { id -> base.trails.any { it.id == id } },
            visitsVersion = 1,
            conditions = conditions,
            pace = PersonalPace.from(recorded, RECORDED_AT),
        )
    }

    /** [ui] with myvitals connected. */
    val uiYou: TrailsUiState = youFields(ui)
    val uiMtbYou: TrailsUiState = youFields(uiMtb)

    /** What the myvitals app's "Send to trailmap" hands over: the dashboard's address, a made-up key. */
    val myVitalsOffer = MyVitalsOffer("http://myvitals.local:8080", "not-a-real-access-key-0000", id = 1)

    /** ...and the same connection [uiYou] already uses. */
    val myVitalsOfferSame = MyVitalsOffer("http://myvitals.local:8000/", "not-a-real-access-key-0000", id = 2)

    val diagLines = listOf(
        "21:31:07.412  map      drew 142 trails, 612 KB in 88 ms",
        "21:31:07.301  load     done in 3412 ms, 142 trails in a 16000 m circle, 302 shown across 3 areas",
        "21:31:07.290  http     maps.mail.ru OK 1441 KB in 3180 ms",
        "21:31:04.102  http     overpass-api.de failed: IOException 504 Gateway Timeout",
        "21:31:03.880  load     start r=16000 force=false mode=ALL",
        "21:30:51.009  cache    all memory hit, covers 16000 m (asked 8046)",
        "21:30:50.700  load     start r=8046 force=false mode=ALL",
        "21:30:49.221  app      activity created (restored=false)",
    )
}

/**
 * Stand-in for the MapLibre view, which can't render off-device: a pale basemap with a few
 * grey roads and the sample trails drawn in their surface colors (horse trails in purple).
 */
@Composable
fun FauxMap(
    trails: List<Trail>,
    dark: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize(),
    ridden: List<List<GeoPoint>> = emptyList(),
    /** A recorded activity drawn on its own, as "Show on map" does. */
    tracks: List<List<GeoPoint>> = emptyList(),
    heads: List<TrailStatus> = emptyList(),
) {
    val bg = if (dark) Color(0xFF1D2124) else Color(0xFFF1EEE6)
    val road = if (dark) Color(0xFF3A4046) else Color(0xFFFFFFFF)
    val park = if (dark) Color(0xFF203326) else Color(0xFFD4E8C8)
    val water = if (dark) Color(0xFF16283A) else Color(0xFFAAD3DF)
    Canvas(modifier) {
        drawRect(bg)
        drawCircle(park, radius = size.width * 0.16f, center = Offset(size.width * 0.72f, size.height * 0.62f))
        drawCircle(park, radius = size.width * 0.09f, center = Offset(size.width * 0.3f, size.height * 0.35f))
        val river = Path().apply {
            moveTo(0f, size.height * 0.28f)
            cubicTo(size.width * 0.3f, size.height * 0.22f, size.width * 0.5f, size.height * 0.36f, size.width, size.height * 0.3f)
        }
        drawPath(river, water, style = Stroke(width = 28f))
        for (i in 1..7) {
            val y = size.height * i / 8f
            drawLine(road, Offset(0f, y), Offset(size.width, y + 40f), strokeWidth = 6f)
            val x = size.width * i / 8f
            drawLine(road, Offset(x, 0f), Offset(x - 30f, size.height), strokeWidth = 6f)
        }
        val lats = trails.flatMap { t -> t.paths.flatten().map { it.lat } }
        val lons = trails.flatMap { t -> t.paths.flatten().map { it.lon } }
        if (lats.isEmpty()) return@Canvas
        val (s, n) = lats.min() to lats.max()
        val (w, e) = lons.min() to lons.max()
        fun pt(p: GeoPoint) = Offset(
            (0.08f + 0.84f * ((p.lon - w) / (e - w)).toFloat()) * size.width,
            (0.12f + 0.76f * (1 - ((p.lat - s) / (n - s)).toFloat())) * size.height,
        )
        val you = Color(if (dark) 0xFF82B1FF else 0xFF2962FF)
        fun line(path: List<GeoPoint>) = Path().apply {
            moveTo(pt(path[0]).x, pt(path[0]).y)
            path.drop(1).forEach { lineTo(pt(it).x, pt(it).y) }
        }
        // As the real map: ridden stretches glow under the trail lines.
        for (path in ridden) if (path.size >= 2) {
            drawPath(line(path), you.copy(alpha = if (dark) 0.5f else 0.42f), style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        for (t in trails) for ((i, path) in t.paths.withIndex()) {
            val p = Path().apply {
                moveTo(pt(path[0]).x, pt(path[0]).y)
                path.drop(1).forEach { lineTo(pt(it).x, pt(it).y) }
            }
            // As the real map in ALL mode: sections open to horses in purple.
            val color = if (t.horseTrailPaths.getOrElse(i) { false }) Color(if (dark) 0xFFCE93D8 else 0xFF7B1FA2) else surfaceLine(t.surface, dark)
            drawPath(p, Color(0x55000000), style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, color, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // A recorded activity shown on its own: bold, over the trails it used.
        for (path in tracks) if (path.size >= 2) {
            drawPath(line(path), if (dark) Color(0xFF101418) else Color.White, style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(line(path), you, style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        for (h in heads) {
            val at = h.point ?: continue
            val c = when (h.condition) {
                com.trailmap.data.TrailCondition.OPEN -> Color(0xFF2E7D32)
                com.trailmap.data.TrailCondition.DELAYED -> Color(0xFF8D5A00)
                com.trailmap.data.TrailCondition.CLOSED -> Color(0xFFC62828)
                com.trailmap.data.TrailCondition.UNKNOWN -> Color(0xFF616161)
            }
            drawCircle(if (dark) Color(0xFF101418) else Color.White, 22f, pt(at))
            drawCircle(c, 17f, pt(at))
        }
    }
}

private fun surfaceLine(s: SurfaceType, dark: Boolean) = when (s) {
    SurfaceType.PAVED -> Color(if (dark) 0xFF4CC57F else 0xFF2E7D4F)
    SurfaceType.GRAVEL -> Color(if (dark) 0xFFF2C744 else 0xFFDAA520)
    SurfaceType.DIRT -> Color(if (dark) 0xFFCC7A4D else 0xFFA0522D)
    SurfaceType.UNKNOWN -> Color(0xFF7A7A7A)
}
