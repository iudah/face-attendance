package io.github.iudah.face_rec_attendance.storedstate

import android.content.Context
import android.content.SharedPreferences
import io.github.iudah.face_rec_attendance.utils.UserRole

object AppPrefs {
  private const val PREFS_NAME = "attendance_app_prefs"
  private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
  private const val KEY_MATRIC_NUMBER = "matric_number"
  private const val KEY_USER_ROLE = "user_role"

  private lateinit var prefs: SharedPreferences

  fun init(context: Context) {
    prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  fun isOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

  fun setOnboardingCompleted(completed: Boolean) {
    prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
  }

  fun getMatricNumber(): String? = prefs.getString(KEY_MATRIC_NUMBER, null)

  fun setMatricNumber(matric: String) {
    prefs.edit().putString(KEY_MATRIC_NUMBER, matric).apply()
  }

  fun setUserRole(role: UserRole) {
    prefs
      .edit()
      .putString(KEY_USER_ROLE, if (role == UserRole.STUDENT) "student" else "lecturer")
      .apply()
  }

  fun getUserRole(): UserRole? {
    return prefs.getString(KEY_USER_ROLE, null)?.let { role ->
      if (role == "student") UserRole.STUDENT else UserRole.LECTURER
    }
  }

  fun isFreshInstall(): Boolean {
    return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false) == false &&
      prefs.getString(KEY_MATRIC_NUMBER, null) == null
  }

  fun clear() {
    prefs.edit().clear().apply()
  }
}
