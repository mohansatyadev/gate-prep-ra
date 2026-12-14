# GATE Prep

An Android app for tracking syllabus coverage for **GATE 2027**, for two papers:

- **RA · Robotics and Automation:** Part A, Part B1 and General Aptitude (Part B2 is left out).
- **EE · Electrical Engineering:** all 10 sections and General Aptitude.

On first launch the app asks which paper you're preparing for. You can switch later in Settings.

Tick subtopics as you study. A topic counts as covered only when every subtopic in it is ticked.
Keep notes, photos and PDFs with each topic for revision.

It works fully offline and asks for no permissions. All data stays on your phone.

## Features

- **Syllabus checklist**
  - RA: 7 subjects, 26 topics and 176 subtopics.
  - EE: 11 subjects, 30 topics and 197 subtopics.
  - Each subtopic shows the date you covered it.
  - Progress for each paper is kept separately. General Aptitude is the same in both papers, so its progress is shared.
- **Dashboard**
  - Overall % covered, topics done and days to the exam.
  - Marks-weighted coverage, once you enter each subject's marks.
- **Pace**
  - Subtopics per day needed to finish by your target date, against your pace over the last 7 days.
  - A projected finish date.
- **Activity heatmap** with your current and best study streak.
- **Revision**
  - Mark a topic as revised today.
  - Flag weak topics.
  - A "Revise next" list puts covered topics you haven't studied for the longest first.
- **Notes and files per topic:** a text note, camera photos, gallery images and PDFs. Photos open full screen with pinch-to-zoom.
- **Backup and restore:** export everything, including photos and PDFs, to one `.zip` file and restore it on any phone.

## Requirements

- An Android phone running **Android 12 or newer**.
- To build the app yourself (optional): a Windows, macOS or Linux computer with **[Android Studio](https://developer.android.com/studio)**. Android Studio includes the Java version the build needs.

## Installing the app

There is no Play Store listing. The quickest way is to download the ready-built APK from
[Releases](https://github.com/mohansatyadev/gate-prep-ra/releases); no computer is needed.

### Quick install: download the APK

1. On your phone, open the [latest release](https://github.com/mohansatyadev/gate-prep-ra/releases/latest)
   in a browser where you're signed in to GitHub. The repository is private, so the file only appears when you're signed in.
2. Under **Assets**, tap the `.apk` file (for example `gate-ra-prep-v1.0.apk`) to download it.
3. Open the downloaded file and tap **Install**.
   - If Android asks, allow your browser or Files app to **install unknown apps**.
   - If Play Protect warns that it doesn't recognise the app, choose **Install anyway**.

The release APKs are debug-signed. A newer release installs over an older one and keeps your data
as long as both were built on the same computer. If Android reports a signature mismatch, export a backup
(**Settings › Export backup**), uninstall, install the new version and restore.

### Build it yourself

Build the app on your computer and install it on your phone. Pick **one** of options A, B and C below.

#### 1. Get the code

This repository is private, so sign in to GitHub first.

With the [GitHub CLI](https://cli.github.com/):

```sh
gh auth login
gh repo clone mohansatyadev/gate-prep-ra
```

Or with plain git, which asks for your GitHub sign-in:

```sh
git clone https://github.com/mohansatyadev/gate-prep-ra.git
```

#### 2. Prepare your phone (options A and B)

1. Turn on **Developer options**: open **Settings › About phone**, then tap **Build number** 7 times.
   On Samsung phones it is under **Settings › About phone › Software information**.
2. Open **Settings › Developer options** and turn on **USB debugging**.
3. Connect the phone with a USB cable and tap **Allow** when it asks to trust the computer.

Prefer no cable? Use **Wireless debugging** in Developer options. In Android Studio, open
**Device Manager › Pair Devices Using Wi-Fi** and scan the QR code with your phone.

#### Option A: Android Studio (easiest)

1. Open Android Studio and choose **File › Open**, then select the `gate-prep-ra` folder.
2. Wait for the Gradle sync to finish. The first sync downloads dependencies and can take a few minutes.
3. Pick your phone in the device menu in the toolbar, then click **Run ▶**.

The app is installed as **GATE Prep** and opens on your phone.

#### Option B: Command line

Build and install straight onto the connected phone.

On Windows (PowerShell), point `JAVA_HOME` at the Java that ships with Android Studio:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat installDebug
```

On macOS or Linux:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # macOS path
./gradlew installDebug
```

On Linux, `JAVA_HOME` is the `jbr` folder inside your Android Studio install.

#### Option C: Copy the APK file to the phone (no USB debugging)

1. Build the APK. Use the Windows command below, or `./gradlew assembleDebug` on macOS and Linux:

   ```powershell
   .\gradlew.bat assembleDebug
   ```

2. The file is created at `app/build/outputs/apk/debug/app-debug.apk`.
3. Copy it to your phone by USB, Google Drive, email or any other way.
4. On the phone, open the file with the **Files** app and tap **Install**.
   - If Android asks, allow your Files app to **install unknown apps**.
   - Play Protect may warn that it doesn't recognise the app. That's expected for an app you built yourself: choose **Install anyway**.

## Updating

Download the APK from the newest release, or pull the latest code (`git pull`) and build it again.
Installing over the existing app **keeps** your ticks, notes and files.

> **Uninstalling the app deletes all of its data.** Before uninstalling or switching phones,
> open **Settings** in the app, tap **Export backup** and keep the `.zip` somewhere safe.

## Your data

- Everything is stored inside the app on your phone. There are no accounts, no internet access and no tracking.
- In **Settings › Backup**, **Export backup** saves progress, notes, photos and PDFs to one `.zip` file, and **Restore** brings it back.
- Android's automatic Google backup saves your progress and notes, but **not** photos and PDFs. These are left out to stay under Android's 25 MB backup limit. Use the in-app backup to keep your files.

## For developers

| | |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Min / target SDK | 31 (Android 12) / 37 |
| Build | Gradle 9.5, Android Gradle Plugin 9.3 |
| Storage | One JSON file (`progress.json`) written atomically; no database |

```
app/src/main/
├── assets/syllabus_*.json    # one syllabus per paper (RA, EE): subjects › topics › subtopics
└── java/com/example/gate_prep_ra/
    ├── data/                 # syllabus loading, progress model, repository (files, backup)
    ├── domain/Stats.kt       # pure progress, pace, streak and revision calculations
    └── ui/                   # view model, navigation, screens, shared components, theme
```

Run the unit tests:

```sh
./gradlew testDebugUnitTest
```

### Editing the syllabus

Each paper's syllabus is a JSON file in `app/src/main/assets/`: `syllabus_ra.json` and `syllabus_ee.json`.
Progress is saved against each subtopic's `id`:

- You can rename subtopics or add new ones freely.
- Changing or removing an `id` drops the progress saved for it.
- Ids must not repeat across papers, except General Aptitude, which uses the same ids in every paper so its progress is shared.

To add another paper, add its JSON file (with a unique `"code"`) and list it in `Syllabus.ASSETS`.
The unit tests check that every syllabus file loads and that ids don't clash.
