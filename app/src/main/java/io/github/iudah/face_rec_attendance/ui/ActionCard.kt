package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ActionCard(
  title: String,
  status: String,
  isReady: Boolean,
  isError: Boolean = false,
  detail: String? = null,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  content: @Composable (() -> Unit)? = null,
) {
  Card(
    modifier = modifier.fillMaxWidth().padding(8.dp),
    elevation = CardDefaults.cardElevation(4.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column() {
          Text(title, style = MaterialTheme.typography.titleMedium)
          Text(status, style = MaterialTheme.typography.bodySmall)
          detail?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
          content?.invoke()
        }
        Box(
          modifier = Modifier.requiredWidth(80.dp).requiredHeight(55.dp),
          contentAlignment = Alignment.CenterEnd,
        ) {
          if (isError && onRetry != null) {
            Button(onClick = onRetry) { Text("Retry") }
          } else {
            Text(if (isReady) "✅" else "⏳", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }
  }
}
