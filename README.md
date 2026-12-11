# IDM Mini Pro — Android starter app

An Android WebView browser with a lightweight detector for direct video-file requests.

## Main features
- Built-in browser with address bar, back, forward, reload and page progress.
- Watches WebView network requests for common direct-file extensions:
  MP4, WebM, M4V, MOV, 3GP and MKV.
- Displays detected direct video URLs and a Download button.
- Detects HLS/DASH playlist URL endings (`.m3u8`, `.mpd`) but labels them unsupported.
- Uses Android DownloadManager; files are saved to the public `Downloads` folder.
- Reuses the browser User-Agent and cookies when available.

## Build an APK
1. Install Android Studio (stable) on a computer.
2. Extract this ZIP.
3. In Android Studio choose **Open** and select the `IdmMiniAndroidPro` folder.
4. Allow Gradle sync. Use JDK 17 if prompted.
5. Connect an Android phone with USB debugging enabled, or use an emulator.
6. Press **Run** to install on the phone.
7. To make an APK: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## How to use on the phone
1. Open IDM Mini Pro.
2. Paste a website URL into the address field and tap **BUKA**.
3. On the website, press Play on a video if necessary.
4. Look at **Tautan video terdeteksi**.
5. If a row says **File video langsung**, tap **DOWNLOAD**.
6. Follow the Android download notification or open the `Downloads` folder.

## Important limitations
This is a starter project, not a complete IDM clone. WebView only exposes some requests and
many websites deliberately obscure media URLs. This version does not:
- extract media from `blob:` URLs;
- merge HLS/DASH segments or convert streams;
- bypass DRM, paywalls, logins, or site access controls;
- guarantee that a signed URL remains valid after detection;
- reproduce every site's custom headers or authorization behavior.

Some video hosts return a generic URL with no file extension, or require POST requests,
referer headers, expiring tokens, or special playback sessions. Those downloads may fail.
Use the site's official download feature where available, and only download content you have
permission to save. Do not use this app to bypass copyright or access restrictions.

## Technical note
Detection happens by observing WebView resource request URLs and matching known extensions.
Android's DownloadManager handles the actual transfer in the background. It does not inspect,
decrypt, or reconstruct protected/segmented media.
