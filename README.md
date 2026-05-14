# 🚴 Parisara-Cycle

## 📖 Description

Parisara-Cycle is an AI-powered Android application developed to promote safe and eco-friendly cycling for students, workers, and daily commuters. The application provides accurate Google Maps-style navigation, safe route suggestions, real-time live tracking, hazard reporting, buddy ride support, and eco-stat monitoring.

The system integrates Google Maps APIs, Firebase services, and Gemini AI to help users find safer cycling routes, avoid dangerous roads, and track environmental benefits such as CO2 savings and calories burned. Users can also report potholes, waterlogging, and unsafe roads, while the Buddy Ride System enables live location sharing for safer group rides.

Overall, the application provides a smart, sustainable, and user-friendly transportation solution for improving cycling safety and promoting green mobility.

---

# 🛠️ Technologies Used

- Android Studio
- Kotlin
- Jetpack Compose
- XML
- Firebase Authentication
- Firebase Firestore
- Firebase Realtime Database
- Google Maps SDK
- Google Directions API
- Google Places API
- Geocoding API
- Fused Location Provider API
- Gemini AI API
- Material 3
- GitHub

---

# ⚙️ Step-by-Step Procedure

## Step 1: Setup Android Studio
- Install Android Studio
- Create a new Android project using Kotlin

---

## Step 2: Configure Firebase
- Create Firebase project
- Enable Firebase Authentication
- Enable Firestore Database
- Enable Realtime Database
- Add `google-services.json` file

---

## Step 3: Enable Google APIs
Enable the following APIs in Google Cloud Console:
- Maps SDK for Android
- Places API
- Directions API
- Geocoding API

---

## Step 4: Add Google Maps API Key

Add the API key inside `AndroidManifest.xml`

```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="YOUR_API_KEY"/>
```

---

## Step 5: Implement Authentication
- Gmail Login
- Google Sign-In
- Mobile OTP Verification
- Session Management

---

## Step 6: Develop Navigation System
- Integrate Google Maps
- Detect current location
- Implement destination search
- Generate safe cycling routes
- Add live GPS tracking

---

## Step 7: Implement Hazard Reporting
- Add map pinning functionality
- Store hazard reports in Firebase
- Display danger zones on maps

---

## Step 8: Develop Buddy Ride System
- Implement live location sharing
- Show nearby cyclists
- Add group ride support

---

## Step 9: Add Eco Statistics
- Calculate CO2 savings
- Track distance traveled
- Display ride statistics

---

## Step 10: Integrate Gemini AI
- Add AI route suggestions
- Provide safety guidance
- Smart navigation assistance

---

## Step 11: Testing & Optimization
- Test navigation accuracy
- Test GPS tracking
- Optimize performance
- Fix bugs and UI issues

---

## Step 12: Deployment
- Finalize application
- Upload to GitHub
- Prepare documentation and report
