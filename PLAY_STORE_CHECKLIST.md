# Google Play Store Submission Checklist — quick ga

## 1. Host Your Privacy Policy URL
Google Play Console requires a **publicly accessible HTTPS URL** for your Privacy Policy.
1. Replace `[YOUR_SUPPORT_EMAIL]` in `PRIVACY_POLICY.md` and `docs/privacy-policy.html` with your real support email.
2. Push this repo to GitHub and enable **GitHub Pages** (`Settings → Pages → Deploy from branch → /docs`), or upload `docs/privacy-policy.html` to Netlify/Cloudflare Pages.
3. Paste the resulting `https://.../privacy-policy.html` URL into **Play Console → App content → Privacy policy**.

## 2. Play Console App Content Declarations
Based on the current codebase (`com.quicktype.android`):
- **Data Safety:**
  - *Does your app collect or share any of the required user data types?* → **No**
  - *(Note: On-device `SharedPreferences` storing only `high_score` with no network transmission does not count as data collection or sharing.)*
- **Ads:** *Does your app contain ads?* → **No**
- **App Access:** *All functionality is available without special access* (no login/paywall).
- **Government Apps:** **No**
- **Target API Level:** `targetSdk 35` (Android 15) — meets Google Play's current API level requirement.

## 3. Build a Signed Release App Bundle (`.aab`)
Google Play requires a signed `.aab` file (not `app-debug.apk`):
1. In Android Studio: **Build → Generate Signed Bundle / APK → Android App Bundle**, create/select your upload keystore, and build `release`.
2. Or configure `signingConfigs.release` in `app/build.gradle` and run `gradle bundleRelease` to output `app/build/outputs/bundle/release/app-release.aab`.
