# SHOWERPRO Android

Android social-app prototype built with Java and the Android SDK.

## Build
GitHub Actions builds a debug APK on pushes to `showerpro-android-prototype` and on manual workflow dispatch.

## Working local prototype features
- Dark red/black SHOWERPRO interface.
- Local feed, text/video post creation and search.
- Local likes and persistent comment text/history.
- Editable local profile.
- Local follow/unfollow controls for authors.
- Local activity/notification history for follow actions.
- Local report flow with reason selection.
- Local video attachment and playback from Android's document picker.
- Posts, comments, likes, follows, selected video references and activity history stored on the current device.

## Online server foundation
SHOWERPRO is being prepared for a hosted Supabase server: PostgreSQL, Auth, Row Level Security and private Storage. See [backend setup](backend/README.md), [core schema](backend/schema.sql) and [server automation migration](backend/migrations/202612240001_server_triggers.sql). The server-side migration creates profiles on sign-up and generates follow/like/comment notifications inside trusted database triggers.

**Important:** this code is committed, but no hosted Supabase project has been provisioned and the Android app is not yet connected. The app still uses local storage; cross-device sync, cloud media, real sign-in and moderator report delivery are not active.

## Not yet implemented
- Supabase project configuration and secure authentication/session handling.
- Cloud database/API integration and cross-device synchronization.
- Cloud video upload, transcoding, storage and cross-device playback.
- Server-side follow/like/comment/notification delivery.
- Moderation dashboard, blocking, abuse controls and push notifications.
- Signed release APK and release signing configuration.

Do not put private service-role keys, passwords or signing credentials in the repository. Do not publish a public release until backend security, moderation, privacy and account deletion have been tested.
