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
  var currentSessionId by remember { mutableStateOf("") }

  when (currentScreen) {
    LScreen.MainScreen ->
      LecturerScreen(
        lecturerId = lecturerId,
        sessionManager = sessionManager,
        onNavigateToReconciliation = { sessionId ->
          currentSessionId = sessionId
          currentScreen = LScreen.ReconcileScreen
        },
        onNavigateToReports = { sessionId ->
          currentSessionId = sessionId
          currentScreen = LScreen.ReportScreen
        },
        isFaceRecAttApp = true,
      )

    LScreen.ReconcileScreen ->
      ReconciliationScreen(
        sessionId = currentSessionId,
        onNavigateBack = { currentScreen = LScreen.MainScreen },
      )

    LScreen.ReportScreen ->
      AttendanceReportScreen(
        sessionId = currentSessionId,
        onNavigateBack = { currentScreen = LScreen.MainScreen },
      )
  }
}
