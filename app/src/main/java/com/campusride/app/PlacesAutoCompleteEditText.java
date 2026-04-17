package com.campusride.app;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;

public class PlacesAutoCompleteEditText extends AppCompatEditText {

    private PlacesAutoCompleteHelper helper;

    public PlacesAutoCompleteEditText(Context context) {
        super(context);
        init();
    }

    public PlacesAutoCompleteEditText(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PlacesAutoCompleteEditText(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setFocusable(true);
        setClickable(true);
        setCursorVisible(false);
        setShowSoftInputOnFocus(false);

        setOnClickListener(v -> launchAutocomplete());
        setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                launchAutocomplete();
            }
        });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        AppCompatActivity activity = PlacesAutoCompleteHelper.resolveActivity(getContext());
        if (activity != null && helper == null) {
            helper = new PlacesAutoCompleteHelper(activity, this);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (helper != null) {
            helper.unregister();
            helper = null;
        }

        super.onDetachedFromWindow();
    }

    private void launchAutocomplete() {
        if (helper != null) {
            helper.launchAutocomplete();
        }
    }
}
