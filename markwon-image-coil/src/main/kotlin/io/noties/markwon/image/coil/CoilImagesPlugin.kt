package io.noties.markwon.image.coil

import android.content.Context
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.text.Spanned
import android.widget.TextView
import coil3.Image
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.target.Target
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.AsyncDrawableLoader
import io.noties.markwon.image.AsyncDrawableScheduler
import io.noties.markwon.image.DrawableUtils
import io.noties.markwon.image.ImageSpanFactory
import java.util.concurrent.atomic.AtomicBoolean
import org.commonmark.node.Image as ImageNode

/**
 * Loads images with Coil 3 (since $SNAPSHOT;). To load images over the network, Coil needs a
 * network artifact, for example `io.coil-kt.coil3:coil-network-okhttp`.
 *
 * @author Tyler Wong
 * @since 4.2.0
 */
open class CoilImagesPlugin internal constructor(
    coilStore: CoilStore,
    imageLoader: ImageLoader,
) : AbstractMarkwonPlugin() {

    interface CoilStore {

        fun load(drawable: AsyncDrawable): ImageRequest

        fun cancel(disposable: Disposable)
    }

    companion object {

        /**
         * Uses Coil's singleton image loader, which needs the `io.coil-kt.coil3:coil` artifact.
         */
        @JvmStatic
        fun create(context: Context): CoilImagesPlugin =
            create(context, SingletonImageLoader.get(context))

        @JvmStatic
        fun create(context: Context, imageLoader: ImageLoader): CoilImagesPlugin =
            create(object : CoilStore {
                override fun load(drawable: AsyncDrawable): ImageRequest =
                    ImageRequest.Builder(context)
                        .data(drawable.destination)
                        .build()

                override fun cancel(disposable: Disposable) {
                    disposable.dispose()
                }
            }, imageLoader)

        @JvmStatic
        fun create(coilStore: CoilStore, imageLoader: ImageLoader): CoilImagesPlugin =
            CoilImagesPlugin(coilStore, imageLoader)
    }

    private val coilAsyncDrawableLoader = CoilAsyncDrawableLoader(coilStore, imageLoader)

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        builder.setFactory(ImageNode::class.java, ImageSpanFactory())
    }

    override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
        builder.asyncDrawableLoader(coilAsyncDrawableLoader)
    }

    override fun beforeSetText(textView: TextView, markdown: Spanned) {
        AsyncDrawableScheduler.unschedule(textView)
    }

    override fun afterSetText(textView: TextView) {
        AsyncDrawableScheduler.schedule(textView)
    }

    private class CoilAsyncDrawableLoader(
        private val coilStore: CoilStore,
        private val imageLoader: ImageLoader,
    ) : AsyncDrawableLoader() {

        private val cache = HashMap<AsyncDrawable, Disposable>(2)

        override fun load(drawable: AsyncDrawable) {
            val loaded = AtomicBoolean(false)
            val storeRequest = coilStore.load(drawable)
            val target = AsyncDrawableTarget(drawable, loaded, storeRequest.context.resources)
            val request = storeRequest.newBuilder()
                .target(target)
                .build()
            // @since 4.5.1 execute can return result _before_ disposable is created,
            //  thus `execute` would finish before we put disposable in cache (and thus result is
            //  not delivered)
            val disposable = imageLoader.enqueue(request)
            // if flag was not set, then job is running (else - finished before we got here)
            if (!loaded.get()) {
                // mark flag
                loaded.set(true)
                cache[drawable] = disposable
            }
        }

        override fun cancel(drawable: AsyncDrawable) {
            cache.remove(drawable)?.let { coilStore.cancel(it) }
        }

        override fun placeholder(drawable: AsyncDrawable): Drawable? = null

        private inner class AsyncDrawableTarget(
            private val drawable: AsyncDrawable,
            private val loaded: AtomicBoolean,
            private val resources: Resources,
        ) : Target {

            override fun onSuccess(result: Image) {
                // @since 4.5.1 check finished flag (result can be delivered _before_ disposable is created)
                if (cache.remove(drawable) != null || !loaded.get()) {
                    // mark
                    loaded.set(true)
                    if (drawable.isAttached) {
                        show(result)
                    }
                }
            }

            override fun onStart(placeholder: Image?) {
                if (placeholder != null && drawable.isAttached) {
                    show(placeholder)
                }
            }

            override fun onError(error: Image?) {
                if (cache.remove(drawable) != null) {
                    if (error != null && drawable.isAttached) {
                        show(error)
                    }
                }
            }

            private fun show(image: Image) {
                val result = image.asDrawable(resources)
                DrawableUtils.applyIntrinsicBoundsIfEmpty(result)
                drawable.setResult(result)
            }
        }
    }
}
