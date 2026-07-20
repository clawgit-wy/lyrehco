package com.lyrecho.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.lyrecho.app.data.db.dao.RecordingDao
import com.lyrecho.app.data.db.dao.SongDao
import com.lyrecho.app.data.db.dao.VocabDao
import com.lyrecho.app.data.db.dao.WordScoreDao
import com.lyrecho.app.data.db.dao.WorkDao
import com.lyrecho.app.data.db.entity.RecordingEntity
import com.lyrecho.app.data.db.entity.SongEntity
import com.lyrecho.app.data.db.entity.VocabEntity
import com.lyrecho.app.data.db.entity.WordScoreEntity
import com.lyrecho.app.data.db.entity.WorkEntity

/**
 * 应用本地数据库
 *
 * - 文件位置：/data/data/com.lyrecho.app/files/db/lyrecho.sqlite
 * - 5 张表对齐 design-spec.md §7.2
 * - 使用单例模式，避免重复打开
 */
@Database(
    entities = [
        SongEntity::class,
        VocabEntity::class,
        WorkEntity::class,
        RecordingEntity::class,
        WordScoreEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun vocabDao(): VocabDao
    abstract fun workDao(): WorkDao
    abstract fun recordingDao(): RecordingDao
    abstract fun wordScoreDao(): WordScoreDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "lyrecho.sqlite"
            )
                .fallbackToDestructiveMigration()
                .build()

        /** 仅供测试使用：内存数据库 */
        fun buildInMemory(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
    }
}
