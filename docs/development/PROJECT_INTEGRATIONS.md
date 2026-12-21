# Project integrations

## GitHub

An Owner or Leader can link a public GitHub repository in Project Settings. Project members can open the repo and read its recent issues and pull requests. The Edge Function rechecks repository identity and public visibility when loading activity. Reads use the fixed GitHub REST API host and return ten entries per page.

To enable GitHub sign-in and account linking in the sandbox, register a GitHub OAuth app and enable the GitHub provider in Firebase Authentication for `uniflow-test-c5cb2`. Copy the callback URL displayed by Firebase into the OAuth app settings, then enter the OAuth client ID and secret in Firebase. Build Android with `-PenableGithubAuth=true`. An existing user can sign in with Google and link GitHub from Project Settings to keep their Firebase UID. Test both sign-in methods with that account. [Firebase GitHub setup](https://firebase.google.com/docs/auth/android/github-auth)

Private repo access and GitHub event notifications are future milestones. A GitHub App can grant read access to selected repositories. Decide which UniFlow members may see private activity before adding that path. [GitHub App permissions](https://docs.github.com/en/apps/creating-github-apps/registering-a-github-app/choosing-permissions-for-a-github-app)

## Discord

Set a base64 encoded 32-byte random key in the Edge Function secret `DISCORD_WEBHOOK_ENCRYPTION_KEY`. Set a separate random secret in `DISCORD_DISPATCH_SECRET`. Keep the encryption key stable across deployments so saved webhooks stay usable.

In a Discord test channel, create an incoming webhook under Server Settings → Integrations. An Owner or Leader can paste the URL into Project Settings → Discord, save it, and deliberately send a test message. The app displays a masked URL. The backend encrypts the credential and keeps it in a server-only Firestore collection.

Enable the desired meeting and submission events in Project Settings. The Project transaction queues a notification alongside the change. In Supabase Cron, configure a recurring POST to `/functions/v1/project-api/projectDiscordDispatch` with JSON body `{}` and `Authorization: Bearer <DISCORD_DISPATCH_SECRET>`. Store the credential in Vault. The dispatcher checks the project and webhook connection, retries explicit rate limits, and records uncertain deliveries without retrying them automatically. When disconnecting or replacing a webhook, pending notifications for the old connection are skipped. [Supabase Cron](https://supabase.com/docs/guides/functions/schedule-functions) · [Discord webhook setup](https://support.discord.com/hc/en-us/articles/228383668-Intro-to-Webhooks)
