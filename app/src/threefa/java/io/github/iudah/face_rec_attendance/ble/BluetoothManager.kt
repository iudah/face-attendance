package io.github.iudah.face_rec_attendance.ble

import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelUuid
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.util.UUID

object BleManager {

  fun checkPermissions(context: Context, blePermissions: Array<String>): Boolean {
    blePermissions.forEach { permission ->
      if (
        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
      )
        return false
    }
    return true
  }

  var initialized = false

  private lateinit var bleManager: BluetoothManager
  private lateinit var onError: () -> Unit
  private lateinit var onSuccess: () -> Unit
  private lateinit var advertiseCallback: AdvertiseCallback
  private lateinit var scanCallback: ScanCallback
  private var rssi = -100
  var uuidStr = "417ea71f-1eee-4984-88e8-94949b7af919"

  fun getRssi(): Int = rssi

  fun setCallback(errorCallback: () -> Unit, successCallback: () -> Unit) {
    onError = errorCallback
    onSuccess = successCallback
    advertiseCallback =
      object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
          onSuccess()
          Log.d("BleMgr.bc", "RSSI Broadcasting started successfully.")
        }

        override fun onStartFailure(errorCode: Int) {
          onError()
          Log.e("BleMgr.bc", "Broadcasting failed with $errorCode")
        }
      }

    scanCallback =
      object : ScanCallback() {
        override fun onScanResult(cbType: Int, result: ScanResult) {
          val deviceAddress = result.device.address
          rssi = result.rssi

          onSuccess()
          Log.d("BleMgr.scan", "Device address: $deviceAddress RSSI: $rssi dBm")
        }

        override fun onScanFailed(errorCode: Int) {
          onError()
          Log.d("BleMgr.scan", "Scan failed with $errorCode")
        }
      }
  }

  fun checkBleState(context: Context): Boolean? {
    if (!initialized) {
      bleManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

      val uuid = UUID.randomUUID()
      uuidStr = uuid.toString()
    }
    initialized = true
    val bleAdapter = bleManager.adapter

    if (bleAdapter == null) {
      return null
    }

    return bleAdapter.isEnabled
  }

  fun bleDeviceOn(context: Context): Boolean {
    val bleAdapter = bleManager.adapter

    if (bleAdapter == null) {
      return false
    }

    return bleAdapter.isEnabled
  }

  fun getUuid(): String = uuidStr

  fun startScan() {
    // May fetch from Firebase
    val targetUuid = ParcelUuid(UUID.fromString(uuidStr))

    val filter = ScanFilter.Builder().setServiceUuid(targetUuid).build()
    val filterList = listOf(filter)
    val setting =
      ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
        .build()

    bleManager.adapter.bluetoothLeScanner.startScan(filterList, setting, scanCallback)
  }

  fun stopScan() {
    bleManager.adapter.bluetoothLeScanner.stopScan(scanCallback)
  }

  fun startBroadcasting() {
    // May fetch from Firebase
    val serviceUuid = ParcelUuid(UUID.fromString(uuidStr))

    val settings =
      AdvertiseSettings.Builder()
        .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY) // High frequency broadcasts
        .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH) // Maximize signal distance
        .setConnectable(false) // No pairing allowed (Broadcast only)
        .build()

    val data =
      AdvertiseData.Builder().setIncludeDeviceName(true).addServiceUuid(serviceUuid).build()

    bleManager.adapter.bluetoothLeAdvertiser.startAdvertising(settings, data, advertiseCallback)
  }

  fun stopBroadcasting() {
    bleManager.adapter.bluetoothLeAdvertiser.stopAdvertising(advertiseCallback)
  }
}
