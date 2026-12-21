package com.example.desktop

import java.util.Properties

object DesktopAppInfo {
    val versionName: String
    val versionCode: Int

    init {
        val props = Properties()
        DesktopAppInfo::class.java.getResourceAsStream("/app-version.properties")?.use { stream ->
            props.load(stream)
        }
        versionName = props.getProperty("versionName") ?: "1.1.0"
        versionCode = props.getProperty("versionCode")?.toIntOrNull() ?: 2
    }
}
