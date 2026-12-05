package com.example.travel_planning.repository

import android.content.Context
import com.example.travel_planning.utils.AtomicFiles
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InstallationIdStore @Inject constructor(@ApplicationContext context: Context) {
    private val file = File(context.noBackupFilesDir, "personalization-installation-id")

    @Synchronized
    fun getOrCreate(): String {
        if (file.exists() || File(file.path + ".bak").exists()) {
            return AtomicFiles.read(file)
        }
        return UUID.randomUUID().toString().also { AtomicFiles.write(file, it) }
    }
}
