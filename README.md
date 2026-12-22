# Mumba Med Hub (Android)

Offline 3rd-year medical study engine rewritten as a native **Android** application using **Kotlin**, **Jetpack Compose**, **Material 3**, and **Gradle (Kotlin DSL)**.

## Features
- **Home Dashboard:** Date focus banner with upcoming milestone countdown, daily motivational quote, study streak & badge pills, auto-advancing 4-slide hero banner, Clinical Case Library shelf, Study Toolbox grid, and recently added vault files.
- **2027 CBU-SOM Courses:** All 7 official courses split into 10 study tracks (Semester 1 & 2) with combined official course weighting (`MCS 310`, `MBS 330`, `MBS 340`) and 9 visual compartments per course.
- **Library & Media Vault:** Zero-permission file importing via Android Storage Access Framework (`OpenDocument`) for PDFs, slides, audio, video, and past papers, stored locally in app storage and opened via `FileProvider`.
- **Topics Tracker:** 4-stage progression (`Pending`, `Notes Reviewed`, `Cards Made`, `Revised`) with scheduled review intervals and direct file attachments per topic.
- **Flashcards & Active Recall:** Spaced-repetition review (`Hard 1d`, `Good 3d`, `Easy 7d+`), manual card creation, **manual image occlusion** drawing canvas (`PickVisualMedia`), and **Anki-style bulk import** (`.txt`, `.csv`, `.tsv` with separator auto-detection, column mapping, duplicate skipping, and optional row images).
- **Clinical Case Library:** Manual creation and filtering (specialty, difficulty, status) with an interactive 8-step clinical reasoning viewer.
- **Medical Dictionary:** Verified A–Z terms with search, subject filtering, bookmarks, clickable related terms, and manual term creation.
- **Performance Breakdown:** Quiz/test/exam simulation logging with overall accuracy KPIs, subject trends, and weakest-first topic mastery bars.
- **Achievement Centre:** 12 real progress-driven badges across 6 categories with unlock toast notifications.
- **2027 Schedule & Timetable:** Academic calendar milestones, weekly class timetable, daily study blocks, and today's due queue.
- **CA & Exam Calculator:** 40% CA / 60% Final calculator for standalone and auto-weighted combined official courses, plus required exam score grid (`C` to `A+`).
- **Settings & Backup:** Dark/Light theme toggle, student profile, course semester/priority editor, activity multipliers, JSON backup export/import, and app reset.

## Architecture & Persistence
- Single-activity Jetpack Compose app (`MainActivity.kt`) with `MainViewModel` (`StateFlow`).
- Local JSON state persistence (`mumba_med_state.json`) via `kotlinx.serialization` and local vault files inside `filesDir/vault/`.
- Original visual assets (icon and 4 illustrations) extracted directly into `app/src/main/res/drawable/` and adaptive mipmap icons.

## Build Requirements
- JDK 21
- Android SDK 36 (minSdk 26, targetSdk 36)
- AGP 9.1.1 / Gradle Kotlin DSL
