package com.lyrecho.app

import android.app.Application
import com.lyrecho.app.data.db.AppDatabase
import com.lyrecho.app.data.store.SettingsStore

/**
 * 应用入口
 *
 * 职责：
 * 1. 初始化全局单例（数据库、设置存储）
 * 2. 暴露 [database] 与 [settings] 供 ViewModel 使用
 *
 * 注意：遵循 Android 最佳实践，不在 Application 中做耗时操作；
 *      sherpa-onnx 模型采用懒加载，不在此处预热。
 */
class LyrEchoApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        @Volatile
        private var instance: LyrEchoApp? = null

        fun get(): LyrEchoApp =
            instance ?: throw IllegalStateException("LyrEchoApp 尚未初始化")
    }
}
