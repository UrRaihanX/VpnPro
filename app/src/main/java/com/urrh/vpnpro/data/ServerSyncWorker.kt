package com.urrh.vpnpro.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ServerSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = try {
        val servers = ServerRepository().fetchServers()
        if (servers.isEmpty()) Result.retry() else Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}
