package io.github.iudah.face_rec_attendance.ui

sealed class LScreen {
  object MainScreen : LScreen()

  object ReconcileScreen : LScreen()

  object ReportScreen : LScreen()
}
