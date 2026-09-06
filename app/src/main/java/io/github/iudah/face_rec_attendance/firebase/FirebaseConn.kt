package io.github.iudah.face_rec_attendance.firebase

import android.app.Activity
import android.content.Context
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import io.github.iudah.face_rec_attendance.BuildConfig

object FirebaseConn {
  private var initialized = false

  private lateinit var auth: FirebaseAuth // by lazy { FirebaseAuth.getInstance() }
  private lateinit var firestore: FirebaseFirestore // by lazy { FirebaseFirestore.getInstance() }
  private lateinit var ctx: Context
  private var user: FirebaseUser? = null

  fun initialize(context: Context): Boolean {
    if (initialized) return true
    ctx = context

    return try {
      FirebaseApp.initializeApp(context)
      if (BuildConfig.DEBUG) FirebaseFirestore.setLoggingEnabled(true)

      auth = FirebaseAuth.getInstance()
      firestore = FirebaseFirestore.getInstance()
      user = auth.currentUser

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

  fun getUser(): FirebaseUser? = auth.currentUser

  fun signIn(
    studentId: String = "dummy",
    password: String = "",
    onResult: (isNewUser: Boolean?) -> Unit,
    onFailure: () -> Unit,
  ) {
    val email = "$studentId@university.local" // Convert matric to email
    val signInFuture = auth.signInWithEmailAndPassword(email, password)
    // if (BuildConfig.USE_FIREBASE_EMULATOR) {
    // auth.signInAnonymously()
    // } else {
    // }
    signInFuture
      .addOnSuccessListener { authResult ->
        user = authResult.user
        if (user == null) {
          onResult(null)
          return@addOnSuccessListener
        }
        val uid = user!!.uid
        firestore
          .collection("users")
          .document(uid)
          .get()
          .addOnSuccessListener { doc -> onResult(!doc.exists()) }
          .addOnFailureListener {
            auth.signOut()
            onResult(null)
          }
      }
      .addOnFailureListener { e ->
        when (e) {
          is FirebaseAuthInvalidUserException -> {
            Toast.makeText(ctx, "Account exists or is disabled.", Toast.LENGTH_SHORT).show()
            onResult(false)
          }
          is FirebaseAuthInvalidCredentialsException -> {
            Toast.makeText(ctx, "Wrong password.", Toast.LENGTH_SHORT).show()
            onResult(false)
          }
          is FirebaseNetworkException -> {
            Toast.makeText(ctx, "Internet failed while sign-in.", Toast.LENGTH_SHORT).show()
            onResult(null)
          }
          else -> {
            val message = e?.localizedMessage ?: "Authentication failed"
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            onResult(null)
          }
        }
        onFailure()
      }
  }

  fun signUp(
    activity: Activity,
    studentId: String = "dummy",
    password: String = "",
    onResult: (isNewUser: Boolean?) -> Unit,
    onFailure: () -> Unit,
  ) {
    val email = "$studentId@university.local" // Convert matric to email
    val signUpFuture = auth.createUserWithEmailAndPassword(email, password)
    // if (BuildConfig.USE_FIREBASE_EMULATOR) {
    // auth.signInAnonymously()
    // } else {
    // }
    signUpFuture.addOnCompleteListener(activity) { authResult ->
      if (authResult.isSuccessful) {
        user = auth.currentUser
        onResult(true)
      } else {
        val exception = authResult.exception
        when (exception) {
          is FirebaseAuthWeakPasswordException -> {
            Toast.makeText(
                ctx,
                "Your password is weak. Use atleast 8 characters.",
                Toast.LENGTH_SHORT,
              )
              .show()
          }
          is FirebaseAuthInvalidCredentialsException -> {
            Toast.makeText(ctx, "Weird stuff.", Toast.LENGTH_SHORT).show()
            onResult(null)
          }
          is FirebaseAuthUserCollisionException -> {
            signIn(studentId, password, onResult, onFailure)
          }
          else -> {
            val message = exception?.localizedMessage ?: "Authentication failed"
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            onResult(null)
          }
        }
        onFailure()
      }
    }
  }

  fun fetchFaceEmbeddings(
    studentId: String,
    onSuccess: (FaceEmbeddingData?) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("face_embeddings")
      .document(studentId)
      .get()
      .addOnSuccessListener { doc ->
        try {
          if (doc.exists()) {
            onSuccess(FaceEmbeddingData.fromMap(doc.data ?: emptyMap()))
          } else {
            onSuccess(null)
          }
        } catch (e: Exception) {
          onFailure(e)
        }
      }
      .addOnFailureListener(onFailure)
  }

  fun isOnboarded(studentId: String, onSuccess: (Boolean) -> Unit, onFailure: (Exception) -> Unit) {
    firestore
      .collection("face_embeddings")
      .document(studentId)
      .get()
      .addOnSuccessListener { doc ->
        try {
          if (doc.exists()) {
            onSuccess(true)
          } else {
            onSuccess(false)
          }
        } catch (e: Exception) {
          onFailure(e)
        }
      }
      .addOnFailureListener(onFailure)
  }

  fun saveFaceEmbeddings(
    data: FaceEmbeddingData,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("face_embeddings")
      .document(data.studentId)
      .set(data.toMap())
      .addOnSuccessListener { onSuccess() }
      .addOnFailureListener(onFailure)
  }

  fun saveAttendanceSession(
    session: AttendanceSession,
    onSuccess: (sessionId: String) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("sessions")
      .add(session.toMap())
      .addOnSuccessListener { doc ->
        doc
          .update("docId", doc.id)
          .addOnSuccessListener { onSuccess(doc.id) }
          .addOnFailureListener(onFailure)
      }
      .addOnFailureListener(onFailure)
  }

  fun updateSessionStatus(
    sessionId: String,
    isActive: Boolean,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("sessions")
      .document(sessionId)
      .update("isActive", isActive)
      .addOnSuccessListener { onSuccess() }
      .addOnFailureListener(onFailure)
  }

  fun fetchActiveSessions(
    onSuccess: (List<AttendanceSession>) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("sessions")
      .whereEqualTo("isActive", true)
      .get()
      .addOnSuccessListener { snapshot ->
        val sessions =
          snapshot.documents.mapNotNull { doc -> AttendanceSession.fromMap(doc.data ?: emptyMap()) }
        onSuccess(sessions)
      }
      .addOnFailureListener(onFailure)
  }

  fun listenToSessions(
    onUpdate: (List<AttendanceSession>) -> Unit,
    onError: (Exception) -> Unit,
  ): ListenerRegistration {
    return firestore.collection("sessions").whereEqualTo("isActive", true).addSnapshotListener {
      snapshot,
      error ->
      if (error != null) {
        onError(error)
        return@addSnapshotListener
      }

      val sessions =
        snapshot?.documents?.mapNotNull { AttendanceSession.fromMap(it.data ?: emptyMap()) }
          ?: emptyList()
      onUpdate(sessions)
    }
  }

  fun addToTempAttendance(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    val temp = TempAttendance(studentId, sessionId)
    firestore
      .collection("temp_attendance")
      .add(temp.toMap())
      .addOnSuccessListener { onSuccess() }
      .addOnFailureListener(onFailure)
  }

  fun moveToPermanentAttendance(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {

    val temp = TempAttendance(studentId, sessionId)

    firestore
      .collection("attendance_records")
      .add(temp.toMap())
      .addOnSuccessListener { removeFromTempAttendance(studentId, sessionId, onSuccess, onFailure) }
      .addOnFailureListener(onFailure)
  }

  fun fetchTempAttendance(
    sessionId: String,
    onSuccess: (List<TempAttendance>) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("temp_attendance")
      .whereEqualTo("docId", sessionId)
      .get()
      .addOnSuccessListener { snapshot ->
        val students =
          snapshot.documents.mapNotNull { doc -> TempAttendance.fromMap(doc.data ?: emptyMap()) }
        onSuccess(students)
      }
      .addOnFailureListener(onFailure)
  }

  fun listenToTempAttendance(
    sessionId: String,
    onUpdate: (List<TempAttendance>) -> Unit,
    onError: (Exception) -> Unit,
  ): ListenerRegistration {
    return firestore
      .collection("temp_attendance")
      .whereEqualTo("sessionId", sessionId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          onError(error)
          return@addSnapshotListener
        }
        val tempAttendance =
          snapshot?.documents?.mapNotNull { TempAttendance.fromMap(it.data ?: emptyMap()) }
            ?: emptyList()
        onUpdate(tempAttendance)
      }
  }

  fun removeFromTempAttendance(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("temp_attendance")
      .whereEqualTo("studentId", studentId)
      .whereEqualTo("sessionId", sessionId)
      .get()
      .addOnSuccessListener { snapshot ->
        if (snapshot.isEmpty) {
          onSuccess()
          return@addOnSuccessListener
        }

        val batch = firestore.batch()
        snapshot.documents.forEach { doc -> batch.delete(doc.reference) }
        batch.commit().addOnSuccessListener { onSuccess() }.addOnFailureListener(onFailure)
      }
      .addOnFailureListener(onFailure)
  }

  fun saveAttendanceRecord(
    studentId: String,
    sessionId: String,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    val data =
      mapOf("studentId" to studentId, "sessionId" to sessionId, "timestamp" to Timestamp.now())
    firestore
      .collection("attendance_records")
      .add(data)
      .addOnSuccessListener { onSuccess() }
      .addOnFailureListener(onFailure)
  }

  fun fetchAttendanceRecords(
    sessionId: String,
    onSuccess: (List<String>) -> Unit,
    onFailure: (Exception) -> Unit,
  ) {
    firestore
      .collection("attendance_records")
      .whereEqualTo("sessionId", sessionId)
      .get()
      .addOnSuccessListener { snapshot ->
        val studentIds = snapshot.documents.mapNotNull { it["studentId"] as? String }
        onSuccess(studentIds)
      }
      .addOnFailureListener(onFailure)
  }

  fun listenToAttendanceRecords(
    sessionId: String,
    onUpdate: (List<String>) -> Unit,
    onError: (Exception) -> Unit,
  ): ListenerRegistration {
    return firestore
      .collection("attendance_records")
      .whereEqualTo("sessionId", sessionId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          onError(error)
          return@addSnapshotListener
        }
        val studentIds =
          snapshot?.documents?.mapNotNull { it["studentId"] as? String } ?: emptyList()
        onUpdate(studentIds)
      }
  }
}
