package io.noties.markwon.app.sample

import android.os.Build
import android.os.Bundle
import android.view.Window
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import io.noties.debug.Debug
import io.noties.markwon.app.App
import io.noties.markwon.app.sample.ui.SampleFragment
import io.noties.markwon.app.sample.ui.SampleListFragment
import io.noties.markwon.app.samples.notification.shared.NotificationUtils

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            initBackCallback()
        }

        if (supportFragmentManager.findFragmentById(Window.ID_ANDROID_CONTENT) == null) {

            supportFragmentManager.beginTransaction()
                    .add(Window.ID_ANDROID_CONTENT, SampleListFragment.init())
                    .commitNowAllowingStateLoss()

            // process deeplink if we are not restored
            val deeplink = Deeplink.parse(intent.data)

            val deepLinkFragment: Fragment? = if (deeplink != null) {
                when (deeplink) {
                    is Deeplink.Sample -> App.sampleManager.sample(deeplink.id)
                            ?.let { SampleFragment.init(it) }
                    is Deeplink.Search -> SampleListFragment.init(deeplink.search)
                }
            } else null

            if (deepLinkFragment != null) {
                supportFragmentManager.beginTransaction()
                        .replace(Window.ID_ANDROID_CONTENT, deepLinkFragment)
                        .addToBackStack(null)
                        .commit()
            }
        }
    }

    // With predictive back (the default from targetSdk 36) the system doesn't call onBackPressed(),
    // so this callback goes back from a sample to the list. It's registered only while there's a
    // screen to go back to, so on the list the system can animate back to the home screen.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun initBackCallback() {
        val fragmentManager = supportFragmentManager
        val callback = OnBackInvokedCallback { fragmentManager.popBackStack() }
        val update = {
            if (fragmentManager.backStackEntryCount > 0) {
                onBackInvokedDispatcher.registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        callback
                )
            } else {
                onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
            }
        }
        fragmentManager.addOnBackStackChangedListener { update() }
        update()
    }

    override fun onRequestPermissionsResult(
            requestCode: Int,
            permissions: Array<String>,
            grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        // the notification samples ask for the notification permission
        NotificationUtils.onRequestPermissionsResult(this, requestCode, grantResults)
    }
}