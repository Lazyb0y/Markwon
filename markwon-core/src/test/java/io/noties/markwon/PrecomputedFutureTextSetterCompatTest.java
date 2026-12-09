package io.noties.markwon;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;

import androidx.appcompat.widget.AppCompatTextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// API 36 with native graphics, so PrecomputedText works as on a device.
@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrecomputedFutureTextSetterCompatTest {

    private final Context context = RuntimeEnvironment.getApplication();

    // computes the text right away, the TextView still sets it only when it is read or measured
    private final Markwon markwon = Markwon.builder(context)
            .textSetter(PrecomputedFutureTextSetterCompat.create(Runnable::run))
            .build();

    @Test
    public void text_set() {
        final AppCompatTextView textView = new AppCompatTextView(context);
        markwon.setMarkdown(textView, "**bold** text");
        assertEquals("bold text", textView.getText().toString());
        assertTrue(textView.getMovementMethod() instanceof LinkMovementMethod);
    }

    @Test
    public void text_kept_when_read_while_the_text_view_sets_text() {
        // a TextWatcher, or accessibility, may read the text while the TextView sets it
        final AppCompatTextView textView = new AppCompatTextView(context);
        textView.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                textView.getText();
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        markwon.setMarkdown(textView, "**bold** text");
        assertEquals("bold text", textView.getText().toString());
        assertTrue(textView.getMovementMethod() instanceof LinkMovementMethod);
    }
}
