package com.campusride.app;

import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RideMapActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_ORIGIN = "extra_origin";
    public static final String EXTRA_DESTINATION = "extra_destination";

    private final ExecutorService geocodeExecutor = Executors.newSingleThreadExecutor();

    private GoogleMap googleMap;
    private String origin;
    private String destination;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_map);

        origin = getIntent().getStringExtra(EXTRA_ORIGIN);
        destination = getIntent().getStringExtra(EXTRA_DESTINATION);

        TextView tvOrigin = findViewById(R.id.tvMapOrigin);
        TextView tvDestination = findViewById(R.id.tvMapDestination);

        tvOrigin.setText(origin);
        tvDestination.setText(destination);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);

        if (mapFragment == null) {
            Toast.makeText(this, "Unable to load map", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        mapFragment.getMapAsync(this);
    }

    @Override
    protected void onDestroy() {
        geocodeExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;

        if (TextUtils.isEmpty(origin) || TextUtils.isEmpty(destination)) {
            Toast.makeText(this, "Missing ride locations", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (!Geocoder.isPresent()) {
            Toast.makeText(this, "Geocoder is unavailable on this device", Toast.LENGTH_LONG).show();
            return;
        }

        geocodeExecutor.execute(() -> {
            LatLng originLatLng = geocodeLocation(origin);
            LatLng destinationLatLng = geocodeLocation(destination);
            runOnUiThread(() -> renderRoute(originLatLng, destinationLatLng));
        });
    }

    private LatLng geocodeLocation(String locationName) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());

        try {
            List<Address> addresses = geocoder.getFromLocationName(locationName, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                return new LatLng(address.getLatitude(), address.getLongitude());
            }
        } catch (IOException e) {
            runOnUiThread(() -> Toast.makeText(
                    RideMapActivity.this,
                    "Unable to find " + locationName,
                    Toast.LENGTH_SHORT
            ).show());
        }

        return null;
    }

    private void renderRoute(LatLng originLatLng, LatLng destinationLatLng) {
        if (googleMap == null) {
            return;
        }

        googleMap.clear();

        if (originLatLng == null && destinationLatLng == null) {
            Toast.makeText(this, "Could not locate the selected route", Toast.LENGTH_LONG).show();
            return;
        }

        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
        boolean hasBounds = false;

        if (originLatLng != null) {
            googleMap.addMarker(new MarkerOptions()
                    .position(originLatLng)
                    .title("Pickup")
                    .snippet(origin)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
            boundsBuilder.include(originLatLng);
            hasBounds = true;
        }

        if (destinationLatLng != null) {
            googleMap.addMarker(new MarkerOptions()
                    .position(destinationLatLng)
                    .title("Drop")
                    .snippet(destination)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
            boundsBuilder.include(destinationLatLng);
            hasBounds = true;
        }

        if (originLatLng != null && destinationLatLng != null) {
            googleMap.addPolyline(new PolylineOptions()
                    .add(originLatLng, destinationLatLng)
                    .width(8f));
        }

        if (hasBounds) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 160));
        }
    }
}
