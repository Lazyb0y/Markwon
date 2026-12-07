package io.noties.markwon.image.coil;

import android.content.Context;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import coil3.ImageLoader;
import coil3.request.Disposable;
import coil3.request.ImageRequest;
import io.noties.markwon.Markwon;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

// The plugin is written in Kotlin; Java code uses it as before: static create methods, a store
// interface to implement, and a class to subclass.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE)
public class CoilImagesPluginJavaTest {

    @Test
    public void create_with_image_loader() {
        final Context context = RuntimeEnvironment.getApplication();
        final ImageLoader imageLoader = new ImageLoader.Builder(context).build();
        final CoilImagesPlugin plugin = CoilImagesPlugin.create(context, imageLoader);
        assertLoaderSet(context, plugin);
    }

    @Test
    public void create_with_store() {
        final Context context = RuntimeEnvironment.getApplication();
        final CoilImagesPlugin plugin = CoilImagesPlugin.create(new CoilImagesPlugin.CoilStore() {
            @NonNull
            @Override
            public ImageRequest load(@NonNull AsyncDrawable drawable) {
                return new ImageRequest.Builder(context).data(drawable.getDestination()).build();
            }

            @Override
            public void cancel(@NonNull Disposable disposable) {
                disposable.dispose();
            }
        }, new ImageLoader.Builder(context).build());
        assertLoaderSet(context, plugin);
    }

    @Test
    public void class_stays_open() {
        final Context context = RuntimeEnvironment.getApplication();
        final CoilImagesPlugin plugin = CoilImagesPlugin.create(context, new ImageLoader.Builder(context).build());
        // Java classes are open by default, Kotlin ones final: the plugin stays open for subclasses
        assertTrue(!java.lang.reflect.Modifier.isFinal(CoilImagesPlugin.class.getModifiers()));
        assertNotNull(plugin);
    }

    private static void assertLoaderSet(@NonNull Context context, @NonNull CoilImagesPlugin plugin) {
        final Markwon markwon = Markwon.builder(context).usePlugin(plugin).build();
        final AsyncDrawableLoader loader = markwon.configuration().asyncDrawableLoader();
        assertNotNull(loader);
        // the plugin's loader, not the default no-op one
        assertTrue(loader.getClass().getName().startsWith(CoilImagesPlugin.class.getName()));
    }
}
