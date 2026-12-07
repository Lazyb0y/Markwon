package io.noties.markwon.app

import io.noties.markwon.app.utils.UpdateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The update check reads GitHub's list of releases, newest first
class UpdateUtilsTest {

    private fun release(tag: String, vararg assets: String) = """
        {"tag_name": "$tag", "assets": [${assets.joinToString { """{"name": "$it", "browser_download_url": "https://example.invalid/$tag/$it"}""" }}]}
    """

    @Test
    fun newest_sample_release_with_the_apk() {
        val json = "[" + listOf(
            release("v5.0.0", "core.aar"),
            release("sample-abc1234", "markwon-sample.apk"),
            release("sample-0001111", "markwon-sample.apk"),
        ).joinToString() + "]"
        val found = UpdateUtils.latestSampleRelease(json)!!
        assertEquals("abc1234", found.revision)
        assertEquals("https://example.invalid/sample-abc1234/markwon-sample.apk", found.apkUrl)
    }

    @Test
    fun sample_release_without_the_apk_is_skipped() {
        val json = "[" + listOf(
            release("sample-abc1234", "notes.txt"),
            release("sample-0001111", "markwon-sample.apk"),
        ).joinToString() + "]"
        assertEquals("0001111", UpdateUtils.latestSampleRelease(json)!!.revision)
    }

    @Test
    fun no_sample_release() {
        assertNull(UpdateUtils.latestSampleRelease("[]"))
        assertNull(UpdateUtils.latestSampleRelease("[" + release("v5.0.0") + "]"))
    }

    @Test
    fun same_commit_is_no_update() {
        val release = UpdateUtils.SampleRelease("abc1234", "url")
        assertTrue(UpdateUtils.result(release, "abc1234") is UpdateUtils.Result.NoUpdate)
        // short hashes can differ in length
        assertTrue(UpdateUtils.result(release, "abc12345") is UpdateUtils.Result.NoUpdate)
        assertTrue(UpdateUtils.result(UpdateUtils.SampleRelease("abc12345", "url"), "abc1234") is UpdateUtils.Result.NoUpdate)
    }

    @Test
    fun other_commit_is_an_update() {
        val result = UpdateUtils.result(UpdateUtils.SampleRelease("abc1234", "url"), "def5678")
        assertTrue(result is UpdateUtils.Result.UpdateAvailable)
        assertEquals("abc1234", (result as UpdateUtils.Result.UpdateAvailable).revision)
        assertEquals("url", result.url)
    }

    @Test
    fun no_release_is_an_error() {
        assertTrue(UpdateUtils.result(null, "abc1234") is UpdateUtils.Result.Error)
    }
}
