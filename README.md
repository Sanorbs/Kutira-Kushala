# Kutira-Kushala Android App

Android app implementation based on your PRD for Project 58.

## Implemented PRD Features

- Splash screen
- Home screen (business list)
- Add/Edit/Delete business profile
- Product add/delete per business
- Profile/Product image selection from gallery + preview
- Capacity meter (weekly units + availability toggle)
- Search and filter (product/business, category, location)
- Direct contact button using device dialer
- MVVM style state with `ViewModel`
- Firebase Firestore sync (load/save/delete)
- Input validation + user feedback snackbars
- UI color palette aligned with PRD (`#2E7D32`, `#FFA000`, `#F5F5F5`)

## Tech

- Kotlin
- Jetpack Compose
- Material 3
- Single-activity architecture

## Android Studio Setup (Step-by-step)

1. Open Android Studio -> **Open** -> select folder `kutisala`.
2. Wait for Gradle sync to finish.
3. If prompted, install missing SDKs for API 34.
4. Open **Device Manager** and create a virtual device (recommended Pixel, API 34).
5. Click **Run** (green triangle) to launch the app.

## Firebase Setup (Required for persistence)

1. Go to [Firebase Console](https://console.firebase.google.com/) -> create project.
2. Add Android app with package name `com.kutirakushala.app`.
3. Download `google-services.json`.
4. Copy it to `app/google-services.json` in this project.
5. In Firebase console:
   - Build -> Firestore Database -> Create database -> Start in test mode.
6. Rebuild app in Android Studio:
   - **Build -> Clean Project**
   - **Build -> Rebuild Project**
7. Run again. Data now persists in Firestore.

## Build APK (for submission/demo)

1. In Android Studio, go to **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
2. Wait for build complete notification.
3. Click **locate** in the popup.
4. APK path will be under:
   - `app/build/outputs/apk/debug/app-debug.apk`
5. Install APK on phone and demo it.

If Firebase is not configured, app still runs with local seeded demo data.

## Common Fixes (if build fails)

- **Gradle sync error:** click "Sync Project with Gradle Files".
- **No `google-services.json` error:** make sure file is exactly at `app/google-services.json`.
- **Firestore permission denied:** in Firebase Rules, temporarily allow reads/writes for demo.
- **Emulator slow:** use API 30+ x86_64 image with hardware acceleration enabled.

## Suggested Firestore Structure

- Collection: `businesses`
  - Document ID: `business.id`
  - Fields: `businessName`, `ownerName`, `category`, `location`, `contact`, `profileImage`
  - Fields: `availableUnits`, `status`
  - Field: `products` (array of maps with `id`, `productName`, `description`, `price`, `imageUrl`)

## Best Demo Flow (for good output)

1. Splash -> Home.
2. Add a business profile.
3. Open business details.
4. Add 2 products.
5. Set weekly capacity and availability.
6. Use search and category/location filters.
7. Tap Contact Seller to open dialer.
8. Show data persists after restart (with Firebase configured).
