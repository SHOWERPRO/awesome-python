# SHOWERPRO Android

Android social-app prototype built with Java and Android SDK. Current UI direction: **SHOWERPRO 2035** — premium dark interface, deep graphite surfaces, controlled red accents, stronger profile hierarchy and account area.

## Build
GitHub Actions builds a debug APK on pushes to `showerpro-android-prototype` and on manual workflow dispatch.

## Supabase email authentication
The app now includes:
- Email/password sign-up and sign-in using Supabase Auth REST endpoints over HTTPS.
- Refresh-token flow and server sign-out.
- Session tokens encrypted locally with Android Keystore (AES/GCM).
- A redesigned profile screen with account state, email, profile stats and account actions.

Configure the project locally; never commit credentials:
```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_PUBLIC_ANON_OR_PUBLISHABLE_KEY
```
Pass them to Gradle as project properties, for example:
`./gradlew assembleDebug -PSUPABASE_URL=... -PSUPABASE_ANON_KEY=...`

The anon/publishable key is intended for client apps and must be protected by strict Supabase RLS. **Never** put a service-role/secret key in Android, GitHub, screenshots or chat. No live Supabase project is provisioned by this repository, so authentication will show a setup message until the owner creates a project and supplies these two public client settings. Configure email verification and recovery in Supabase Auth before inviting users.

## Current prototype features
- Local feed, text/video post creation and search.
- Local likes and comments.
- Local follow/unfollow controls.
- Local profile and activity history.
- Local video picker and playback.

## Still not production-ready
The current auth integration authenticates users with Supabase, but the existing feed, likes, comments, follows and media are still local-only. They are not yet synchronized to PostgreSQL/Storage. Messaging, moderation console, push notifications, rate limiting, account deletion, privacy documentation, backups and a production security review remain required. Do not advertise this build as a fully online social network or publish it publicly yet.
