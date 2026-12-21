# TV3 P2 in-app meetings

## Create the LiveKit sandbox

1. Sign in to the [LiveKit Cloud dashboard](https://cloud.livekit.io/). Create a project called **UniFlow P2 Sandbox** under a workspace on the free **Build** plan. Check the workspace plan before provisioning. [Plans and usage](https://livekit.com/pricing)
2. Open the new project and copy its **Project URL** from **Project Settings**. It starts with `wss://` and ends in `.livekit.cloud`. Keep **Automatically create rooms on participant join** enabled. [Room setup](https://docs.livekit.io/intro/basics/rooms-participants-tracks/rooms/)
3. In **Settings → API keys**, create a key for the UniFlow backend. Save the secret when it appears. The dashboard shows it once. [API keys](https://docs.livekit.io/reference/api/projects/keys/)
4. In [FinalTermUniFlow Edge Function secrets](https://supabase.com/dashboard/project/qgliufjgjwnldktxftst/functions/secrets), add the following three values. Enter them directly in Supabase.

| Secret | Value |
| --- | --- |
| `LIVEKIT_URL` | LiveKit Project URL |
| `LIVEKIT_API_KEY` | LiveKit API key |
| `LIVEKIT_API_SECRET` | LiveKit API secret |

## Run the integration

Start Docker, then regenerate shared modules and deploy from the P2 checkout. The local bundler supports bundles above the server-side bundler's 5 MB limit. [Edge Function limits](https://supabase.com/docs/guides/functions/limits)

```sh
node scripts/prepare-supabase.mjs
npx --yes supabase@3.7.0 functions deploy project-api --remote=qgliufjgjwnldktxftst --no-verify-jwt
cd android
bash gradlew :app:assembleDebug -PfirebaseEnvironment=cloud -PprojectBackend=supabase -PenableLiveKitMeetings=true
```

On two Android devices, sign in to different UniFlow accounts in the same project. Create a confirmed meeting that starts within 10 minutes. Open **Project → Meetings → Join in UniFlow** on both devices. Microphone and camera start off. Enable them individually, confirm both directions, then leave. Try from an account outside the project and after the scheduled end.

The Edge Function verifies the Firebase session and current Project membership. It grants access to one scheduled room, from 10 minutes before the meeting until its scheduled end. Initial join credentials expire after at most five minutes. Membership removal blocks new credentials. People already connected leave via the meeting controls. The meeting dialog closes when the app goes to the background.

Speech-to-text and automatic Gemini notes are the next milestone. The current minutes editor still accepts a pasted transcript for AI drafting and manager review.
