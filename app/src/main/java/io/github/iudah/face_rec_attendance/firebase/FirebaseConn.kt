package io.github.iudah.face_rec_attendance.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import io.github.iudah.face_rec_attendance.BuildConfig

object FirebaseConn {
  private var initialized = false

  private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
  private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
  private var user: FirebaseUser? = null

  fun initialize(context: Context): Boolean {
    if (initialized) return true

    return try {
      FirebaseApp.initializeApp(context)

      if (BuildConfig.USE_FIREBASE_EMULATOR) {
        val host = "127.0.0.1"
        auth.useEmulator(host, 9099)
        firestore.useEmulator(host, 8080)
      }

      initialized = true
      true
    } catch (e: Exception) {
      e.printStackTrace()
      false
    }
  }

  fun isInitialized(): Boolean = initialized

  fun signIn(
    studentId: String = "dummy",
    password: String = "",
    onSuccess: () -> Unit,
    onFailure: () -> Unit,
  ) {
    val signInFuture =
      if (BuildConfig.USE_FIREBASE_EMULATOR) {
        auth.signInAnonymously()
      } else {
        val email = "$studentId@university.local" // Convert matric to email
        auth.signInWithEmailAndPassword(email, password)
      }
    signInFuture
      .addOnSuccessListener({ authResult: AuthResult ->
        user = authResult.user
        onSuccess()
      })
      .addOnFailureListener({ e ->
        Log.e("Auth", "Failed to sign-in", e)
        onFailure()
      })
  }
}
