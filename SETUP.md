# MAINTRAK — Setup Guide

## Prerequisites
- Android Studio Hedgehog (2023.1) or newer
- JDK 17
- Firebase CLI (`npm install -g firebase-tools`)
- Node.js 18+

---

## 1. Firebase Project Setup

1. Go to [Firebase Console](https://console.firebase.google.com/) → **Create project** → name it `MAINTRAK`
2. Enable the following services:
   - **Authentication** → Sign-in method → Email/Password ✅
   - **Firestore Database** → Create in production mode
   - **Cloud Messaging** (enabled by default)
   - **Storage** → Start in production mode
   - **Functions** (requires Blaze pay-as-you-go plan for outbound email)

3. In Project Settings → Your apps → **Add app** → Android:
   - Package name: `com.maintrak.app`
   - Download `google-services.json`
   - Replace `app/google-services.json` with the downloaded file

---

## 2. Open in Android Studio

1. Open Android Studio → **Open** → select the `MAINTRAK` folder
2. Wait for Gradle sync to complete (first sync downloads all dependencies)
3. If prompted to install Gradle wrapper, allow it

---

## 3. Deploy Firebase Rules & Functions

```bash
# Login to Firebase
firebase login

# In the MAINTRAK directory:
firebase use --add   # select your project

# Deploy Firestore rules and indexes
firebase deploy --only firestore

# Deploy Storage rules
firebase deploy --only storage

# Set SendGrid API key for Cloud Functions
firebase functions:config:set sendgrid.key="YOUR_SENDGRID_API_KEY"
firebase functions:config:set maintrak.from_email="noreply@yourdomain.com"

# Install function dependencies and deploy
cd functions
npm install
cd ..
firebase deploy --only functions
```

---

## 4. Create the First User (Admin)

Since the Firestore security rules require an `ADMIN` role to create users, bootstrap the first admin directly in the Firebase Console:

1. **Firebase Auth**: create user with email/password → note the UID
2. **Firestore** → Collection `users` → New document with the UID as document ID:
   ```json
   {
     "uid": "<firebase-auth-uid>",
     "displayName": "Admin User",
     "email": "admin@facility.com",
     "role": "ADMIN",
     "department": "MANAGEMENT",
     "createdAt": <current-unix-timestamp-ms>
   }
   ```

Once logged in as ADMIN, use the app (or Firestore Console) to create additional users with appropriate roles.

---

## 5. Equipment ID Format

Equipment IDs follow the pattern `EQ-{DEPT}-{SEQ}`:
- Kitchen: `EQ-KIT-001`, `EQ-KIT-002` …
- Housekeeping rooms: `EQ-HSK-001` …
- Engineering: `EQ-ENG-001` …

The QR payload for each item is: `maintrak://eq/{equipmentId}`

---

## 6. User Roles Summary

| Role | Description |
|------|-------------|
| `REPORTER` | General staff — reports faults in Facility layer |
| `HOUSEKEEPER` | Hotel floor staff — reports room faults |
| `HEAD_HOUSEKEEPER` | Reviews room faults, escalates to GM + Chief |
| `CHIEF_ENGINEER` | Approves completions (re-auth gate), releases emails |
| `GENERAL_MANAGER` | Read-only dashboard, receives all alerts |
| `ADMIN` | Full CRUD on users and equipment |

---

## 7. Configure Email Recipients

Update the email constants in the use cases:
- `ReportFaultUseCase.kt` — `gmEmail` and `chiefEmail` parameters
- `EscalateHotelFaultUseCase.kt` — same parameters

In production, fetch these from Firestore (user documents with roles `GENERAL_MANAGER` and `CHIEF_ENGINEER`).

---

## 8. Build and Run

```
Run → Run 'app'  (or press Shift+F10)
```

The app will launch on your emulator or connected device. Sign in with the admin credentials created in Step 4.

---

## Architecture Notes

- **Offline-first**: Room is the source of truth. Firestore writes are attempted immediately; if offline, `SyncWorker` queues and retries on reconnect.
- **Chief approval**: Uses Firebase `reauthenticate()` — not a PIN. Token `auth_time` can be checked in Firestore rules for additional cryptographic assurance.
- **QR deep links**: Work from cold-start and hot-start via `MainActivity.onNewIntent`.
- **Email dispatch**: Triggered by Firestore `onWrite` Cloud Function. `COMPLETION_RELEASE` type is gated by `chiefApprovedByUid != null`.
