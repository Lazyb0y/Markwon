package io.noties.markwon.app.utils

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.noties.markwon.app.App
import io.noties.markwon.app.BuildConfig
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * Looks for a newer sample app in the GitHub Releases of [BuildConfig.RELEASE_REPOSITORY]: the
 * newest release tagged `sample-<commit>` with a `markwon-sample.apk`, made by the Sample release
 * workflow.
 */
object UpdateUtils {

    sealed class Result {
        class UpdateAvailable(val revision: String, val url: String) : Result()
        object NoUpdate : Result()
        class Error(val throwable: Throwable) : Result()
    }

    class SampleRelease(val revision: String, val apkUrl: String)

    private const val TAG_PREFIX = "sample-"
    private const val APK_NAME = "markwon-sample.apk"

    private const val releasesUrl =
        "https://api.github.com/repos/${BuildConfig.RELEASE_REPOSITORY}/releases?per_page=30"

    fun checkForUpdate(updateAction: (Result) -> Unit): Cancellable {
        var action: ((Result) -> Unit)? = updateAction

        val future = App.executorService
                .submit {
                    val request = Request.Builder()
                            .get()
                            .url(releasesUrl)
                            .header("Accept", "application/vnd.github+json")
                            .build()
                    OkHttpClient().newCall(request).enqueue(object : Callback {
                        override fun onFailure(call: Call, e: IOException) {
                            action?.invoke(Result.Error(e))
                        }

                        override fun onResponse(call: Call, response: Response) {
                            try {
                                response.use {
                                    if (!it.isSuccessful) {
                                        throw IOException("GitHub answered ${it.code} for $releasesUrl")
                                    }
                                    action?.invoke(result(latestSampleRelease(it.body.string()), BuildConfig.GIT_SHA))
                                }
                            } catch (e: Exception) {
                                action?.invoke(Result.Error(e))
                            }
                        }
                    })
                }

        return object : Cancellable {
            override val isCancelled: Boolean
                get() = future.isDone

            override fun cancel() {
                action = null
                future.cancel(true)
            }
        }
    }

    /**
     * The newest sample release in the JSON of GitHub's list of releases, which lists the newest
     * first, or null when there is none.
     */
    fun latestSampleRelease(json: String): SampleRelease? = JsonParser.parseString(json).asJsonArray
            .asSequence()
            .map { it.asJsonObject }
            .mapNotNull { release ->
                val tag = release.string("tag_name") ?: return@mapNotNull null
                if (!tag.startsWith(TAG_PREFIX)) return@mapNotNull null
                val apk = release.getAsJsonArray("assets")
                        ?.map { it.asJsonObject }
                        ?.firstOrNull { it.string("name") == APK_NAME }
                        ?.string("browser_download_url")
                        ?: return@mapNotNull null
                SampleRelease(tag.removePrefix(TAG_PREFIX), apk)
            }
            .firstOrNull()

    /**
     * Compares the release with the app's own commit. Short commit hashes can differ in length,
     * so one only has to start with the other.
     */
    fun result(release: SampleRelease?, currentRevision: String): Result = when {
        release == null -> Result.Error(
                IOException("${BuildConfig.RELEASE_REPOSITORY} has no sample release with $APK_NAME"))
        release.revision.startsWith(currentRevision) || currentRevision.startsWith(release.revision) -> Result.NoUpdate
        else -> Result.UpdateAvailable(release.revision, release.apkUrl)
    }

    private fun JsonObject.string(name: String): String? =
            get(name)?.takeUnless(JsonElement::isJsonNull)?.asString
}
