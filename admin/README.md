# VENTA Owner Admin App

This is a separate Android application project. It does not replace or edit the Player app in `/app`.

## Build
From the repository root:

```bash
./gradlew -p admin :app:assembleDebug
```

## Firebase setup required before login can work
1. Register a separate Android app in the same Firebase project with package name `com.venta.admin`.
2. Download its `google-services.json` and place it at `admin/app/google-services.json` (do not commit credentials or private keys).
3. Enable Firebase Authentication Email/Password.
4. Provision the owner account securely in Firebase Authentication.
5. Create the matching `admins/{uid}` Firestore document with `role: "owner"`.
6. Enforce owner-only access in Firestore Security Rules. Client-side UI checks are not a security boundary.

The app deliberately does not contain a hard-coded username or password. The shared Firebase project/database must be configured before it can authenticate or load live data. Paid-entry/payment functionality is not implemented.
