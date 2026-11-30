# Changes made to the original project

AM Call Assistant is a derivative work of **JemRec**, created by Yevhen
Yemchynskyi (<https://github.com/jemcik/JemRec>) and licensed under the Apache
License, Version 2.0.

This file lists the changes made in this fork. Apache 2.0 section 4(b) requires
that modified files carry prominent notices stating that they were changed:
each Markdown file changed by this fork says so at the top and points here. The
upstream copyright and licence text are retained in [LICENSE](LICENSE), and the
upstream notices are retained in [NOTICE.md](NOTICE.md). No part of the upstream
licence has been removed.

## 1.4 — changes in this release

### Finding adbd on the phone

- A new **Settings → Setup → ADB over Wi-Fi port** field accepts an explicit
  port (1–65535), or stays empty for Auto.
- `AdbPort.candidates()` tries, in order and without duplicates: the explicit
  port, `service.adb.tcp.port` (set by `adb tcpip`, Termux or a fork), the
  mDNS-discovered Wireless debugging port, then 5555. Connections are only to
  `127.0.0.1`, so the port must be listening on the phone itself.
- Setup now attempts a connection when a port is known **even if Wireless
  debugging is reported off**, so an adbd already started by another tool is
  found. A successful connection skips pairing; Settings → Setup shows the
  live connection and the port it is on ("no pairing needed").
- First-run setup offers the same port as a collapsed "ADB already running?
  Enter its port" option on the pairing and connection cards, for a phone
  whose `service.adb.tcp.port` cannot be read. Saving a port tries it at once;
  leaving it empty returns to Auto.
- The ADB connection and port rows are hidden when **Shizuku** is the setup
  method: that route has no ADB port, no pairing and no ADB session to report.
- Version bump: 1.3 (code 4) → **1.4 (code 5)**; changelog `5.txt`.

## 1.3 — changes in that release

### Contact database

- AM Call Assistant keeps its own SQLite copy of the phone's contacts, **one row
  per contact**. `PhoneContacts` reads the system provider; `ContactDatabase`
  owns `amca_contacts.db` and never writes back to the phone. Every number is
  stored as digits with a leading `+` kept when the phone number had one —
  spaces, brackets and dashes are removed — and all the numbers of one contact
  live in that single row. Search and the Query action work with or without the
  `+`. Version 2 of the database
  migrates version 1's number-per-row data and keeps the user's own fields.
- A new **Contact Database** activity (Settings → Contacts) shows the copy in a
  **RecyclerView**. Tap a row to edit AM Call Assistant's own fields: nickname,
  notes, email, birthday and relationship. **Update database from phone**
  re-reads the phone, keeping those values, updating changed names and numbers,
  and removing contacts that are gone.
- A fourth Tasker action, **AM Call Assistant Query**, asks for a mobile number
  or contact name and looks it up in the copy — by number, exact name, part of a
  name in a sentence, or a name used in a greeting. Numbers match with or
  without any country or trunk prefix, in either direction: `PhoneNumbers`
  compares digit suffixes with a short-subscriber minimum rather than keeping a
  list of calling codes. It finishes with local variables for the rest of the
  task: `%amca_found`, `%amca_name`, `%amca_number`, `%amca_numbers` (all of a
  contact's numbers), `%amca_nickname`, `%amca_notes`, `%amca_email`,
  `%amca_birthday` and `%amca_relationship`. The edit activity asks Tasker for
  a short synchronous finish and advertises those variables in its picker
  (`TaskerResult`, following Tasker's published plugin protocol). Calling and
  answering actions no longer set them implicitly.
- The Toggle plugin action is renamed **AM Call Assistant Toggle** (its blurb
  changed with it).
- The RecyclerView dependency and its verification hashes were added; new tests
  cover sync, edits surviving an update, removals, lookup and variables.

### Silent machine calls

- A new Settings switch, **Silence callers during messages**, is on by default.
  While the answering or calling machine holds the call, the shell daemon sets
  `STREAM_VOICE_CALL` to 0 and mutes its stream flag — volume zero alone left
  some sound on some phones — so the caller cannot be heard from the earpiece
  or speaker. The mute is applied as the call is answered, the level at the
  beep. The greeting is played on a separate track aimed at the call's
  uplink, so the caller still hears it, and their voice is still captured: only
  the phone's output is silenced.
- The volume before the silence is saved in a marker file and restored when the
  message ends, you take the call, the call ends, or the daemon restarts.
  The value is sent to the recorder in a fourth field of the answering wire
  (`AnswerSettings` still reads the older three-field form, defaulting to on).

### Tasker actions and editors

- The **AM Answering Machine** Tasker action now finishes its pending result on
  every path. Previously an action that returned no variables was left pending
  and Tasker could abandon it before the call was taken.
- **Answer after** in that action is a typed seconds field, as in the app's
  Answering Machine editor — any positive number up to three digits, empty for
  App's Setting — instead of a fixed list of radio buttons. The fire path
  resolves any positive value, not just the old presets.
- **Play greeting** is now a toggle in the Answering Machine editor, the Calling
  Machine editor and both Tasker editors. While a preview plays the button reads
  **Stop greeting**, and tapping it stops immediately and releases the audio
  track. It works for recorded, typed and file greetings.
- The Contact Database screen uses the same Material 3 top bar as the other
  activities; its list stays a RecyclerView.
- The call-mute is re-asserted throughout a message, because Android can clear
  it when the route or mode moves. Volume zero alone could still leak sound on
  some phones, so the stream mute flag is applied as well.

### Version

- 1.2 (code 3) → **1.3 (code 4)**, release changelog
  `fastlane/metadata/android/en-US/changelogs/4.txt`. Settings → About now
  shows the version name and code together: **1.3 (4)**.

## 1.2 — changes in that release

### Setup modes

- Fresh installs pick a bootstrap once: **native** (this phone's own Wireless
  debugging and ADB pairing, the default) or the optional **Shizuku** route.
  Installs made before the question existed keep their native route.
- On the Shizuku route the shell work — granting WRITE_SECURE_SETTINGS and
  notification access, re-asserting the off-Wi-Fi shield and starting the
  recorder — runs through `ShizukuShell` whenever Shizuku has granted access.
  No pairing code, mDNS, Wireless debugging or ADB identity is needed.
  Native setup is unchanged.
- `ShizukuProvider` declares `android.permission.INTERACT_ACROSS_USERS_FULL`, so
  Shizuku and forks such as Shizuku-Next list AM Call Assistant in their
  authorised-apps list and hand it their binder. Readiness is the binder plus
  permission, not a particular Shizuku package name; binder, death and
  permission listeners recheck setup as soon as access arrives. The app is
  visible in Shizuku without first being granted from inside AM Call Assistant.
- The Shizuku route now finishes once: after `finish()` succeeds, setup reaches
  **READY** instead of returning to "starting the recorder" for ever.
- **Settings → Setup → Mode of operation** shows whether AM Call Assistant is
  connected with Shizuku or running in native mode, and switches between them.
  Switching saves the new route and runs its setup steps again; recordings,
  permissions and pairing are kept.

### Contact picking

- Contacts are read inside the app, one row per phone number (a contact with two
  numbers appears twice), searchable by name or number. The same picker is used
  in the Calling Machine editor, the **AM Calling Machine** Tasker action and
  Whose calls.
- In the Calling Machine and Tasker number fields the dropdown is attached to
  the field: tapping it shows all contacts, typing in that same field filters
  the list, and picking a row fills the number and closes the dropdown. There
  is no separate contact-search box and no close button; the menu is the width
  of the field rather than the screen.
- Whose calls keeps its inline panel with its own search box, because adding
  several contacts has no other field to type into.

### Release

- Version bump: 1.1 (version code 2) → 1.2 (version code 3); release changelog
  `fastlane/metadata/android/en-US/changelogs/3.txt`. New tests cover the
  Shizuku manifest contract, setup decisions for both routes, the Settings mode
  summaries and contact filtering. Settings screenshots were re-recorded.

## 1.1 — changes in that release

### Answering Machine profiles

- The answering machine became a list of profiles. A radio button selects the
  default one, whose greeting, ring delay, Do Not Disturb choice and call
  duration are used; each profile can be edited or deleted, and **New profile**
  opens an empty one. The master switch, test call, carrier check and SIM choice
  remain app-wide.
- Each profile has its own recorded, typed, audio-file or inherited greeting;
  recorded takes are stored per profile (`AnswerProfiles`, `AnswerGreetings`).
  Changing the default syncs the new greeting and settings to the recorder.
- One-time migration: an existing install with non-default answering settings or
  a greeting gets a single profile named *My greeting*; a fresh install starts
  empty.
- The answering screen moved delay, DND, duration and greeting controls out of
  dialogs into inline fields, capsules and radio rows, with a take timer.

### Calling Machine

- A new settings screen with profiles that place outgoing calls, play that
  profile's greeting and stay in the call for a chosen duration. Profiles hold
  number/contact, schedule, duration, busy behaviour and greeting; the editor
  lives in a second pane with Save/Back in the app bar.
- Schedule choices: minutes or seconds from now, a picked date and time, or
  **Tasker trigger** — a profile the app never starts itself; only the plugin
  action places that call.
- Exact alarms (`SCHEDULE_EXACT_ALARM`) are requested and the shell daemon dials
  (the app has no `CALL_PHONE`); numbers are validated, emergency numbers
  refused, and a fired profile is switched off until saved again.
- Each profile has its own greeting, uploaded only for its call; the answering
  greeting is restored afterwards. Calls are marked in recordings via the
  `JEMREC_CALLING` file tag.

### Tasker plugin

- A third action, **AM Calling Machine**, was added; it places a call with the
  number, duration, busy behaviour, greeting and greeting delay given in the
  action. The answering action answers the ringing call once with its own
  settings and restores the app's afterwards.
- Both actions gained a **profile dropdown** (`ProfileDropdown`): **Custom**
  uses the fields typed in the action; a saved profile's current values are read
  when the action fires, and changing a field returns the dropdown to Custom.
  A profile's relative minutes/seconds start when the action runs, a Tasker
  trigger calls at once, and a picked date/time profile is rejected by the
  action.
- A **Record** greeting capsule can use a profile's existing recorded greeting;
  no new recording can be made in a Tasker editor. One **Play greeting** button
  plays the selected Text/File/Record source.
- The config format went from version 2 (1.0) to version 8: v3 audio path, v4
  calling fields, v5 millisecond greeting delay, v6 greeting type, v7 the two
  profile ids and v8 the id of a greeting recorded while Custom is selected.
  All older versions still parse with their old behaviour.

### Greetings and voices

- Greetings can be audio files from storage (MP3, M4A/AAC, WAV, Ogg, FLAC and
  other phone-supported formats), picked with the system file picker or given
  by path/URI; Android's decoder converts them to 16-bit 48 kHz mono PCM, capped
  at 30 seconds (`AudioGreeting`, `FilePath`).
- Voice pickers are searchable and a tap selects a voice and closes the picker.
- The greeting delay is settable in milliseconds in profiles and the Tasker
  calling action (`0` = immediately, default `1000` ms).
- **Answer after** accepts any positive number of seconds; **Longest message**
  became **Call duration**, accepting any number of seconds (`0` = no limit).
- Editor activities use `adjustResize` and greeting fields are brought into
  view when the keyboard opens (`GreetingFieldFocusTest`).

### Shell daemon, docs and tests

- The shell recorder gained an `armCall` path and a `U` command to arm the
  recorder, dial, wait the configured delay, play the greeting with the
  microphone muted, and respect the call duration; emergency numbers are
  rejected before dialling.
- Screenshots, `docs/ARCHITECTURE.md`, `docs/SETUP.md`, `docs/setup.html`, the
  website generator, the release changelog (`fastlane/.../2.txt`) and the
  1.1 release notes were updated. New tests cover audio greetings, file paths,
  the voice picker, greeting-field focus and the expanded plugin protocol.
- Version bump: 1.0 (version code 1) → 1.1 (version code 2).

## 1.0 — changes made when the fork was created

- **Identity and packaging.** The app is named *AM Call Assistant*, its package
  is `com.adiraimaji.amcallassistant`, and a new logo (`icon/icon.svg`) is used
  for the launcher icon, themed icon and Quick Settings tile. The release APK is
  `AM-Call-Assistant.apk` and the debug APK is `AM-Call-Assistant-Debug.apk`; the
  release asset uploaded to GitHub uses the fixed release name so the in-app
  updater can download it.
- **Versioning.** This fork starts at 1.0; JemRec's earlier versions and
  changelogs are not part of its release history.
- **Tasker / Locale actions.** *Toggle AM Call Assistant* replaces *Main service
  on/off* and *AM Answering Machine* replaces *Answering machine controls*.
  Tasker variables written in a greeting (`%BATT`, `%LOC`, `%name`) are replaced
  with their values before the greeting is spoken, using Tasker's documented
  `VARIABLE_REPLACE_KEYS` protocol; variable names are never read out literally.
- **Duration field.** The answering action uses a free-text number of seconds
  instead of a fixed list: empty follows *App's Setting*, `0` means no limit,
  and a variable such as `%LONGEST` is resolved when the action fires.
- **One-shot answering action.** Firing *AM Answering Machine* answers the call
  ringing at that moment, once, with the action's own settings, then restores
  the app's answering settings. A run with no call leaves them untouched.
- **Greeting editor.** Typed greetings gained a *Play* preview.
- **In-app updates.** Opening the app checks GitHub for a newer release and
  shows its release notes with *Install* / *Cancel*; installing downloads the
  release APK and hands it to Android's installer. JemRec's setting only opened
  the releases page in a browser. A manual *Check for Update* row was added to
  Settings.
- **Builds.** Gradle runs `shellserver/build.ps1` on Windows and
  `shellserver/build.sh` on Unix so Android Studio builds work on both without
  a bash toolchain. JemRec's own third-party notices (libadb-android, Bouncy
  Castle, Conscrypt, scrcpy, fonts, artwork) are retained in `NOTICE.md`, and
  the scrcpy modifications are itemised in `shellserver/PATCHES.md`.

## Files changed by this fork

Grouped summary of the files touched since upstream (new files included):

- **Docs and metadata:** `README.md`, `NOTICE.md`, `CHANGES.md`,
  `docs/ARCHITECTURE.md`, `docs/SETUP.md`, `docs/setup.html`,
  `fastlane/metadata/android/en-US/changelogs/`.
- **App (Kotlin and resources):** `app/src/main/AndroidManifest.xml`,
  `answering/` (including the new `AnswerProfiles.kt`, `AnswerGreetings.kt`,
  `AudioGreeting.kt`), `audio/FilePath.kt`, `calling/`, `capture/`, `recorder/`,
  `recordings/`, `tasker/` (including the new `CallingEditActivity.kt`,
  `ProfileDropdown.kt`, `TaskerGreetingEditor.kt`, `TaskerResult.kt`), the new
  `contacts/` package (`ContactDatabase.kt`, `PhoneContacts.kt`,
  `PhoneNumbers.kt`, `ContactDatabaseActivity.kt` and its layouts), `capture/`
  (`CallSilence.kt`), `system/` (the new `Shell.kt`
  and `ShizukuShell.kt`), `ui/` (including the new `CallingMachineScreen.kt`,
  `ContactPickerDialog.kt`, `InlineEditor.kt`, `VoicePickerDialog.kt`) under
  `app/src/main/java/com/adiraimaji/amcallassistant/`, plus their tests
  (including `GreetingFieldFocusTest.kt`, `ContactPickerTest.kt`,
  `ContactDatabaseTest.kt`, `PhoneNumbersTest.kt`, `QueryFireTest.kt`,
  `TaskerResultTest.kt` and `ShizukuManifestTest.kt`) and UI screenshots.
- **Shell daemon (Java):** `shellserver/src/com/adiraimaji/amcallassistant/shell/`
  (`AnswerMachine.java`, `AnswerSettings.java`, `Commands.java`, `Wire.java`).
- **Build and site tools:** `gradle.properties`, `tools/build_site.py`.

## Release notes

- Fork-wide overview: [README.md — Differences from JemRec](README.md#differences-from-jemrec)
- 1.3 / version code 4: [`fastlane/metadata/android/en-US/changelogs/4.txt`](fastlane/metadata/android/en-US/changelogs/4.txt)
- 1.2 / version code 3: [`fastlane/metadata/android/en-US/changelogs/3.txt`](fastlane/metadata/android/en-US/changelogs/3.txt)
- 1.1 / version code 2: [`fastlane/metadata/android/en-US/changelogs/2.txt`](fastlane/metadata/android/en-US/changelogs/2.txt)
