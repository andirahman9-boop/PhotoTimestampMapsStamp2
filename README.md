# Photo Timestamp & Maps Stamp

A native Android Java starter app for adding a timestamp and location details to photos.

## Project configuration

- Minimum Android: Android 6.0 Marshmallow (API 23)
- Compile SDK: 35
- Target SDK: 28
- Language: Java
- App ID: `com.example.photostamp`
- Version: 1.0 (debug build)

## Included features

- Take a new photo using the device camera.
- Pick an existing image using Android's document picker.
- Add date and time, editable place/address text, and GPS coordinates as a text stamp.
- Get the device's most recent known location and attempt reverse geocoding.
- Save a stamped JPEG to `Pictures/PhotoTimestampMapsStamp`.
- The stamp and save operation work offline; reverse geocoding may depend on a network or a geocoder service installed on the device.

## Build the APK online with GitHub Actions

This project includes `.github/workflows/build-apk.yml`. You do not need Android Studio on your computer to use this workflow.

1. Sign in to GitHub and create a **new empty repository** (do not add a README or license).
2. Extract this ZIP on your computer.
3. Upload the *contents* of the `PhotoTimestampMapsStamp` folder to the repository root. The `.github/workflows/build-apk.yml` file must also be uploaded; enable showing hidden files if needed.
4. Open the repository's **Actions** tab. If GitHub asks, enable Actions for the repository.
5. Select **Build Android APK** and press **Run workflow**. A push to `main` or `master` also starts a build automatically.
6. Open the completed workflow run. Under **Artifacts**, download `PhotoTimestampMapsStamp-debug-apk`.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`.
8. Transfer `app-debug.apk` to the Android phone and install it. Android may ask you to allow installation from that file manager/browser.

The APK produced by this workflow is a **debug APK**, suitable for testing and sideloading. It is not a Play Store release-signed APK.

## Build locally

Use Android Studio with JDK 17, Android SDK Platform 35, and a Gradle 8.9-compatible environment. Open this folder as an Android project and run the `assembleDebug` Gradle task.

## Current limitations to know before relying on it

- GPS uses the newest last-known location returned by Android; it does not yet wait for a fresh GPS fix. Enable Location and try outdoors before stamping.
- For gallery images, the current implementation uses the current device location when requested; it does not yet extract GPS coordinates from the selected image's EXIF metadata. If no GPS is available, the app clearly shows that coordinates are unavailable.
- The date/time shown is the time the image is loaded into the app, not necessarily the original capture timestamp embedded in a gallery image.
- Address reverse geocoding is best-effort and may be unavailable offline depending on the Android device.
- The output is re-encoded as JPEG at 96% quality. The source image is not overwritten, but output pixels are not bit-identical to the original.
- This is an initial functional starter, not a fully production-tested app. Test camera, location permission, and saving on actual Android 6–15 devices before relying on it.
