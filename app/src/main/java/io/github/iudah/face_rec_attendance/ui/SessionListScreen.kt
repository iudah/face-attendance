package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.firebase.AttendanceSession
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn
import io.github.iudah.face_rec_attendance.session.SessionManager

@Composable
fun SessionListScreen(
  studentId: String,
  sessionManager: SessionManager,
  onSessionSelected: (AttendanceSession) -> Unit, // ← callback when session chosen
  modifier: Modifier = Modifier,
  showLocation: Boolean = false,
) {
  var sessions by remember { mutableStateOf<List<AttendanceSession>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var error by remember { mutableStateOf<String?>(null) }
  var refreshCounter by remember { mutableStateOf(0) }

  LaunchedEffect(refreshCounter) {
    isLoading = true
    FirebaseConn.fetchActiveSessions(
      onSuccess = { fetched ->
        sessions = fetched
        isLoading = false
      },
      onFailure = { e ->
        error = e.message
        isLoading = false
      },
    )
  }

  DisposableEffect(Unit) {
    val reg =
      FirebaseConn.listenToSessions(
        onUpdate = { updatedList ->
          sessions = updatedList
          isLoading = false
        },
        onError = { e -> error = e.message },
      )
    onDispose { reg.remove() }
  }

  Box(modifier = modifier.fillMaxSize()) {
    when {
      isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
      error != null -> Text("Error: $error", modifier = Modifier.align(Alignment.Center))
      sessions.isEmpty() ->
        Column(modifier = Modifier.align(Alignment.Center)) {
          Text("No active sessions.")
          Button(onClick = { refreshCounter++ }) { Text("Refresh") }
        }
      else ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(sessions) { session ->
            SessionCard(
              session = session,
              onClick = { onSessionSelected(session) },
              showLocation = showLocation,
            )
          }
        }
    }
  }
}

@Composable
fun SessionCard(session: AttendanceSession, onClick: () -> Unit, showLocation: Boolean = false) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable { onClick() },
    elevation = CardDefaults.cardElevation(4.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(session.courseCode, style = MaterialTheme.typography.titleMedium)
      Text("Lecturer: ${session.lecturerId}", style = MaterialTheme.typography.bodySmall)
      if (showLocation) session.location?.let { Text("Location: ${it.latitude}, ${it.longitude}") }
    }
  }
}
