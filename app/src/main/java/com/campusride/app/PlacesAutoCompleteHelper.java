package com.campusride.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.Autocomplete;
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode;

import java.util.Arrays;
import java.util.List;

public class PlacesAutoCompleteHelper {

    private static final String MAPS_API_KEY_METADATA = "com.google.android.geo.API_KEY";

    private final AppCompatActivity activity;
    private final EditText targetEditText;
    private ActivityResultLauncher<Intent> autocompleteLauncher;
    private boolean isLaunching;

    public PlacesAutoCompleteHelper(@NonNull AppCompatActivity activity, @NonNull EditText targetEditText) {
        this.activity = activity;
        this.targetEditText = targetEditText;
        initializePlacesIfNeeded(activity);
        registerLauncher();
    }

    public static AppCompatActivity resolveActivity(Context context) {
        Context current = context;

        while (current instanceof ContextWrapper) {
            if (current instanceof AppCompatActivity) {
                return (AppCompatActivity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }

        return null;
    }

    public void launchAutocomplete() {
        if (isLaunching) {
            return;
        }

        initializePlacesIfNeeded(activity);

        if (!Places.isInitialized()) {
            Toast.makeText(activity, "Add your Google Maps API key to AndroidManifest.xml", Toast.LENGTH_LONG).show();
            return;
        }

        List<Place.Field> fields = Arrays.asList(Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS);
        Intent intent = new Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields)
                .build(activity);

        isLaunching = true;
        autocompleteLauncher.launch(intent);
    }

    public void unregister() {
        if (autocompleteLauncher != null) {
            autocompleteLauncher.unregister();
        }
    }

    private void registerLauncher() {
        String launcherKey = "places_autocomplete_" + targetEditText.getId() + "_" + System.identityHashCode(targetEditText);

        autocompleteLauncher = activity.getActivityResultRegistry().register(
                launcherKey,
                activity,
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    isLaunching = false;

                    if (result.getResultCode() != AppCompatActivity.RESULT_OK || result.getData() == null) {
                        return;
                    }

                    String selectedPlace = getPlaceName(result.getData());
                    if (!TextUtils.isEmpty(selectedPlace)) {
                        targetEditText.setText(selectedPlace);
                        targetEditText.setSelection(selectedPlace.length());
                    }
                }
        );
    }

    private static void initializePlacesIfNeeded(Context context) {
        if (Places.isInitialized()) {
            return;
        }

        String apiKey = readApiKey(context);
        if (!TextUtils.isEmpty(apiKey) && !"YOUR_API_KEY_HERE".equals(apiKey)) {
            Places.initialize(context.getApplicationContext(), apiKey);
        }
    }

    private static String getPlaceName(Intent data) {
        Place place = Autocomplete.getPlaceFromIntent(data);
        if (!TextUtils.isEmpty(place.getName())) {
            return place.getName();
        }
        return place.getAddress();
    }

    private static String readApiKey(Context context) {
        try {
            ApplicationInfo applicationInfo = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            if (applicationInfo.metaData != null) {
                return applicationInfo.metaData.getString(MAPS_API_KEY_METADATA);
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        return null;
    }
}
