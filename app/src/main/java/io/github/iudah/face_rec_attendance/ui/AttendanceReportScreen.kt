package io.github.iudah.face_rec_attendance.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.firebase.FirebaseConn

@Composable
fun AttendanceReportScreen(
  sessionUuid: String,
  modifier: Modifier = Modifier,
  onNavigateBack: () -> Unit,
) {

  BackHandler { onNavigateBack() }

  var students by remember { mutableStateOf<List<String>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var error by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    isLoading = true
    FirebaseConn.fetchAttendanceRecords(
      sessionUuid,
      onSuccess = { list ->
        students = list
        isLoading = false
      },
      onFailure = { e ->
        error = e.message
        isLoading = false
      },
    )
  }

  DisposableEffect(sessionUuid) {
    val reg =
      FirebaseConn.listenToAttendanceRecords(
        sessionUuid,
        onUpdate = { updatedList ->
          students = updatedList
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
      students.isEmpty() ->
        Text("No students marked attendance yet.", modifier = Modifier.align(Alignment.Center))
      else ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(students) { studentId ->
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
              Text(studentId, modifier = Modifier.padding(16.dp))
            }
          }
        }
    }
  }
}
