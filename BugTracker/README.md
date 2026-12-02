# Bug Tracker (CS 4405 Unit 3)

Offline first Android app for issue tickets. Kotlin, Jetpack Compose, Room, Retrofit, WorkManager.

## Run it
1. Open this folder in Android Studio and let Gradle sync.
2. Start the fake server on your computer (needs Node.js):
   `npx json-server@0.17.4 --watch db.json --port 3000`
3. Run the app on an emulator. The emulator reaches your computer at `http://10.0.2.2:3000/`.
   For a real phone, change `BASE_URL` in `BugTrackerApp.kt` to your computer's IP address.

## Test offline sync
1. Turn on airplane mode in the emulator.
2. Add two issues. They show "Pending sync".
3. Turn airplane mode off. WorkManager syncs them and they show "Synced".
4. Open http://localhost:3000/issues in a browser to see the data on the server.

## Structure
- `data/` Room entity, DAO, database, Retrofit API, DTO, repository
- `sync/SyncWorker.kt` retry with exponential backoff
- `IssueViewModel.kt` draft kept in SavedStateHandle (survives rotation and process death)
- `MainActivity.kt` UI, saves the draft in `onPause`
