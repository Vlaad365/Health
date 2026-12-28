package com.example.ui.components

import android.os.Build
import android.os.SystemClock
import android.view.View
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max

/**
 * Keeps scroll positions alive across all top-level tabs, Diary sub-tabs,
 * Medical categories (including Pillbox), Balance, and AI Coach panes so
 * tab switches are instant and never rebuild lists from index 0.
 */
@Stable
class AppScrollStateHolder {
    val dashboard = LazyListState()
    val diaryMeals = LazyListState()
    val diaryWater = LazyListState()
    val diarySleep = LazyListState()
    val diaryActivityLog = LazyListState()
    val diaryTrainer = LazyListState()
    val medicalBio = LazyListState()
    val medicalBody = LazyListState()
    val medicalLabs = LazyListState()
    val medicalWellness = LazyListState()
    val medicalMeds = LazyListState()
    val medicalCycle = LazyListState()
    val balance = LazyListState()
    val aiChat = LazyListState()
    val aiReport = LazyListState()
    val dashboardHighlightsRow = LazyListState()
    val trainerSectionsRow = LazyListState()
    val trainerCategoriesRow = LazyListState()
    val trainerExtraFiltersRow = LazyListState()
    val medicalTabsRow = LazyListState()
    val labCategoriesRow = LazyListState()
    val aiRolesRow = LazyListState()
    val calendarDaysRow = LazyListState()
}

@Composable
fun rememberAppScrollStateHolder(): AppScrollStateHolder = remember { AppScrollStateHolder() }

/**
 * Zero-allocation bridge feeding active scroll and fling velocity (px/s) into
 * Android 15+ Adaptive Refresh Rate (ARR) via View.setFrameContentVelocity.
 *
 * - On Android 15+ (API 35+): LTPO/VRR displays (60/90/120/144+ Hz) automatically
 *   boost during fast scrolls and step down smoothly as the fling decelerates.
 * - On Android 7–14 (API 24–34): zero-overhead no-op returning the original modifier.
 * - Never locks or forces a fixed refresh rate.
 */
@Composable
fun Modifier.adaptiveRefreshRateVelocityBridge(): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        return this
    }
    val view = LocalView.current
    val connection = remember(view) { ArrVelocityNestedScrollConnection(view) }
    return this.nestedScroll(connection)
}

private class ArrVelocityNestedScrollConnection(
    private val hostView: View
) : NestedScrollConnection {
    private var lastEventNanos: Long = 0L

    private fun reportVelocity(pxPerSecond: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val safeVel = pxPerSecond.coerceIn(0f, 30_000f)
            if (safeVel > 0f) {
                hostView.frameContentVelocity = safeVel
            }
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val now = SystemClock.elapsedRealtimeNanos()
        val dtSec = if (lastEventNanos != 0L) {
            ((now - lastEventNanos) / 1_000_000_000f).coerceIn(1f / 240f, 0.1f)
        } else {
            1f / 60f
        }
        lastEventNanos = now
        val dist = max(abs(consumed.x), abs(consumed.y))
        if (dist > 0.25f) {
            reportVelocity(dist / dtSec)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val speed = max(abs(available.x), abs(available.y))
        if (speed > 1f) {
            reportVelocity(speed)
        }
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        lastEventNanos = 0L
        return Velocity.Zero
    }
}

/**
 * Lightweight single-pass wrapping row for pill/tag chips inside LazyColumn items.
 * Visually identical to FlowRow, but eliminates multi-pass sub-layout overhead during fling.
 */
@Composable
fun TagChipWrapRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 6.dp,
    verticalSpacing: Dp = 4.dp,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        }
        val hGap = horizontalSpacing.roundToPx()
        val vGap = verticalSpacing.roundToPx()
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val placeables = ArrayList<Placeable>(measurables.size)
        val xPositions = IntArray(measurables.size)
        val yPositions = IntArray(measurables.size)

        var cursorX = 0
        var cursorY = 0
        var rowHeight = 0
        var maxUsedWidth = 0

        for (i in measurables.indices) {
            val placeable = measurables[i].measure(childConstraints)
            placeables.add(placeable)
            if (cursorX > 0 && cursorX + placeable.width > maxWidth) {
                cursorX = 0
                cursorY += rowHeight + vGap
                rowHeight = 0
            }
            xPositions[i] = cursorX
            yPositions[i] = cursorY
            cursorX += placeable.width + hGap
            if (placeable.height > rowHeight) rowHeight = placeable.height
            val rightEdge = cursorX - hGap
            if (rightEdge > maxUsedWidth) maxUsedWidth = rightEdge
        }

        val totalWidth = maxUsedWidth.coerceIn(constraints.minWidth, maxWidth)
        val totalHeight = (cursorY + rowHeight).coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(totalWidth, totalHeight) {
            for (i in placeables.indices) {
                placeables[i].placeRelative(xPositions[i], yPositions[i])
            }
        }
    }
}
