# Gym Tracker

A personal gym tracker for Android. It works fully offline and keeps all data on your phone.

- **Today**: the workout planned for today. Log the weight and reps for each set. The ✓ button fills in last time's weight and your target reps in one tap.
- **Plan**: pick training and rest days, name each day (Push, Pull and so on), and add exercises with target sets and reps.
- **Progress**:
  - **Day**: progress for each workout day, exercise by exercise.
  - **Week**: workouts done, volume, and best sets compared with earlier weeks.
  - **Exercise**: a chart for any single lift.
- **Body**: height, weekly weigh-ins, BMI against the healthy range (Standard or Asian ranges), and change week by week.

---

## Get the app on your phone (one-time setup, about 10 minutes)

The project has to be turned into an installable file (an APK). GitHub can do that for free, so you don't need to install anything on your computer.

### 1. Put the project on GitHub (use a computer)

1. Sign in at [github.com](https://github.com), or create a free account.
2. Click **+** (top right), then **New repository**. Name it `gym-tracker`, choose **Private**, and click **Create repository**.
3. On the new repository page, click **uploading an existing file**.
4. Unzip `GymTracker.zip`. Open the `GymTracker` folder, select **everything inside it**, and drag it into the browser window. Then click **Commit changes**.
   - The folder includes a hidden `.github` folder, and the build needs it. On a Mac, press **Cmd + Shift + .** in Finder to show hidden folders before selecting. On Windows, it's visible by default.
   - When the upload finishes, the repository should list `.github`, `app`, `gradle`, `build.gradle`, `gradlew` and a few other files.

### 2. Let GitHub build the APK

1. Open the **Actions** tab of your repository. A run called **Build APK** starts on its own.
2. Wait about 5 minutes for a green tick.

### 3. Install it on your phone

1. On your phone, open your repository at `github.com/<your-username>/gym-tracker` and sign in.
2. Tap **Releases**, open the newest build, and tap **GymTracker.apk** to download it.
3. Open the downloaded file. If Android asks, allow your browser to install apps.
4. If Google Play Protect warns about an unknown app, tap **More details**, then **Install anyway**. This happens because the app isn't from the Play Store.

---

## Updating to a new version

1. Upload the changed files to the same repository. GitHub replaces files with the same name.
2. Wait for the new green build, then download and install the new APK over the old app.

Your data stays. Every build is signed with the same key (`app/debug.keystore`), so Android treats it as an update.

**Don't uninstall the app before updating.** Uninstalling deletes its data.

## Your data

Everything is stored in the app's private storage on the phone.

To make a backup, tap the sliders icon (top right), then **Back up now**, and save the file to Google Drive or Downloads. Do this every few weeks. **Restore from a backup** on the same screen brings it back, for example on a new phone.

## If something goes wrong

- **No run appears under Actions.** The `.github/workflows/build.yml` file didn't upload. In the repository, click **Add file**, then **Create new file**. Name it `.github/workflows/build.yml`, paste in the contents of that file from the zip, and commit.
- **The run shows a red cross.** Open the run, open the failed step, copy the error text and send it to Claude.

## Building without GitHub (optional)

1. Open the `GymTracker` folder in Android Studio and wait for the sync to finish.
2. Choose **Build**, then **Build App Bundle(s) / APK(s)**, then **Build APK(s)**.

## What's inside

- `app/src/main/assets/index.html`: all the screens and logic. It's a single file with the fonts built in.
- `app/src/main/java/.../MainActivity.java`: a small Android wrapper. It saves data to a file on the phone and handles backup files.
- `.github/workflows/build.yml`: the GitHub build that creates the APK and publishes it as a release.
- `licenses/`: licences for the bundled fonts (Anton and Fira Sans, SIL Open Font License).
