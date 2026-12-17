package com.rork.ballsurge.services

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory
import com.rork.ballsurge.data.ShareHelper

/**
 * Policy-compliant Google Play In-App Review helper.
 * - Uses official Play Core ReviewManager API first.
 * - Falls back cleanly to Play Store app/web listing if requested directly or unavailable.
 * - Never gates or incentivizes reviews.
 */
object ReviewHelper {

    fun launchInAppReview(activity: Activity?, fallbackContext: Context, onComplete: () -> Unit = {}) {
        if (activity == null) {
            openPlayStoreListing(fallbackContext)
            onComplete()
            return
        }
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    manager.launchReviewFlow(activity, reviewInfo)
                        .addOnCompleteListener {
                            onComplete()
                        }
                } else {
                    openPlayStoreListing(activity)
                    onComplete()
                }
            }
        }.onFailure {
            openPlayStoreListing(fallbackContext)
            onComplete()
        }
    }

    fun openPlayStoreListing(context: Context) {
        val pkg = context.packageName
        val openedMarket = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        if (!openedMarket) {
            runCatching {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse(ShareHelper.PLAY_STORE_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
            }
        }
    }
}
