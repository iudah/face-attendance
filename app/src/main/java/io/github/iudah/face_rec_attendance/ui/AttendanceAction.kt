package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AttendanceAction(
  displayActionGroup: @Composable (onSignInButtonReady: () -> Unit) -> Unit,
  signInButtonText: String = "Verify",
  onSignInButtonClick: () -> Unit,
) {
  var enableSignInButton by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
    displayActionGroup { enableSignInButton = true }

    Spacer(modifier = Modifier.weight(1f))

    Button(
      onClick = onSignInButtonClick,
      enabled = enableSignInButton,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(signInButtonText)
    }
  }
}
