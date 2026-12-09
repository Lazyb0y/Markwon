package io.noties.markwon.core;

import android.graphics.Typeface;

import androidx.annotation.NonNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;

// MarkwonTheme.builder(theme) starts a builder with every value of the theme
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
public class MarkwonThemeTest {

    @Test
    public void builder_copies_code_block_typeface_and_text_size() {
        final Typeface typeface = mock(Typeface.class);
        final MarkwonTheme copy = MarkwonTheme.builder(
                MarkwonTheme.emptyBuilder()
                        .codeBlockTypeface(typeface)
                        .codeBlockTextSize(40)
                        .build()).build();
        assertSame(typeface, copy.codeBlockTypeface);
        assertEquals(40, copy.codeBlockTextSize);
    }

    @Test
    public void builder_copies_every_value() throws Exception {
        final List<Field> fields = builderFields();
        assertFalse(fields.isEmpty());

        // a value for each field that differs from the one a new builder has
        final MarkwonTheme.Builder builder = MarkwonTheme.emptyBuilder();
        for (int i = 0; i < fields.size(); i++) {
            final Field field = fields.get(i);
            field.set(builder, valueOf(field, i, builder));
        }

        final MarkwonTheme.Builder copy = MarkwonTheme.builder(builder.build());
        for (Field field : fields) {
            assertEquals(field.getName(), field.get(builder), field.get(copy));
        }
    }

    @NonNull
    private static List<Field> builderFields() {
        final List<Field> fields = new ArrayList<>();
        for (Field field : MarkwonTheme.Builder.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                continue;
            }
            field.setAccessible(true);
            fields.add(field);
        }
        return fields;
    }

    @NonNull
    private static Object valueOf(
            @NonNull Field field,
            int index,
            @NonNull MarkwonTheme.Builder builder) throws IllegalAccessException {
        final Class<?> type = field.getType();
        if (type == int.class) {
            return 1000 + index;
        }
        if (type == boolean.class) {
            return !field.getBoolean(builder);
        }
        if (type == Typeface.class) {
            return mock(Typeface.class);
        }
        if (type == float[].class) {
            return new float[]{index};
        }
        throw new AssertionError("No test value for " + field);
    }
}
