# SHOWERPRO Android

SHOWERPRO is an Android social-app prototype built with Java and the Android SDK.

## Build
The GitHub Actions workflow builds a debug APK on pushes to `showerpro-android-prototype` and on manual workflow dispatch.

## Implemented in the current local MVP
- Dark red/black SHOWERPRO visual identity
- Scrollable feed with demo posts
- Create text publications locally
- Like/unlike posts locally
- Comment counter interaction (local demo only)
- Search posts by author, topic or text
- Edit a local profile name
- Persist posts and profile name on the device with SharedPreferences

## Important limitations
This is not yet a production or online social network. Posts and profile data are stored only on the current device. There is no account authentication, cross-device sync, cloud database, real video upload/streaming, follow system, server-side comments/likes, moderation service or push notifications. The post media area is a visual placeholder, not a video player.

A production release requires a backend, secure authentication, media storage/transcoding, API integration, moderation/reporting, privacy controls, and release signing. Do not put private API keys or signing credentials in the repository.
