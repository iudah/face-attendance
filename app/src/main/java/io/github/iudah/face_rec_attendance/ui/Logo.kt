package io.github.iudah.face_rec_attendance.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.iudah.face_rec_attendance.R

@Composable
fun Logo(modifier: Modifier = Modifier) {
  Image(
    painter = painterResource(id = R.drawable.lasu_logo),
    contentDescription = "App Logo",
    modifier = modifier.size(240.dp),
  )
}
