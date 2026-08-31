package de.drick.bmsmonitor.ui.recordings

import android.location.Location
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Black
import androidx.compose.ui.graphics.Color.Companion.Green
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import de.drick.bmsmonitor.BuildConfig
import de.drick.compose.tilemap.GeoPoint as TileMapGeoPoint
import de.drick.compose.tilemap.TileMapView
import de.drick.compose.tilemap.TilePos
import de.drick.compose.tilemap.ViewPortState
import de.drick.compose.tilemap.rememberViewPortState
import de.drick.compose.tilemap.tileMapPointerInput
import de.drick.compose.tilemap.tileProviderMapBoxDark
import de.drick.compose.tilemap.tileProviderMapBoxLight

data class GpsData(
    val wayPoints: List<GpsRecord>
)

data class GpsRecord(
    val timeStamp: Long,
    val position: GeoPoint,
    val speed: Float
)

fun GeoPoint.toTileMapPoint(): TileMapGeoPoint = TileMapGeoPoint(latitude = latitude, longitude = longitude)
fun Location.toGeoPoint() = GeoPoint(latitude = latitude, longitude = longitude)

private val lineWidth = 6.dp
private val lineBorderWidth = 1.dp
private val markerRadius = 8.dp
private val markerStrokeWidth = 2.dp
private val lineColor = Color(0xff90caf9)
private val lineBorderColor = Color(0xff1976d2)


interface MapScope {
    fun TileMapGeoPoint.toOffset(): Offset
    fun TilePos.toOffset(): Offset
}

private class MapScopeImpl(
    private val viewPortState: ViewPortState,
) : MapScope {
    override fun TileMapGeoPoint.toOffset() = viewPortState.geoPointToOffset(this)
    override fun TilePos.toOffset() = viewPortState.tilePosToOffset(this)
}

@Composable
fun <T>rememberMapScope(
    state: ViewPortState,
    calculation: MapScope.() -> T
) = remember(state.zoom, state.centerPos) {
    val scope = MapScopeImpl(state)
    calculation(scope)
}


@Composable
fun GpsView(
    gpsData: GpsData,
    currentPosition: GpsRecord,
    modifier: Modifier = Modifier
) {
    val mapViewPortState = rememberViewPortState(
        isDarkMode = isSystemInDarkTheme(),
        initialZoom = 14f,
        initPos = currentPosition.position.toTileMapPoint(),
        tileSize = 2048,
        lightTileProvider = tileProviderMapBoxLight(BuildConfig.MAPBOX_TOKEN),
        darkTileProvider = tileProviderMapBoxDark(BuildConfig.MAPBOX_TOKEN)
    )
    val wayPointsData = remember(gpsData) {
        gpsData.wayPoints.map { it.position.toTileMapPoint() }
    }
    val currentPoint = remember(currentPosition) {
        currentPosition.position.toTileMapPoint()
    }
    LaunchedEffect(currentPoint) {
        mapViewPortState.smoothCenter(currentPoint)
    }
    val startPoint = remember(gpsData) {
        gpsData.wayPoints.first().position.toTileMapPoint()
    }
    val endPoint = remember(gpsData) {
        gpsData.wayPoints.last().position.toTileMapPoint()
    }
    val path: Path? = rememberMapScope(mapViewPortState) {
        if (wayPointsData.size > 1) {
            val start = wayPointsData.first().toOffset()
            Path().apply {
                moveTo(start.x, start.y)
                wayPointsData.forEach {
                    it.toOffset().let { p ->
                        lineTo(p.x, p.y)
                    }
                }
            }
        } else null
    }
    TileMapView(
        state = mapViewPortState,
        modifier = modifier.tileMapPointerInput(mapViewPortState),
    ) {
        if (path != null) {
            drawPath(
                path = path,
                color = lineBorderColor,
                style = Stroke(
                    width = (lineWidth + lineBorderWidth * 2f).toPx(),
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(
                    width = lineWidth.toPx(),
                    join = StrokeJoin.Round
                )
            )
        }
        drawCircle(
            color = White,
            radius = markerRadius.toPx(),
            center = startPoint.toOffset(),
        )
        drawCircle(
            color = Black,
            radius = markerRadius.toPx(),
            center = startPoint.toOffset(),
            style = Stroke(markerStrokeWidth.toPx()),
        )
        drawCircle(
            color = Black,
            radius = markerRadius.toPx(),
            center = endPoint.toOffset(),
        )
        drawCircle(
            color = White,
            radius = markerRadius.toPx(),
            center = endPoint.toOffset(),
            style = Stroke(markerStrokeWidth.toPx()),
        )
        drawCircle(
            color = Green,
            radius = markerRadius.toPx(),
            center = currentPoint.toOffset(),
        )
        drawCircle(
            color = White,
            radius = markerRadius.toPx(),
            center = currentPoint.toOffset(),
            style = Stroke(markerStrokeWidth.toPx()),
        )
    }
}

@Composable
fun LiveGpsView(
    location: Location,
    modifier: Modifier = Modifier
) {
    val currentPosition = remember(location) {
        GpsRecord(
            timeStamp = System.currentTimeMillis(),
            position = location.toGeoPoint(),
            speed = location.speed
        )
    }
    GpsView(
        gpsData = GpsData(listOf(currentPosition)),
        currentPosition = currentPosition,
        modifier = modifier
    )
}
