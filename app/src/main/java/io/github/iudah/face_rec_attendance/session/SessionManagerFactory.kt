package io.github.iudah.face_rec_attendance.session

import android.content.Context

object SessionManagerFactory {
  fun create(context: Context): SessionManager {
    return createImpl(context)
  }
}
