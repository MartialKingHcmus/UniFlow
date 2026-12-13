# Firebase setup for TV1–TV5

Start from the current team integration branch and follow the [Shared Firebase foundation guide](FIREBASE_FOUNDATION.md).

1. Select the Android SDK/JDK and Node versions documented in the guide. Verify tools from the terminal you will use.
2. Generate the ignored debug fixture from the repository root with `node firebase/tests/write-demo-google-services.mjs`. Local development uses `demo-uniflow`.
3. Start the Auth/Firestore Emulator, seed local accounts and build/run debug on an AVD. Run the Firestore and Storage smoke tests against a separate demo suite as documented. Record results for your SHA.
4. Use feature fakes until data producers and permissions are ready. Follow the [contract matrix](CONTRACT_MATRIX.md) before integrating data from another feature.
5. For authorized Cloud verification or distribution, get the approved configuration from Khoa and confirm the environment before use. Report Cloud, device and Emulator test outcomes separately.
