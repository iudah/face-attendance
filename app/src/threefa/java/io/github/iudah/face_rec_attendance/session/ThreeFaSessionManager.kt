package io.github.iudah.face_rec_attendance.session

import android.content.Context
import io.github.iudah.face_rec_attendance.ble.BleManager
import io.github.iudah.face_rec_attendance.firebase.AttendanceSession
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.firebase.LocPoint
import io.github.iudah.face_rec_attendance.location.LocationManager

class ThreeFaSessionManager(
  private val context: Context,
  private val bleManager: BleManager,
  private val locationManager: LocationManager,
) : SessionManager {
  override fun createSession(
    lecturerId: String,
    courseCode: String,
    description: String,
    onSuccess: (String) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    val location =
      LocationManager.getFilteredLocation() ?: return onFailure(Exception("Location not available"))
    // If the app reaches this point, the Location must be available
    val (lon, lat) = location

    FirebaseConn.saveAttendanceSession(
      AttendanceSession(
        lecturerId = lecturerId,
        sessionUuid = BleManager.getUuid(),
        location = LocPoint(longitude = lon, latitude = lat),
        courseCode = courseCode,
        sessionId = 0,
        isActive = true,
      ),
      onSuccess = onSuccess,
      onFailure = onFailure,
    )
  }

  override fun endSession(
    sessionUuid: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    BleManager.stopBroadcasting()
    LocationManager.stopLiveLocation()

    FirebaseConn.updateSessionStatus(sessionUuid, false, onSuccess, onFailure)
  }

  override fun markAttendance(
    studentId: String,
    sessionUuid: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {

    FirebaseConn.saveAttendanceRecord(studentId, sessionUuid, onSuccess, onFailure)
  }
}
