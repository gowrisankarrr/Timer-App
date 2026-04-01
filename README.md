# TimerApp - Work-Break Productivity Timer

TimerApp is a robust Android Kotlin application designed to help users manage their work-life balance using a dynamic Work-Break timer. It tracks user behavior, logs productivity sessions, and provides deep analytics through visual charts, all while ensuring reliability in the background.

---

## 🚀 Key Features

### 1. Dynamic Timer Management
*   **User-Defined Durations**: Set custom minutes for Work, Break, and Reminder intervals.
*   **Task Naming**: Label your sessions (e.g., "Coding", "Meeting") for better tracking.
*   **Background Reliability**: Powered by `WorkManager` to ensure timers run even if the app is closed or the phone is restarted.

### 2. Interactive Notifications
*   **"Time to Relax"**: Triggered after work completion with an "OK" button to start a break.
*   **Extendable Relax Options**: After a break ends, users can choose to:
    *   **Re-Relax**: Start another break session.
    *   **Restart**: Begin a new work session.
    *   **End**: Terminate the entire session.
*   **Smart Reminders**: If a break notification is ignored, the app resends it at user-defined intervals.

### 3. Auto-Termination
*   **Idle Protection**: Automatically ends the session and clears notifications if the user does not interact with the "Relaxation Over" prompt within 5 minutes.

### 4. Deep Analytics & Logging
*   **Session-Wise History**: Every session (Start to End) is logged separately.
*   **Pie Chart Visuals**:
    *   **Session Level**: View Work vs. Break vs. Idle time for a specific task.
    *   **Global Level**: View long-term behavior patterns (e.g., % of breaks accepted vs. ignored).
*   **Firebase Firestore**: Real-time cloud syncing of all productivity data.

---

## 🛠 Tech Stack
*   **Language**: Kotlin
*   **UI Framework**: XML (ConstraintLayout, Material Design 3)
*   **Background Processing**: Jetpack WorkManager
*   **Database/Backend**: Firebase Firestore
*   **Analytics**: Custom Pie Chart Drawing (Canvas API)
*   **Storage**: SharedPreferences (State tracking)

---

## 📂 Project Structure

### Core Components
*   **`MainActivity.kt`**: Main entry point for setting durations and starting sessions.
*   **`FirebaseLogger.kt`**: Singleton for handling Firestore data flow (Sessions, Events, Global Logs).
*   **`NotificationHelper.kt`**: Manages Notification Channels, Vibrate settings, and UI prompts.
*   **`TimerReceiver.kt`**: BroadcastReceiver that handles all notification button actions.

### Background Workers (`WorkManager`)
*   **`WorkWorker.kt`**: Handles the work countdown and triggers the initial break prompt.
*   **`BreakWorker.kt`**: Handles the break countdown and triggers the post-break options.
*   **`ReminderWorker.kt`**: Manages the loop for ignored notifications.
*   **`TerminationWorker.kt`**: Handles the 5-minute inactivity auto-close logic.

### Analytics & UI
*   **`PieChartView.kt`**: Custom View for drawing interactive, labeled pie charts.
*   **`SessionListActivity.kt`**: Displays a history of all logged sessions.
*   **`SessionDetailActivity.kt`**: Shows detailed analytics for a single selected session.
*   **`ReportActivity.kt`**: Shows global behavior patterns across all sessions.

---

## 📊 Data Model (Firestore)

### `sessions` (Collection)
*   `sessionId`: Unique ID (UUID)
*   `taskName`: User-provided label
*   `startTime` / `endTime`: Timestamps
*   `status`: (ACTIVE, ENDED_BY_USER, AUTO_TERMINATED)
*   **`events` (Sub-collection)**:
    *   `event`: (BREAK_ACCEPTED, RESTART_CLICKED, etc.)
    *   `timestamp`: Date

### `user_logs` (Collection)
*   Global collection for long-term behavior analysis, storing all events from all sessions in one place.

---

## ⚙️ Setup Instructions

### 1. Firebase Configuration
1.  Create a project in [Firebase Console](https://console.firebase.google.com/).
2.  Add an Android App with package name `com.example.timerapp`.
3.  Download `google-services.json` and place it in the `app/` directory.
4.  Enable **Firestore Database** in Test Mode.

### 2. App Logo
1.  Right-click `res` folder -> **New** -> **Image Asset**.
2.  Select your logo image.
3.  Name it `ic_launcher`.
4.  Finish the wizard; the app and notifications will update automatically.

### 3. Gradle Sync
*   Ensure you have Gradle 8.5+ and JDK 17+ configured.
*   Click **Sync Project with Gradle Files** (Elephant Icon).

---

## 📝 Usage Guide
1.  Open the app and enter your desired **Work**, **Break**, and **Reminder** durations.
2.  Toggle **Vibration** preference.
3.  Click **Start Work Timer** and enter a task name.
4.  When the notification appears, use the action buttons to manage your flow.
5.  Visit **View History** at any time to see your productivity charts.
