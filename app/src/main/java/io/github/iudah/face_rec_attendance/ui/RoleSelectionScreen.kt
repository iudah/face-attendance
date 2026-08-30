package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.utils.UserRole

@Composable
fun RoleSelectionScreen(onRoleSelected: (UserRole) -> Unit) {
  Column(modifier = Modifier.fillMaxSize()) {
    // Top half – exactly 50% of the screen height
    Column(
      modifier = Modifier.weight(0.5f).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "LASU",
        style = MaterialTheme.typography.headlineLarge,
        modifier = Modifier.padding(bottom = 8.dp),
      )
      Logo()
    }

    // Spacer(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.5f))

    // Content – starts at the midline
    Column(
      modifier = Modifier.weight(0.5f).fillMaxWidth().padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(0.dp), // no spacing between inputs
    ) {
      Text("Select your role", style = MaterialTheme.typography.headlineSmall)
      // Small space before button
      Spacer(modifier = Modifier.height(12.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Button(onClick = { onRoleSelected(UserRole.STUDENT) }) { Text("Student") }
        Button(onClick = { onRoleSelected(UserRole.LECTURER) }) { Text("Lecturer") }
      }
    }
  }
}
