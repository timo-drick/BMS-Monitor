package de.drick.bmsmonitor.ui.recordings

import android.location.Location
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Black
import androidx.compose.ui.graphics.Color.Companion.Green
import androidx.compose.ui.graphics.Color.Companion.White
import de.drick.compose.tilemap.GeoPoint as TileMapGeoPoint
import de.drick.compose.tilemap.TileMapView
import de.drick.compose.tilemap.rememberViewPortState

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

private const val lineWidth = 10f
private const val lineBorderWidth = 2f
private const val markerRadius = 8f
private const val markerStrokeWidth = 2f
private val lineColor = Color(0xff90caf9)
private val lineBorderColor = Color(0xff1976d2)

@Composable
fun GpsView(
    gpsData: GpsData,
    currentPosition: GpsRecord,
    modifier: Modifier = Modifier
) {
    val mapViewPortState = rememberViewPortState(
        initialZoom = 14f,
        initPos = currentPosition.position.toTileMapPoint()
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
    TileMapView(
        state = mapViewPortState,
        modifier = modifier,
    ) {
        if (wayPointsData.size > 1) {
            wayPointsData.zipWithNext { p1, p2 ->
                drawLine(
                    color = lineBorderColor,
                    start = p1.toOffset(),
                    end = p2.toOffset(),
                    strokeWidth = lineWidth + lineBorderWidth * 2f,
                )
                drawLine(
                    color = lineColor,
                    start = p1.toOffset(),
                    end = p2.toOffset(),
                    strokeWidth = lineWidth,
                )
            }
        }
        drawCircle(
            color = Green,
            radius = markerRadius,
            center = currentPoint.toOffset(),
        )
        drawCircle(
            color = White,
            radius = markerRadius,
            center = currentPoint.toOffset(),
            style = androidx.compose.ui.graphics.drawscope.Stroke(markerStrokeWidth),
        )
        drawCircle(
            color = White,
            radius = markerRadius,
            center = startPoint.toOffset(),
        )
        drawCircle(
            color = Black,
            radius = markerRadius,
            center = startPoint.toOffset(),
            style = androidx.compose.ui.graphics.drawscope.Stroke(markerStrokeWidth),
        )
        drawCircle(
            color = Black,
            radius = markerRadius,
            center = endPoint.toOffset(),
        )
        drawCircle(
            color = White,
            radius = markerRadius,
            center = endPoint.toOffset(),
            style = androidx.compose.ui.graphics.drawscope.Stroke(markerStrokeWidth),
        )
    }
}
