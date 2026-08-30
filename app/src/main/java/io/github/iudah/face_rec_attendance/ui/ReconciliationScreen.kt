package io.github.iudah.face_rec_attendance.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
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
import io.github.iudah.face_rec_attendance.firebase.TempAttendance

@Composable
fun ReconciliationScreen(
  sessionUuid: String,
  modifier: Modifier = Modifier,
  onNavigateBack: () -> Unit,
) {

  BackHandler { onNavigateBack() }

  var tempStudents by remember { mutableStateOf<List<TempAttendance>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var error by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    isLoading = true
    FirebaseConn.fetchTempAttendance(
      sessionUuid,
      onSuccess = { list ->
        tempStudents = list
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
      FirebaseConn.listenToTempAttendance(
        sessionUuid,
        onUpdate = { updatedList ->
          tempStudents = updatedList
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
      tempStudents.isEmpty() ->
        Text("No students waiting for reconciliation.", modifier = Modifier.align(Alignment.Center))
      else ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(tempStudents) { student ->
            ReconciliationCard(
              student = student,
              onAddToPermanent = { setReconciliation ->
                setReconciliation(true)
                FirebaseConn.moveToPermanentAttendance(
                  student.studentId,
                  sessionUuid,
                  onSuccess = {
                    setReconciliation(false)
                    tempStudents = tempStudents.filter { it.studentId != student.studentId }
                  },
                  onFailure = { e ->
                    setReconciliation(false)
                    error = e.message
                  },
                )
              },
            )
          }
        }
    }
  }
}

@Composable
fun ReconciliationCard(student: TempAttendance, onAddToPermanent: ((Boolean) -> Unit) -> Unit) {

  var isReconciling by remember { mutableStateOf(false) }

  Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
    Row(
      modifier = Modifier.padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Student: ${student.studentId}")
        Text("Face verified at: ${student.timestamp}")
      }
      Button(
        onClick = { onAddToPermanent({ reconciling -> isReconciling = reconciling }) },
        enabled = !isReconciling,
      ) {
        if (isReconciling) CircularProgressIndicator(modifier = Modifier.size(20.dp))
        else Text("Add to permanent")
      }
    }
  }
}
