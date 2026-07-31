package io.github.iudah.face_rec_attendance.ble

/*
import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.iudah.face_rec_attendance.location.LocationManager
import io.github.iudah.face_rec_attendance.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
*/

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.iudah.face_rec_attendance.ui.ActionCard

@Composable
fun BleCard(onBleReady: (Boolean) -> Unit) {
  // Local state (per card)
  var status by remember { mutableStateOf("Initializing...") }
  var isReady by remember { mutableStateOf(false) }
  var isError by remember { mutableStateOf(false) }
  var detail by remember { mutableStateOf<String?>(null) }
  var retryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  val context = LocalContext.current
  var retryCounter by remember { mutableStateOf(0) }
  var bleDeviceOn by remember { mutableStateOf(false) }
  var bleTimedOut by remember { mutableStateOf(false) }
  var awaitingBleFix by remember { mutableStateOf(false) }

  // var bleUsePermitted by remember { mutableStateOf(false) }

  val blePermissions =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE)
    } else {
      arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

  val requestBlePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      permissions ->
      val allPermissionGranted = permissions.entries.all { it.value }

      if (allPermissionGranted) {
        // bleUsePermitted = true
        isError = false
        retryCounter++
      }
    }

  LaunchedEffect(retryCounter) {
    isError = false

    // Check BLE permission
    val blePermissionGranted = BleManager.checkPermissions(context, blePermissions)
    if (!blePermissionGranted) {
      isError = true
      status = "BLE permission not granted."
      requestBlePermissionLauncher.launch(blePermissions)
      return@LaunchedEffect
    }

    // Check BLE device being on
    val bleDeviceIsOn =
      BleManager.checkBleState(context)?.also { deviceIsOn ->
        if (!deviceIsOn) {
          context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
          retryAction = { retryCounter++ }
          isError = true
          status = "Bluetooth device is not turned on."
        }
      }
        ?: run {
          retryAction = null
          isError = true
          status = "Bluetooth device is unavailable."
          false
        }
    if (!bleDeviceOn && !BleManager.bleDeviceOn(context)) {
      isError = true
      status = "BLE device not turned on."
      retryAction = {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        retryCounter++
      }
      return@LaunchedEffect
    }

    // Start RSSI Bc
    // Start RSSI scanning

    if (!isError) {
      isReady = true
      retryAction = null
      onBleReady(true)
    }
  }

  ActionCard(
    title = "Bluetooth",
    status = status,
    isReady = isReady,
    isError = isError,
    detail = detail,
    onRetry = retryAction,
  ) {}
}
