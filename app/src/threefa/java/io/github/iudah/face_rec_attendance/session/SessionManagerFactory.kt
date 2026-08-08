package io.github.iudah.face_rec_attendance.session

import android.content.Context
import io.github.iudah.face_rec_attendance.ble.BleManager
import io.github.iudah.face_rec_attendance.location.LocationManager

fun createImpl(context: Context): SessionManager =
  ThreeFaSessionManager(
    context = context,
    bleManager = BleManager,
    locationManager = LocationManager,
  )
