package com.lyrecho.app.data.repo

import android.content.Context
import android.util.Log
import com.lyrecho.app.data.db.dao.SongDao
import com.lyrecho.app.data.db.entity.SongEntity
import com.lyrecho.app.data.fs.SongPackageScanner
import kotlinx.coroutines.flow.Flow

/**
 * 曲库数据仓库
 *
 * 职责：
 * 1. 提供 [SongEntity] 列表的 Flow 订阅
 * 2. 触发本地歌曲包扫描（从 Download/LyrEcho/ 加载）
 * 3. 桥接 [SongPackageScanner] 与 [SongDao]，将文件路径写入数据库
 */
class SongRepository(
    private val songDao: SongDao,
    private val context: Context,
) {

    fun observeAll(): Flow<List<SongEntity>> = songDao.observeAll()

    suspend fun getById(id: String): SongEntity? = songDao.getById(id)

    fun observeById(id: String): Flow<SongEntity?> = songDao.observeById(id)

    /** 扫描本地歌曲包，写入数据库 */
    suspend fun scanLocalPackages() {
        val scanner = SongPackageScanner(context)
        val packages = scanner.scan()
        Log.i(TAG, "scanLocalPackages: scanned ${packages.size} packages")
        packages.forEach { pkg ->
            Log.i(
                TAG,
                "  pkg: folder=${pkg.folderName}, original=${pkg.originalPath}, " +
                    "lyrics=${pkg.lyricsPath}, inst=${pkg.instrumentalPath}"
            )
        }
        if (packages.isEmpty()) return

        val entities = packages.map { pkg ->
            SongEntity(
                id = pkg.folderName,
                title = pkg.meta?.title ?: pkg.folderName,
                artist = pkg.meta?.artist,
                folderPath = pkg.folderPath,
                originalPath = pkg.originalPath,
                instrumentalPath = pkg.instrumentalPath,
                lyricsPath = pkg.lyricsPath,
            )
        }
        songDao.upsertAll(entities)
        Log.i(TAG, "scanLocalPackages: upserted ${entities.size} entities")
    }

    suspend fun updateHighScoreIfHigher(songId: String, score: Float) {
        songDao.updateHighScoreIfHigher(songId, score)
    }

    /** 更新歌曲时长（ExoPlayer 准备完成后由 ViewModel 写回） */
    suspend fun updateDuration(songId: String, durationMs: Long) {
        val song = songDao.getById(songId) ?: return
        if (song.durationMs == 0L && durationMs > 0) {
            songDao.update(song.copy(durationMs = durationMs))
        }
    }

    companion object {
        private const val TAG = "LyrEcho/SongRepo"
    }
}
