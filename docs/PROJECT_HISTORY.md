# Project history and commit record

This document describes the Git history currently preserved in this repository. It does not invent or backdate development events.

## Preserved commits

The local repository currently contains these commits:

1. c8b6644 — Initial DailyPlanner project
2. f43db1f — Build verified Android debug APK
3. 77ef0a0 — Prepare DailyPlanner 2.0 final release

These commits are the actual preserved history. They do not provide a separate commit for every feature, screen, bug fix, or refactoring step. Earlier work that was not committed at the time cannot be reconstructed as authentic historical commits from the final source alone.

## Current release preparation

The final source snapshot is prepared for publication with:
- Java-only Android application source.
- Project-level build configuration and documentation.
- Local machine settings, build outputs, signing keys, and the previously submitted marketplace APK excluded from version control.

## Verification notes

The release build was installed and launched on an Android 16 (API 36) emulator. This is a smoke test, not a complete regression test across every feature or physical device. Android Lint could not be completed because its Gradle dependency was unavailable from the configured repositories. The project currently has no automated unit or instrumentation test source sets.

## Recommended future commit practice

For subsequent development, use separate commits when each meaningful change is completed, for example:
- feat(tasks): add task categories and priorities
- feat(habits): implement habit tracking
- fix(theme): apply selected theme consistently
- fix(reminders): improve notification scheduling
- docs: update setup and release instructions

These are examples for future work only; they are not claims about past commits.