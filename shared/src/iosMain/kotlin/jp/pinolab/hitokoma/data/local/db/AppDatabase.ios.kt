package jp.pinolab.hitokoma.data.local.db

import androidx.room.Room
import androidx.room.RoomDatabase
import jp.pinolab.hitokoma.core.file.IosPaths

fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> =
    Room.databaseBuilder<AppDatabase>(name = "${IosPaths.baseDirectory}/$DATABASE_NAME")
