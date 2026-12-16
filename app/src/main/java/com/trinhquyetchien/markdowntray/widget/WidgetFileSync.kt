package com.trinhquyetchien.markdowntray.widget

import android.content.Context
import android.content.SharedPreferences
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import java.io.File

/** Keeps visible widgets fresh while the app process is alive; Android's periodic update is the fallback. */
internal object WidgetFileSync {
    private data class Watch(val path: String, val observer: FileObserver, val callback: Runnable)
    private val handler = Handler(Looper.getMainLooper())
    private val watches = mutableMapOf<Pair<WidgetKind, String>, Watch>()
    private val activeKinds = mutableSetOf<WidgetKind>()
    private var preferences: SharedPreferences? = null
    private var preferenceListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    @Synchronized
    fun watch(context: Context, kind: WidgetKind, file: File, slot: String = "main") {
        activeKinds.add(kind)
        if (preferences == null) {
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences("markdown_tray_prefs", Context.MODE_PRIVATE)
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                handler.post { activeKinds.toList().forEach { WidgetRenderer.updateAll(appContext, it) } }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            preferences = prefs
            preferenceListener = listener
        }
        val path = file.absolutePath
        val key = kind to slot
        if (watches[key]?.path == path) return
        watches.remove(key)?.let {
            handler.removeCallbacks(it.callback)
            it.observer.stopWatching()
        }
        val directory = generateSequence(file.parentFile) { it.parentFile }.firstOrNull { it.isDirectory } ?: return
        val watchedName = file.relativeTo(directory).path.substringBefore(File.separatorChar)
        val appContext = context.applicationContext
        val callback = Runnable { WidgetRenderer.updateAll(appContext, kind) }
        @Suppress("DEPRECATION")
        val observer = object : FileObserver(
            directory.absolutePath,
            CLOSE_WRITE or CREATE or DELETE or MOVED_TO or MOVED_FROM
        ) {
            override fun onEvent(event: Int, changedPath: String?) {
                if (changedPath == watchedName) {
                    handler.removeCallbacks(callback)
                    handler.postDelayed(callback, 300)
                }
            }
        }
        observer.startWatching()
        watches[key] = Watch(path, observer, callback)
    }

    @Synchronized
    fun stop(kind: WidgetKind) {
        activeKinds.remove(kind)
        watches.keys.filter { it.first == kind }.forEach { key ->
            watches.remove(key)?.let {
                handler.removeCallbacks(it.callback)
                it.observer.stopWatching()
            }
        }
        if (activeKinds.isEmpty()) {
            preferenceListener?.let { preferences?.unregisterOnSharedPreferenceChangeListener(it) }
            preferenceListener = null
            preferences = null
        }
    }
}
