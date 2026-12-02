package com.trailmap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trailmap.data.DifficultyTier
import com.trailmap.data.difficultyText
import com.trailmap.data.SurfaceType
import com.trailmap.data.Trail
import com.trailmap.data.TrailConditions
import com.trailmap.data.TrailStatus
import com.trailmap.data.TrailSystem
import com.trailmap.data.TrailVisits
import com.trailmap.data.UseType
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.luminance
import com.trailmap.ui.theme.StarGoldOnBand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailListScreen(
    vm: TrailsViewModel,
    onOpenTrail: (String) -> Unit,
    onShowOnMap: () -> Unit,
) {
    val ui by vm.state.collectAsStateWithLifecycle()
    TrailListContent(
        ui = ui,
        filters = FilterActions.of(vm),
        onSetShowSavedOnly = vm::setShowSavedOnly,
        onSetSort = vm::setSort,
        onToggleSaved = vm::toggleSaved,
        onOpenTrail = onOpenTrail,
        onOpenSystem = { system ->
            vm.focusOn(system.center)
            onShowOnMap()
        },
    )
}

/** Stateless body of [TrailListScreen], so it can be rendered with sample state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrailListContent(
    ui: TrailsUiState,
    filters: FilterActions,
    onSetShowSavedOnly: (Boolean) -> Unit,
    onSetSort: (TrailSort) -> Unit,
    onToggleSaved: (String) -> Unit,
    onOpenTrail: (String) -> Unit,
    onOpenSystem: (TrailSystem) -> Unit,
) {
    // The list honours the radius chip; the map deliberately draws the wider cached set.
    val trails = ui.listed

    // Same bar and sheet as the map, so the two screens filter the same way.
    var showFilters by remember { mutableStateOf(false) }
    if (showFilters) FilterSheet(ui, filters, onDismiss = { showFilters = false }, count = trails.size)

    Scaffold(
        topBar = {
            // The signboard: the screen's name and what's listed, with the search plate set
            // into the band the way a kiosk's map panel is set into its frame.
            Column(Modifier.background(MaterialTheme.colorScheme.inverseSurface)) {
                TopAppBar(
                    colors = signBand(),
                    title = {
                        Column {
                            Text("Trails", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                when {
                                    ui.loading -> "Loading…"
                                    ui.mode == MapMode.MTB ->
                                        "${ui.systems.size} systems within ${ui.radiusMiles.roundToInt()} mi"
                                    else -> "${trails.size} within ${ui.radiusMiles.roundToInt()} mi, " + when (ui.sort) {
                                        TrailSort.DISTANCE -> "nearest first"
                                        TrailSort.LENGTH -> "longest first"
                                        TrailSort.NAME -> "A to Z"
                                        TrailSort.LAST_RIDDEN -> "last ridden first"
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = onSignBandMuted(),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { onSetShowSavedOnly(!ui.showSavedOnly) }) {
                            Icon(
                                if (ui.showSavedOnly) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = if (ui.showSavedOnly) "Showing saved only" else "Show saved only",
                                tint = if (ui.showSavedOnly) {
                                    StarGoldOnBand
                                } else {
                                    MaterialTheme.colorScheme.inverseOnSurface
                                },
                            )
                        }
                    },
                )
                TrailSearchBar(
                    ui = ui,
                    filters = filters,
                    onOpenFilters = { showFilters = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {

            // A new order starts from its top. Keyed rows otherwise keep the old first row in
            // place, so the trails that just moved above it sit out of sight.
            // Only on a change: coming back to the tab restores where the list was.
            val listState = rememberLazyListState()
            var sortShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(ui.sort) }
            LaunchedEffect(ui.sort) {
                if (ui.sort != sortShown) {
                    sortShown = ui.sort
                    listState.scrollToItem(0)
                }
            }
            // MTB mode lists systems nearest first and their trails inside them (clusterTrailSystems),
            // so the sort has nothing to act on there; the chip used to show and do nothing.
            if (ui.mode != MapMode.MTB) {
                SortChip(
                    ui.sort, onSetSort, Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
                    // "Last ridden" only means something once there are rides to go by.
                    options = TrailSort.entries.filter { it != TrailSort.LAST_RIDDEN || ui.recorded.isNotEmpty() },
                )
            }

            when {
                ui.loading && trails.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator()
                }
                trails.isEmpty() -> EmptyTrails(
                    ui = ui,
                    onClearFilters = {
                        filters.reset()
                        filters.setQuery("")
                        onSetShowSavedOnly(false)
                    },
                    onWiden = { filters.setRadiusMiles(it) },
                )
                ui.mode == MapMode.MTB -> LazyColumn(state = listState) {
                    ui.systems.forEach { system ->
                        item(key = "hdr_${system.id}") {
                            val condition = remember(system, ui.conditions) { TrailConditions.forSystem(system, ui.conditions) }
                            SystemHeader(
                                system,
                                ridden = if (ui.recorded.isEmpty()) null else system.trails.count { ui.visits[it.id]?.ridden == true },
                                condition = condition,
                            ) { onOpenSystem(system) }
                        }
                        items(system.trails, key = { it.id }) { trail ->
                            TrailRow(
                                trail = trail,
                                isSaved = ui.isSaved(trail.id),
                                onToggleSave = { onToggleSaved(trail.id) },
                                onClick = { onOpenTrail(trail.id) },
                                visits = ui.visits[trail.id],
                            )
                        }
                    }
                }
                else -> LazyColumn(state = listState) {
                    items(trails, key = { it.id }) { trail ->
                        TrailRow(
                            trail = trail,
                            isSaved = ui.isSaved(trail.id),
                            onToggleSave = { onToggleSaved(trail.id) },
                            onClick = { onOpenTrail(trail.id) },
                            visits = ui.visits[trail.id],
                        )
                    }
                }
            }
        }
    }
}

/** "Sort: Distance ▾" with a menu of the orders. */
@Composable
private fun SortChip(
    sort: TrailSort,
    onSetSort: (TrailSort) -> Unit,
    modifier: Modifier = Modifier,
    options: List<TrailSort> = TrailSort.entries,
) {
    Box(modifier) {
        var open by remember { mutableStateOf(false) }
        AssistChip(
            onClick = { open = true },
            label = { Text("Sort: ${sort.label}") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    leadingIcon = { RadioButton(selected = option == sort, onClick = null) },
                    onClick = {
                        onSetSort(option)
                        open = false
                    },
                )
            }
        }
    }
}

/**
 * Nothing to list: say why, and offer the fix — clear the filters when they're what's hiding
 * trails, or look further out when there's simply nothing this close.
 */
@Composable
private fun EmptyTrails(ui: TrailsUiState, onClearFilters: () -> Unit, onWiden: (Int) -> Unit) {
    val hidden = ui.unfilteredNearbyCount
    val filtering = activeFilterCount(ui) > 0 || ui.query.isNotBlank() || ui.showSavedOnly
    val radius = ui.radiusMiles.roundToInt()
    val wider = radiusOptions(ui.mode).firstOrNull { it > radius }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (ui.error != null) Icons.Filled.CloudOff else Icons.Filled.SearchOff,
            contentDescription = null,
            Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(12.dp))
        Text(
            when {
                ui.error != null -> "Couldn't load trails"
                ui.showSavedOnly && ui.savedIds.isEmpty() -> "No saved trails yet"
                else -> "No trails match"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            when {
                ui.error != null -> ui.error
                ui.showSavedOnly && ui.savedIds.isEmpty() -> "Tap the star on a trail to keep it here."
                filtering && hidden > 0 -> {
                    val what = when {
                        ui.showSavedOnly -> "Showing saved only hides"
                        ui.query.isNotBlank() && activeFilterCount(ui) == 0 -> "Your search hides"
                        ui.query.isNotBlank() -> "Your search and filters hide"
                        else -> "Your filters hide"
                    }
                    "$what all $hidden ${if (hidden == 1) "trail" else "trails"} within $radius mi."
                }
                else -> "There are no named trails within $radius mi."
            },
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (filtering) SignButton(onClick = onClearFilters) { Text(if (ui.query.isNotBlank()) "Clear search & filters" else "Clear filters") }
            if (wider != null && ui.error == null) {
                SignOutlinedButton(onClick = { onWiden(wider) }) { Text("Search $wider mi") }
            }
        }
    }
}

/**
 * Header for a clustered trail system in MTB mode: a tinted band, with Map to recenter there.
 * [ridden] (with myvitals connected) counts the members you've ridden; [condition] is the
 * system's open/closed state from the trail status board.
 */
@Composable
internal fun SystemHeader(system: TrailSystem, ridden: Int? = null, condition: TrailStatus? = null, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Forest, contentDescription = null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(system.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${system.trails.size} ${if (system.trails.size == 1) "trail" else "trails"} · %.1f mi".format(system.totalMiles) +
                        (if (ridden != null) " · $ridden ridden" else ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (condition != null) ConditionLine(condition, Modifier.padding(top = 4.dp))
            }
            LevelRangeChip(system.levelMin, system.levelMax)
            TextButton(onClick = onClick) { Text("Show on map") }
        }
    }
}

/** Difficulty range of a trail system, "Easy to Advanced", on a plate in its hardest trail's colour. */
@Composable
internal fun LevelRangeChip(min: DifficultyTier?, max: DifficultyTier?) {
    if (min == null || max == null) return
    // Words, not "● – ◆": the glyphs meant something only to a reader who knew the set.
    DifficultyPill(max, if (min == max) "${max.symbol} ${max.label}" else "${min.label} to ${max.label}")
}

/**
 * One trail, laid out like a line on a trailhead's trail table: a blaze in the surface colour,
 * the name and surface on the left, the length and how far away as a right-aligned column of
 * figures, and the save star last. Flat, with a divider, so more of the list fits on screen.
 */
@Composable
internal fun TrailRow(
    trail: Trail,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onClick: () -> Unit,
    visits: TrailVisits? = null,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Purple for a horse trail, as on the map; otherwise its surface colour.
            Blaze(if (trail.horseTrail) HorseTrailColor else trail.surface.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    trail.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        trail.surface.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    UseIcons(trail.uses, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 16)
                }
                if (trail.level != null) {
                    Spacer(Modifier.height(4.dp))
                    LevelBadge(trail.level, trail.mtbScale)
                }
                VisitLine(visits, Modifier.padding(top = 3.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("%.1f mi".format(trail.lengthMiles), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "%.1f mi away".format(trail.distanceMiles),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    if (isSaved) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (isSaved) "Remove from saved" else "Save trail",
                    tint = if (isSaved) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        HorizontalDivider(Modifier.padding(start = 35.dp))
    }
}

/** The trail's surface as a small plate in its map colour: "Gravel" on gold, and so on. */
@Composable
fun SurfaceBadge(surface: SurfaceType, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(BadgeShape)
            .background(surface.color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            surface.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            // White on gravel gold is 2.2:1; dark brown is 6.2:1.
            color = if (surface == SurfaceType.GRAVEL) Color(0xFF3A2A00) else Color.White,
        )
    }
}

/** A trail's difficulty pill, e.g. "■ Intermediate · S2". Renders nothing for an unrated trail. */
@Composable
fun LevelBadge(level: DifficultyTier?, scale: Int?, modifier: Modifier = Modifier) {
    val tier = level ?: DifficultyTier.fromScale(scale) ?: return
    DifficultyPill(tier, difficultyText(tier, scale), modifier)
}

/** Badges share the blaze's corner radius, so a row of them reads as one set of markers. */
internal val BadgeShape = RoundedCornerShape(4.dp)

/**
 * A plate in [difficulty]'s sign colour. The white one gets a dark rim to show on a light card,
 * and the black ones a light rim at night, where #1A1A1A on pine was 1.06:1 and vanished.
 */
@Composable
private fun DifficultyPill(difficulty: DifficultyTier, text: String, modifier: Modifier = Modifier) {
    val shape = BadgeShape
    val rim = when {
        difficulty.outlined -> Color(0xFF555555)
        darkTheme() && difficulty.color.luminance() < 0.08f -> MaterialTheme.colorScheme.outline
        else -> null
    }
    Box(
        modifier
            .clip(shape)
            .background(difficulty.color)
            .then(if (rim != null) Modifier.border(1.dp, rim, shape) else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = difficulty.onColor,
        )
    }
}

@Composable
fun UseIcons(
    uses: Set<UseType>,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Int = 18,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (UseType.WALK in uses) {
            Icon(Icons.Filled.DirectionsWalk, contentDescription = "Walking", tint = tint, modifier = Modifier.size(size.dp))
        }
        if (UseType.BIKE in uses) {
            Icon(Icons.Filled.DirectionsBike, contentDescription = "Biking", tint = tint, modifier = Modifier.size(size.dp))
        }
        if (UseType.HORSE in uses) {
            Icon(HorseIcon, contentDescription = "Horseback", tint = tint, modifier = Modifier.size(size.dp))
        }
    }
}
