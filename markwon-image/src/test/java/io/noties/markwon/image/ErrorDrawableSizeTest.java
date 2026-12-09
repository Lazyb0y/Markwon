package io.noties.markwon.image;

import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.os.Looper;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.robolectric.Shadows.shadowOf;

// The error handler's drawable keeps the bounds it is given, as a placeholder does: the size of
// the image, such as a width of 100%, is the image's own. One without bounds is sized as the
// image would be. Before, an error drawable with bounds was sized as the image too.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class ErrorDrawableSizeTest {

    private static final int WIDTH = 500;

    @Test
    public void error_drawable_with_bounds_keeps_them() {
        final Drawable error = drawable();
        error.setBounds(0, 0, 48, 48);

        final AsyncDrawable drawable = loadWithError(error);

        assertEquals(error, drawable.getResult());
        assertEquals(new Rect(0, 0, 48, 48), drawable.getBounds());
        assertEquals(new Rect(0, 0, 48, 48), error.getBounds());
    }

    @Test
    public void error_drawable_without_bounds_sized_as_the_image() {
        final Drawable error = drawable();

        final AsyncDrawable drawable = loadWithError(error);

        assertEquals(error, drawable.getResult());
        assertEquals(new Rect(0, 0, WIDTH, WIDTH), drawable.getBounds());
    }

    // an image 100% wide, whose loading fails: no scheme handler for its destination
    @NonNull
    private static AsyncDrawable loadWithError(@NonNull Drawable error) {
        final AsyncDrawableLoaderBuilder builder = new AsyncDrawableLoaderBuilder();
        builder.executorService(new DirectExecutorService());
        builder.errorHandler((url, throwable) -> error);
        final AsyncDrawableLoader loader = builder.build();

        final AsyncDrawable drawable = new AsyncDrawable(
                "none://image",
                loader,
                new ImageSizeResolverDef(),
                new ImageSize(new ImageSize.Dimension(100F, "%"), null));
        drawable.initWithKnownDimensions(WIDTH, 16F);
        drawable.setCallback2(mock(Drawable.Callback.class));

        shadowOf(Looper.getMainLooper()).idle();
        return drawable;
    }

    // 48 by 48 px by its intrinsic size
    @NonNull
    private static Drawable drawable() {
        final ShapeDrawable drawable = new ShapeDrawable();
        drawable.setIntrinsicWidth(48);
        drawable.setIntrinsicHeight(48);
        return drawable;
    }

    private static class DirectExecutorService extends AbstractExecutorService {

        @Override
        public void execute(@NonNull Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
        }

        @NonNull
        @Override
        public List<Runnable> shutdownNow() {
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, @NonNull TimeUnit unit) {
            return true;
        }
    }
}
