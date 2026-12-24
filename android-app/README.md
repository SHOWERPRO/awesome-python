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

## Online backend foundation
See [backend setup](backend/README.md) and [Supabase SQL schema](backend/schema.sql). The schema covers profiles, posts, comments, follows, likes, reports and notifications with Row Level Security policies.

**Important:** the SQL is not a connected live backend. The app does not yet authenticate users or sync content between devices. The local report flow does not send reports to moderators. Local activity entries are not push notifications.

## Not yet implemented
- Supabase project configuration and secure authentication/session handling.
- Cloud database/API integration and cross-device synchronization.
- Cloud video upload, transcoding, storage and cross-device playback.
- Server-side follow/like/comment/notification delivery.
- Moderation dashboard, blocking, abuse controls and push notifications.
- Signed release APK and release signing configuration.

Do not put private service-role keys, passwords or signing credentials in the repository. Do not publish a public release until backend security, moderation, privacy and account deletion have been tested.
