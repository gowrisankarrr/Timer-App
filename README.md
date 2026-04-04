# TimerApp - Work-Break Productivity Timer

TimerApp is a robust Android Kotlin application designed to help users manage their work-life balance using a dynamic Work-Break timer. It tracks user behavior, logs productivity sessions, and provides deep analytics through visual charts, all while ensuring reliability in the background.

---

## 🚀 Key Features

### 1. Dynamic Timer Management
*   **User-Defined Durations**: Set custom minutes for Work and Break intervals using chips (10, 20, 30, 40m) or manual input.
*   **Task Naming**: Label your sessions (e.g., "Coding", "Meeting") for detailed tracking.
*   **Background Reliability**: Powered by `WorkManager` to ensure timers run even if the app is closed or the phone is restarted.

### 2. Interactive Notifications & Feedback
*   **"Time to Relax"**: Triggered after work completion with an "OK" button to start a break.
*   **End-of-Session Feedback**: Users can "End" a session directly from notifications and provide input on **distractions or issues faced**.
*   **Inline Remote Input**: Enter feedback directly into the notification without opening the app.

### 3. Session History & List View
*   **Message-Style List**: Browse through past sessions in a clean, scrollable card-based list (similar to messaging apps).
*   **Detailed Cards**: Each card shows the **Task Name**, **Date**, and **Actual Duration** (e.g., "Actual Time: 45 min").
*   **Manual Controls**: Mark active sessions as completed or delete unwanted ones with a single tap.

### 4. Advanced Analytics (Dual Pie Charts)
Every session features two distinct analytics views:
1.  **Behavior Breakdown**: A pie chart showing how you interacted with notifications (e.g., "Break Accepted", "Task Completed Manually").
2.  **Time Distribution**: A precise pie chart showing time spent in **Work**, **Break**, and **Idle** states.

---

## 🛠 Tech Stack
*   **Language**: Kotlin
*   **UI Framework**: XML (ConstraintLayout, RecyclerView, Material Design 3)
*   **Background Processing**: Jetpack WorkManager
*   **Database/Backend**: Firebase Firestore (Real-time syncing)
*   **Analytics**: Custom Pie Chart Drawing (Canvas API)
*   **Storage**: SharedPreferences (Local state tracking)

---

## 📂 Project Structure

### Core Activity Screens
*   **`MainActivity.kt`**: Entry point for duration selection and starting sessions.
*   **`ReportActivity.kt`**: Scrollable list of all session cards with dates and durations.
*   **`SessionDetailActivity.kt`**: Full-screen view showing detailed dual-pie charts and distractions for a specific task.

### logic & Services
*   **`FirebaseLogger.kt`**: Singleton handling session creation, auto-completion of old tasks, state updates, and Firestore syncing.
*   **`NotificationHelper.kt`**: Manages channels and rich notifications with `RemoteInput`.
*   **`TimerReceiver.kt`**: Handles broadcast actions from notification buttons and text inputs.

---

## 📊 Data Model (Firestore)

### `sessions` (Collection)
*   `sessionId`: Unique ID (UUID)
*   `taskName`: User label
*   `startTime` / `endTime`: Timestamps
*   `status`: (IN_PROGRESS, COMPLETED)
*   `totalTimeMinutes`: Calculated actual duration
*   `workMs` / `breakMs` / `idleMs`: Precise time tracking per state
*   `distractions`: User notes on session quality
*   **`logs` (Sub-collection)**: Individual interaction events (e.g., "BREAK_TRIGGERED").

---

## ⚙️ Setup Instructions

### 1. Firebase Configuration
1.  Add `com.example.timerapp` to your Firebase project.
2.  Place `google-services.json` in the `app/` directory.
3.  Enable **Firestore Database**.

### 2. App Icon
1.  Use Android Studio's **Image Asset Studio** to set your `ic_launcher`.
2.  Ensure `ic_launcher` and `ic_launcher_round` are present in `mipmap` folders.

---

## 📝 Usage Guide
1.  Open the app, select a preset duration chip or enter manually.
2.  Enter a **Task Name** and tap **Start Work Timer**.
3.  Use notifications to manage your flow (OK for break, Restart for work, End to finish).
4.  Navigate to **View Session History** to analyze your productivity patterns across different days.
