package com.example.photostamp;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_CAMERA = 10, REQ_GALLERY = 11, REQ_PERMS = 12;
    private ImageView preview;
    private EditText addressInput;
    private TextView status;
    private Bitmap currentBitmap;
    private Uri cameraUri;
    private double latitude = Double.NaN, longitude = Double.NaN;
    private String address = "Location not set";
    private long capturedAt = System.currentTimeMillis();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        requestNeededPermissions();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16), dp(16), dp(16), dp(20));
        root.setBackgroundColor(Color.rgb(245,247,250)); scroll.addView(root);
        TextView title = new TextView(this); title.setText("PHOTO TIMESTAMP & MAPS STAMP"); title.setTextSize(19); title.setTextColor(Color.rgb(25,45,65)); title.setGravity(Gravity.CENTER); title.setPadding(0,dp(8),0,dp(16)); root.addView(title);
        preview = new ImageView(this); preview.setBackgroundColor(Color.rgb(220,225,230)); preview.setScaleType(ImageView.ScaleType.FIT_CENTER); root.addView(preview,new LinearLayout.LayoutParams(-1,dp(300)));
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button camera = button("Take Photo"); camera.setOnClickListener(v -> openCamera()); actions.addView(camera, weighted());
        Button gallery = button("Gallery"); gallery.setOnClickListener(v -> openGallery()); actions.addView(gallery, weighted()); root.addView(actions);
        Button gps = button("Get GPS Location"); gps.setOnClickListener(v -> getLocation()); root.addView(gps);
        TextView label = new TextView(this); label.setText("Location / address (can be edited)"); label.setTextColor(Color.DKGRAY); label.setPadding(0,dp(10),0,dp(4)); root.addView(label);
        addressInput = new EditText(this); addressInput.setSingleLine(false); addressInput.setText(address); addressInput.setHint("Place name or address"); root.addView(addressInput);
        status = new TextView(this); status.setText("Choose a photo or take a new one."); status.setTextColor(Color.DKGRAY); status.setPadding(0,dp(8),0,dp(8)); root.addView(status);
        Button apply = button("Apply Stamp Preview"); apply.setOnClickListener(v -> applyPreview()); root.addView(apply);
        Button save = button("Save Stamped Photo"); save.setOnClickListener(v -> saveStamped()); root.addView(save);
        TextView note = new TextView(this); note.setText("Offline: timestamp and GPS coordinates work without internet. Address lookup may need internet or an offline geocoder installed on the phone."); note.setTextSize(12); note.setTextColor(Color.GRAY); note.setPadding(0,dp(12),0,0); root.addView(note);
        setContentView(scroll);
    }

    private LinearLayout.LayoutParams weighted() { return new LinearLayout.LayoutParams(0, dp(48), 1); }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
    private Button button(String text) { Button b = new Button(this); b.setText(text); return b; }

    private void requestNeededPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            String[] p = {Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
            requestPermissions(p, REQ_PERMS);
        }
    }

    private void openCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERMS); return; }
        try {
            ContentValues values = new ContentValues(); values.put(MediaStore.Images.Media.DISPLAY_NAME, "PhotoStamp_" + System.currentTimeMillis() + ".jpg"); values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cameraUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE); i.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri); startActivityForResult(i, REQ_CAMERA);
        } catch (Exception e) { toast("Camera could not be opened: " + e.getMessage()); }
    }

    private void openGallery() { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("image/*"); startActivityForResult(i, REQ_GALLERY); }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK) return;
        try {
            Uri uri = request == REQ_GALLERY && data != null ? data.getData() : cameraUri;
            if (uri == null) return;
            if (request == REQ_GALLERY && data != null && data.getFlags() != 0) getContentResolver().takePersistableUriPermission(uri, data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
            InputStream in = getContentResolver().openInputStream(uri); currentBitmap = BitmapFactory.decodeStream(in); if (in != null) in.close();
            capturedAt = System.currentTimeMillis(); preview.setImageBitmap(currentBitmap); status.setText("Photo loaded. Get GPS or edit the address, then apply stamp.");
        } catch (Exception e) { toast("Could not load photo: " + e.getMessage()); }
    }

    private void getLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_PERMS); return; }
        try {
            LocationManager lm = (LocationManager)getSystemService(LOCATION_SERVICE); Location best = null;
            for (String provider : lm.getProviders(true)) { Location l = lm.getLastKnownLocation(provider); if (l != null && (best == null || l.getTime() > best.getTime())) best = l; }
            if (best == null) { status.setText("No last-known GPS fix. Turn on Location and try again outdoors."); return; }
            latitude = best.getLatitude(); longitude = best.getLongitude(); address = String.format(Locale.US, "GPS %.6f, %.6f", latitude, longitude);
            try { if (Geocoder.isPresent()) { List<Address> list = new Geocoder(this, Locale.getDefault()).getFromLocation(latitude, longitude, 1); if (list != null && !list.isEmpty()) { String line = list.get(0).getAddressLine(0); if (line != null && !line.isEmpty()) address = line; } } } catch (Exception ignored) {}
            addressInput.setText(address); status.setText(String.format(Locale.US, "GPS: %.6f, %.6f", latitude, longitude));
        } catch (SecurityException e) { toast("Location permission is required."); }
    }

    private Bitmap stampedBitmap() {
        if (currentBitmap == null) return null;
        Bitmap out = currentBitmap.copy(Bitmap.Config.ARGB_8888, true); Canvas c = new Canvas(out);
        float scale = Math.max(1f, out.getWidth() / 1000f); float pad = 18f * scale; float textSize = Math.max(18f, 25f * scale);
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG); text.setColor(Color.WHITE); text.setTextSize(textSize); text.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date(capturedAt));
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(capturedAt));
        String place = addressInput.getText().toString().trim(); if (place.isEmpty()) place = "Location not set";
        String coords = Double.isNaN(latitude) ? "GPS coordinates unavailable" : String.format(Locale.US, "LAT %.6f  LON %.6f", latitude, longitude);
        String[] lines = {date + "  |  " + time, place, coords};
        float max = 0; for (String line : lines) max = Math.max(max, text.measureText(line));
        float lineH = textSize * 1.45f; float boxH = lineH * lines.length + pad;
        RectF box = new RectF(pad, out.getHeight() - boxH - pad, Math.min(out.getWidth()-pad, max + pad*2), out.getHeight()-pad);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG); bg.setColor(0xB8000000); c.drawRoundRect(box, 10f*scale, 10f*scale, bg);
        float y = box.top + lineH; for (String line : lines) { c.drawText(line, box.left + pad/2, y, text); y += lineH; }
        return out;
    }

    private void applyPreview() { Bitmap b = stampedBitmap(); if (b == null) { toast("Choose or take a photo first."); return; } preview.setImageBitmap(b); status.setText("Stamp preview applied. Save to export the image."); }

    private void saveStamped() {
        Bitmap b = stampedBitmap(); if (b == null) { toast("Choose or take a photo first."); return; }
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERMS); toast("Allow storage access, then tap Save again."); return; }
        try {
            String name = "PhotoStamp_" + System.currentTimeMillis() + ".jpg"; ContentValues values = new ContentValues(); values.put(MediaStore.Images.Media.DISPLAY_NAME, name); values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoTimestampMapsStamp");
            Uri outUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values); if (outUri == null) throw new Exception("Storage destination unavailable");
            OutputStream out = getContentResolver().openOutputStream(outUri); if (out == null) throw new Exception("Could not open output"); b.compress(Bitmap.CompressFormat.JPEG, 96, out); out.flush(); out.close();
            preview.setImageBitmap(b); toast("Saved to Pictures/PhotoTimestampMapsStamp");
        } catch (Exception e) { toast("Save failed: " + e.getMessage()); }
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
