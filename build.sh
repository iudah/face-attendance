#!/usr/bin/sh
echo "Building Android app"
gradle -Pandroid.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/35.0.0/aapt2 -PAPP_ID=io.github.iudah.face_rec_attendance -PGAME_NAME=face_rec_attendance assembleFacerecognitionDebug assembleThreefaDebug
# gradle -Pandroid.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/35.0.0/aapt2 -PAPP_ID=io.github.iudah.face_rec_attendance -PGAME_NAME=face_rec_attendance assembleFacerecognitionDebug
#cd -
