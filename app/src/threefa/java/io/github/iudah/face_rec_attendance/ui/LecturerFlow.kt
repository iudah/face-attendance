package io.github.iudah.face_rec_attendance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.iudah.face_rec_attendance.session.SessionManager

@Composable
fun LecturerFlow(lecturerId: String, sessionManager: SessionManager) {
  var currentScreen by remember { mutableStateOf<LScreen>(LScreen.MainScreen) }
  var currentSessionUuid by remember { mutableStateOf("") }

  var sensorsReady by remember { mutableStateOf(false) }

  when (currentScreen) {
    LScreen.MainScreen ->
      if (!sensorsReady) {
        ThreeFaSensorsScreen(isLecturer = true, onReady = { sensorsReady = true })
      } else {
        LecturerScreen(
          lecturerId = lecturerId,
          sessionManager = sessionManager,
          onNavigateToReconciliation = { sessionUuid ->
            currentSessionUuid = sessionUuid
            currentScreen = LScreen.ReconcileScreen
          },
          onNavigateToReports = { sessionUuid ->
            currentSessionUuid = sessionUuid
            currentScreen = LScreen.ReportScreen
          },
        )
      }

    LScreen.ReconcileScreen ->
      ReconciliationScreen(
        sessionUuid = currentSessionUuid,
        onNavigateBack = { currentScreen = LScreen.MainScreen },
      )

    LScreen.ReportScreen ->
      AttendanceReportScreen(
        sessionUuid = currentSessionUuid,
        onNavigateBack = { currentScreen = LScreen.MainScreen },
      )
  }
}
