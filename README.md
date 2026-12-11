# CoupleShare — consensual location & notification sharing

One Android app, installed by **both** partners. Each person connects with
the same pair code and chooses what to share. Everything is **visible and
opt-in** — no hidden background spying.

## Consent is built in
- The partner installs the app on their **own** phone, themselves.
- While sharing, an **ongoing notification** ("Sharing is ON") is always shown.
- To forward notifications, Android forces the owner to grant **Notification
  access** in Settings — the app appears in that list, it cannot hide.
- Location needs the owner to pick **"Allow all the time"** themselves.
- Either person can flip the switches OFF or uninstall at any time.

If you ever find yourself wanting to hide this app or run it without the
other person knowing — stop. That is stalkerware and it is illegal in most
countries, Sri Lanka included.

---

## 1. Firebase (the backend)
1. Go to the Firebase console and create a new project (free Spark plan is fine).
2. Add an **Android app** with package name: `com.coupleshare.app`
3. Download the generated **google-services.json** and put it in your project's
   `app/` folder.
4. In the console, open **Realtime Database** → Create database.
5. For first testing you can start in test mode. Before real use, set rules so
   only your pair can read/write. A minimal starting rule:

   ```json
   {
     "rules": {
       "pairs": {
         "$pair": { ".read": true, ".write": true }
       }
     }
   }
   ```
   (For real security, add Firebase Auth and restrict by user — this demo rule
   is open to anyone who knows a pair code, so use a long, random code.)

## 2. Android Studio project
1. New Project → **Empty Views Activity**, language **Kotlin**,
   package name `com.coupleshare.app`.
2. Apply the changes in `gradle_additions.txt`.
3. Copy the `.kt` files into
   `app/src/main/java/com/coupleshare/app/`.
4. Copy `res/layout/activity_main.xml` into `app/src/main/res/layout/`
   (replace the generated one).
5. Merge the lines from `AndroidManifest_pieces.xml` into your
   `app/src/main/AndroidManifest.xml` (permissions + the two services).

## 3. Build & use (on each phone)
1. Build and install the app on both phones.
2. Open it, type a name, and type the **same pair code** on both phones.
   Tap **Save / Connect**.
3. Turn on the switches for what you each want to share.
4. Grant the permissions it asks for (location "Allow all the time",
   notification access).
5. Each phone's "Partner status" section now shows the other person's latest
   location (with a Google Maps link) and recent notifications.

## Files
- `Prefs.kt` — local settings (device id, pair code, name, switches)
- `ShareService.kt` — foreground service, shares location, shows the ongoing notification
- `NotifListener.kt` — forwards notifications only while the switch is on
- `MainActivity.kt` — UI: connect, toggle sharing, view partner
- `res/layout/activity_main.xml` — the screen layout
- `AndroidManifest_pieces.xml` — manifest lines to merge
- `gradle_additions.txt` — dependencies to add

---

## D. Google Maps API key (for the live map screen)
The "View partner on live map" screen needs a Maps key, or the map stays blank.

1. Go to the Google Cloud Console → create/select a project.
2. Enable **Maps SDK for Android**.
3. APIs & Services → Credentials → **Create credentials → API key**.
4. (Recommended) Restrict the key to Android apps + your package
   `com.coupleshare.app`.
5. Open `app/src/main/res/values/google_maps_api.xml` and replace
   `YOUR_MAPS_API_KEY_HERE` with your key, then push again.

Location now updates about every 5 seconds, so the marker moves almost live.
