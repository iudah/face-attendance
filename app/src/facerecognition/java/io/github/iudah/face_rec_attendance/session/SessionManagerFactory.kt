package io.github.iudah.face_rec_attendance.session

import android.content.Context

fun createImpl(context: Context): SessionManager = FaceRecSessionManager()
