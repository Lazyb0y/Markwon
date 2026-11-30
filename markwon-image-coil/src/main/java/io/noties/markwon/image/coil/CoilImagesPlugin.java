package io.noties.markwon.image.coil;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.text.Spanned;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.commonmark.node.Image;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import coil3.ImageLoader;
import coil3.Image_androidKt;
import coil3.SingletonImageLoader;
import coil3.request.Disposable;
import coil3.request.ImageRequest;
import coil3.target.Target;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;
import io.noties.markwon.image.AsyncDrawableScheduler;
import io.noties.markwon.image.DrawableUtils;
import io.noties.markwon.image.ImageSpanFactory;

/**
 * Loads images with Coil 3 (since $SNAPSHOT;). To load images over the network, Coil needs a
 * network artifact, for example {@code io.coil-kt.coil3:coil-network-okhttp}.
 *
 * @author Tyler Wong
 * @since 4.2.0
 */
public class CoilImagesPlugin extends AbstractMarkwonPlugin {

    public interface CoilStore {

        @NonNull
        ImageRequest load(@NonNull AsyncDrawable drawable);

        void cancel(@NonNull Disposable disposable);
    }

    /**
     * Uses Coil's singleton image loader, which needs the {@code io.coil-kt.coil3:coil} artifact.
     */
    @NonNull
    public static CoilImagesPlugin create(@NonNull final Context context) {
        return create(context, SingletonImageLoader.get(context));
    }

    @NonNull
    public static CoilImagesPlugin create(@NonNull final Context context,
                                          @NonNull final ImageLoader imageLoader) {
        return create(new CoilStore() {
            @NonNull
            @Override
            public ImageRequest load(@NonNull AsyncDrawable drawable) {
                return new ImageRequest.Builder(context)
                        .data(drawable.getDestination())
                        .build();
            }

            @Override
            public void cancel(@NonNull Disposable disposable) {
                disposable.dispose();
            }
        }, imageLoader);
    }

    @NonNull
    public static CoilImagesPlugin create(@NonNull final CoilStore coilStore,
                                          @NonNull final ImageLoader imageLoader) {
        return new CoilImagesPlugin(coilStore, imageLoader);
    }

    private final CoilAsyncDrawableLoader coilAsyncDrawableLoader;

    @SuppressWarnings("WeakerAccess")
    CoilImagesPlugin(@NonNull CoilStore coilStore, @NonNull ImageLoader imageLoader) {
        this.coilAsyncDrawableLoader = new CoilAsyncDrawableLoader(coilStore, imageLoader);
    }

    @Override
    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
        builder.setFactory(Image.class, new ImageSpanFactory());
    }

    @Override
    public void configureConfiguration(@NonNull MarkwonConfiguration.Builder builder) {
        builder.asyncDrawableLoader(coilAsyncDrawableLoader);
    }

    @Override
    public void beforeSetText(@NonNull TextView textView, @NonNull Spanned markdown) {
        AsyncDrawableScheduler.unschedule(textView);
    }

    @Override
    public void afterSetText(@NonNull TextView textView) {
        AsyncDrawableScheduler.schedule(textView);
    }

    private static class CoilAsyncDrawableLoader extends AsyncDrawableLoader {

        private final CoilStore coilStore;
        private final ImageLoader imageLoader;
        private final Map<AsyncDrawable, Disposable> cache = new HashMap<>(2);

        CoilAsyncDrawableLoader(@NonNull CoilStore coilStore, @NonNull ImageLoader imageLoader) {
            this.coilStore = coilStore;
            this.imageLoader = imageLoader;
        }

        @Override
        public void load(@NonNull AsyncDrawable drawable) {
            final AtomicBoolean loaded = new AtomicBoolean(false);
            final ImageRequest storeRequest = coilStore.load(drawable);
            final Target target = new AsyncDrawableTarget(
                    drawable,
                    loaded,
                    storeRequest.getContext().getResources());
            final ImageRequest request = storeRequest.newBuilder()
                    .target(target)
                    .build();
            // @since 4.5.1 execute can return result _before_ disposable is created,
            //  thus `execute` would finish before we put disposable in cache (and thus result is
            //  not delivered)
            final Disposable disposable = imageLoader.enqueue(request);
            // if flag was not set, then job is running (else - finished before we got here)
            if (!loaded.get()) {
                // mark flag
                loaded.set(true);
                cache.put(drawable, disposable);
            }
        }

        @Override
        public void cancel(@NonNull AsyncDrawable drawable) {
            final Disposable disposable = cache.remove(drawable);
            if (disposable != null) {
                coilStore.cancel(disposable);
            }
        }

        @Nullable
        @Override
        public Drawable placeholder(@NonNull AsyncDrawable drawable) {
            return null;
        }

        private class AsyncDrawableTarget implements Target {

            private final AsyncDrawable drawable;
            private final AtomicBoolean loaded;
            private final Resources resources;

            private AsyncDrawableTarget(
                    @NonNull AsyncDrawable drawable,
                    @NonNull AtomicBoolean loaded,
                    @NonNull Resources resources) {
                this.drawable = drawable;
                this.loaded = loaded;
                this.resources = resources;
            }

            @Override
            public void onSuccess(@NonNull coil3.Image result) {
                // @since 4.5.1 check finished flag (result can be delivered _before_ disposable is created)
                if (cache.remove(drawable) != null
                        || !loaded.get()) {
                    // mark
                    loaded.set(true);
                    if (drawable.isAttached()) {
                        final Drawable loadedDrawable = Image_androidKt.asDrawable(result, resources);
                        DrawableUtils.applyIntrinsicBoundsIfEmpty(loadedDrawable);
                        drawable.setResult(loadedDrawable);
                    }
                }
            }

            @Override
            public void onStart(@Nullable coil3.Image placeholder) {
                if (placeholder != null && drawable.isAttached()) {
                    final Drawable placeholderDrawable = Image_androidKt.asDrawable(placeholder, resources);
                    DrawableUtils.applyIntrinsicBoundsIfEmpty(placeholderDrawable);
                    drawable.setResult(placeholderDrawable);
                }
            }

            @Override
            public void onError(@Nullable coil3.Image error) {
                if (cache.remove(drawable) != null) {
                    if (error != null && drawable.isAttached()) {
                        final Drawable errorDrawable = Image_androidKt.asDrawable(error, resources);
                        DrawableUtils.applyIntrinsicBoundsIfEmpty(errorDrawable);
                        drawable.setResult(errorDrawable);
                    }
                }
            }
        }
    }
}
