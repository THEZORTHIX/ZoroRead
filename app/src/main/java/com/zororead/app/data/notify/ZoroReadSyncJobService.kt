package com.zororead.app.data.notify

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.zororead.app.ZoroReadApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Lightweight periodic background sync (15-min JobScheduler, zero extra dependencies)
 * that checks Supabase for incoming DMs, follow requests, and book drops.
 */
class ZoroReadSyncJobService : JobService() {
    private var job: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = applicationContext as? ZoroReadApp ?: return false
        val p = app.prefs.state.value
        if (!p.isSupabaseReady) {
            return false
        }
        job = CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val baseUrl = p.activeSupabaseUrl
                val key = p.activeSupabaseKey
                val myDevice = p.deviceId
                val myPrefix = myDevice.take(12)
                val myName = p.chatDisplayName
                val readState = app.readState

                // 1. Incoming follow requests
                val reqs = app.social.fetchIncomingRequests(baseUrl, key, myDevice)
                reqs.forEach { req ->
                    if (!readState.wasFollowNotified(req.id)) {
                        readState.markFollowNotified(req.id)
                        ZoroReadNotifier.notifyFollowRequest(
                            this@ZoroReadSyncJobService,
                            req.id,
                            req.followerName,
                            req.followerHandle
                        )
                    }
                }

                // 2. Incoming temporary book drops
                val drops = app.bookTransfer.fetchIncoming(baseUrl, key, p.userHandle)
                drops.forEach { drop ->
                    if (!readState.wasDropNotified(drop.id)) {
                        readState.markDropNotified(drop.id)
                        ZoroReadNotifier.notifyBookDrop(
                            this@ZoroReadSyncJobService,
                            drop.id,
                            drop.senderName,
                            drop.title,
                            drop.format
                        )
                    }
                }

                // 3. Recent incoming direct messages
                val since = readState.getLastNotifiedMsgAt()
                val recent = app.supabase.fetchRecentMessagesSince(baseUrl, key, since, limit = 30)
                    .getOrNull().orEmpty()
                if (recent.isNotEmpty()) {
                    var maxTs = since
                    recent.sortedBy { it.createdAt }.forEach { msg ->
                        if (msg.createdAt > maxTs) maxTs = msg.createdAt
                        val isDmForMe = msg.roomId.startsWith("dm-") && msg.roomId.contains(myPrefix)
                        val isFromOther = !msg.author.equals(myName, ignoreCase = true)
                        if (isDmForMe && isFromOther && !msg.isSystemEvent) {
                            app.database.bookDao().upsertMessage(msg)
                            ZoroReadNotifier.notifyMessage(
                                this@ZoroReadSyncJobService,
                                msg.roomId,
                                msg.roomTitle,
                                msg.author,
                                if (msg.isSpoiler) "Spoiler message" else msg.text
                            )
                        }
                    }
                    readState.setLastNotifiedMsgAt(maxTs)
                }
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        job?.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 4201
        private const val INTERVAL_MS = 15L * 60L * 1000L

        fun schedule(context: Context) {
            runCatching {
                val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                val existing = scheduler.allPendingJobs.any { it.id == JOB_ID }
                if (existing) return
                val info = JobInfo.Builder(
                    JOB_ID,
                    ComponentName(context, ZoroReadSyncJobService::class.java)
                )
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(INTERVAL_MS)
                    .build()
                scheduler.schedule(info)
            }
        }
    }
}
