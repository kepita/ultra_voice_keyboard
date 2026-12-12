package dev.notune.transcribe;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;

/**
 * The Big keys settings: on or off, the size, AZERTY or QWERTY, how keys
 * type, where the keyboard opens, and the speak screen's quick replies,
 * favourite emoji and Read key. Set up once, for whoever uses the phone;
 * the keyboard picks the changes up the next time it opens.
 */
public class BigKeysActivity extends AppCompatActivity {

    /** Longest quick reply: it has to fit a key. */
    private static final int REPLY_MAX = 24;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_big_keys);

        MaterialSwitch on = findViewById(R.id.switch_big_keys);
        View options = findViewById(R.id.big_keys_options);
        View speakCard = findViewById(R.id.card_big_speak);
        on.setChecked(BigKeysPrefs.isEnabled(this));
        options.setVisibility(on.isChecked() ? View.VISIBLE : View.GONE);
        speakCard.setVisibility(on.isChecked() ? View.VISIBLE : View.GONE);
        on.setOnCheckedChangeListener((b, checked) -> {
            BigKeysPrefs.setEnabled(this, checked);
            options.setVisibility(checked ? View.VISIBLE : View.GONE);
            speakCard.setVisibility(checked ? View.VISIBLE : View.GONE);
        });

        MaterialButtonToggleGroup size = findViewById(R.id.toggle_big_size);
        size.check(BigKeysPrefs.isExtraLarge(this) ? R.id.btn_big_extra : R.id.btn_big_large);
        size.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) BigKeysPrefs.setExtraLarge(this, id == R.id.btn_big_extra);
        });

        MaterialButtonToggleGroup letters = findViewById(R.id.toggle_big_letters);
        letters.check(BigKeysPrefs.isQwerty(this) ? R.id.btn_big_qwerty : R.id.btn_big_azerty);
        letters.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) BigKeysPrefs.setQwerty(this, id == R.id.btn_big_qwerty);
        });

        MaterialSwitch lift = findViewById(R.id.switch_big_lift);
        lift.setChecked(BigKeysPrefs.liftToType(this));
        lift.setOnCheckedChangeListener((b, checked) -> BigKeysPrefs.setLiftToType(this, checked));

        MaterialSwitch startSpeak = findViewById(R.id.switch_big_start_speak);
        startSpeak.setChecked(BigKeysPrefs.startOnSpeak(this));
        startSpeak.setOnCheckedChangeListener((b, checked) -> BigKeysPrefs.setStartOnSpeak(this, checked));

        MaterialSwitch read = findViewById(R.id.switch_big_read);
        read.setChecked(BigKeysPrefs.readAloud(this));
        read.setOnCheckedChangeListener((b, checked) -> BigKeysPrefs.setReadAloud(this, checked));

        buildReplies(findViewById(R.id.big_replies));
        buildEmoji(findViewById(R.id.big_emoji));
    }

    /** Six fields; emptied, a field gives the suggested reply back. */
    private void buildReplies(LinearLayout box) {
        String[] replies = BigKeysPrefs.replies(this);
        String[] defaults = getResources().getStringArray(R.array.big_keys_default_replies);
        for (int i = 0; i < BigKeysPrefs.REPLY_COUNT; i++) {
            final int index = i;
            TextInputLayout field = new TextInputLayout(this, null,
                    com.google.android.material.R.attr.textInputOutlinedDenseStyle);
            field.setHint(getString(R.string.big_keys_reply_n, i + 1));
            if (i < defaults.length) field.setPlaceholderText(defaults[i]);
            TextInputEditText edit = new TextInputEditText(field.getContext());
            edit.setSingleLine(true);
            edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            edit.setFilters(new InputFilter[] {new InputFilter.LengthFilter(REPLY_MAX)});
            edit.setText(replies[i]);
            edit.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) { }

                @Override
                public void afterTextChanged(Editable s) {
                    BigKeysPrefs.setReply(BigKeysActivity.this, index, s.toString());
                }
            });
            field.addView(edit);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6,
                    getResources().getDisplayMetrics()));
            box.addView(field, params);
        }
    }

    /** Four buttons; a tap moves one to the next emoji the others don't show. */
    private void buildEmoji(LinearLayout box) {
        String[] emoji = BigKeysPrefs.emoji(this);
        for (int i = 0; i < emoji.length; i++) {
            final int index = i;
            MaterialButton button = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setText(emoji[i]);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
            button.setContentDescription(getString(R.string.big_keys_emoji_n, i + 1) + ": " + emoji[i]);
            button.setOnClickListener(v -> {
                String[] now = BigKeysPrefs.emoji(this);
                java.util.List<String> choices = Arrays.asList(BigKeysPrefs.EMOJI_CHOICES);
                int n = choices.indexOf(now[index]);
                String next;
                do {
                    n = (n + 1) % choices.size();
                    next = choices.get(n);
                } while (isTaken(now, index, next));
                BigKeysPrefs.setEmoji(this, index, next);
                button.setText(next);
                button.setContentDescription(getString(R.string.big_keys_emoji_n, index + 1) + ": " + next);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) params.setMarginStart(Math.round(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics())));
            box.addView(button, params);
        }
    }

    private static boolean isTaken(String[] emoji, int except, String candidate) {
        for (int i = 0; i < emoji.length; i++) {
            if (i != except && emoji[i].equals(candidate)) return true;
        }
        return false;
    }
}
