package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginOnboardingScreen(
  onAction: (user: String, password: String, onCompleted: () -> Unit) -> Unit,
  isOnboarding: Boolean = false,
  labelText: String = "Matric Number",
) {
  var user by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var isAuthing by remember { mutableStateOf(false) }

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
      OutlinedTextField(
        value = user,
        onValueChange = { user = it },
        label = { Text(labelText) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
      )

      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text(if (isOnboarding) "Create Password" else "Password") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
      )

      // Small space before button
      Spacer(modifier = Modifier.height(12.dp))

      Button(
        onClick = {
          onAction(user, password, { isAuthing = false })
          isAuthing = true
        },
        modifier = Modifier.fillMaxWidth(0.6f),
        enabled = !isAuthing && password.length >= 6 && user.length >= 1,
      ) {
        if (isAuthing) CircularProgressIndicator() else Text("Auth")
      }
    }
  }
}
