# SHOWERPRO backend setup

This folder contains the backend contract for the online version.

## What is prepared
- SQL schema for profiles, posts, comments, follows, likes, reports and notifications.
- Row Level Security policies so users can only change their own records.
- A private media-storage bucket is expected for uploaded images/videos.

## What is not connected yet
The Android app currently uses local SharedPreferences. No Supabase project URL, anon key, authentication flow, API client, or media bucket has been configured. Therefore the SQL file is a deployable starting point, not a live backend.

## Safe activation sequence
1. Create a Supabase project owned by the project owner.
2. Run `schema.sql` in the SQL editor and review all policies.
3. Create a private Storage bucket named `showerpro-media`.
4. Configure email/password or another age-appropriate sign-in method and account recovery.
5. Add only the project URL and public anon key to Android build configuration. Never embed the service-role key.
6. Implement and test sign-up, sign-in, session refresh, profile creation, posts, comments, follows, likes, reports, notification delivery, and signed media URLs.
7. Test policies with two separate test accounts before enabling public use.

## Release checklist
- Privacy policy and clear account/data deletion path.
- Reporting, blocking, moderation queue and appeal process.
- Rate limits, spam protection and upload size/type limits.
- Storage access rules and signed URL expiry.
- Crash testing, accessibility, backup policy and signed release key.
- Do not publish a release build until the backend policies and moderation workflow have been tested.
