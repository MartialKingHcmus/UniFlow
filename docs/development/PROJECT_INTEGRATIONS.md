# Project Integrations

## GitHub

The current milestone supports public repositories only. In Project Settings, an Owner or Leader can link a repository using its `https://github.com/owner/repository` URL or disconnect it. Project members can read the repository's recent issues and pull requests. This visibility is explicit in the UI because linked public activity is shared with every project member.

The integration uses the existing Firebase ID token and Firestore membership record. It does not add a Firebase sign-in provider, change the Firebase UID, or request GitHub credentials. Public repository metadata, issues, and pull requests are read from the fixed GitHub REST API host. The server verifies that the repository remains public when loading activity, bounds each page to ten entries, excludes pull requests from the issue list, and surfaces GitHub rate-limit errors. It does not write to GitHub.

Private repositories are rejected and must remain disabled until the project owner approves a sharing policy. No GitHub App credentials or private keys are required for the public-only flow.

If private repository support is later approved, create a GitHub App rather than putting an OAuth secret or token in the Android app. For the current read endpoints, GitHub's permissions reference lists these minimum repository permissions: `Metadata: read`, `Issues: read`, and `Pull requests: read`. Install the App using **Only select repositories** where possible. Store the App private key and generated installation credentials in server-side secret storage. Never add them to the APK, Firestore project data, logs, or committed files. Revalidate installation access and the requesting user's GitHub authorization before returning private data; do not make private repository data visible to project members without an explicit sharing decision.

## Discord

Discord delivery is not enabled in the current GitHub milestone. Do not configure or send a webhook until the Discord milestone and server-side secret storage are implemented.

## Official References

- [Firebase account linking on Android](https://firebase.google.com/docs/auth/android/account-linking)
- [GitHub REST API: Get a repository](https://docs.github.com/en/rest/repos/repos#get-a-repository)
- [GitHub REST API: List repository issues](https://docs.github.com/en/rest/issues/issues#list-repository-issues)
- [GitHub REST API: List pull requests](https://docs.github.com/en/rest/pulls/pulls#list-pull-requests)
- [GitHub App permissions](https://docs.github.com/en/rest/authentication/permissions-required-for-github-apps)
- [Install a GitHub App](https://docs.github.com/en/apps/using-github-apps/installing-your-own-github-app)
- [GitHub REST API rate limits](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api)