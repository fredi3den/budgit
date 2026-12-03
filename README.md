# Budgit

A simple monthly budget planner for Android. Everything is stored on the phone, with no account and no internet.

## Features
- Monthly income, budgets and saving goals
- Donut chart: tap a slice to see its amount; a warning shows when you plan more than you earn
- Saving goals: add or withdraw money, a monthly contribution that can be added automatically on the 1st, estimated completion date, deposit history
- Icon and color for every item, tap any item to edit, undo after deleting
- Light/dark mode that follows the phone (wallpaper colors on Android 12+)
- Export and import a backup (JSON) from the ⋮ menu

## Install on your phone
Every push to `main` builds an APK with GitHub Actions.
1. On your phone, open the repository on GitHub → **Releases** → the newest **Budgit build N**.
2. Download `budgit-N.apk` and open it. Allow installing from your browser if Android asks.
3. A newer build installs over the old one and keeps your data.

The signing key (`app/budgit.keystore`) is in the repository so every build can update the previous one. Keep the repository private.
