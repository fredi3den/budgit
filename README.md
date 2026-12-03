# Budgit

A simple monthly budget planner for Android. Everything is stored on the phone, with no account and no internet.

## Features
- **Home:** monthly income, budget health score (0–100) with tips, donut overview, your goals at a glance
- **Budgets:** categories (fixed costs, living, fun, other) that double as filters; monthly, quarterly or yearly amounts (yearly bills are spread over 12 months); quick start with typical Swiss costs
- **Saving goals:** deadline planner ("save CHF X a month to make it"), a "what if" slider, deposits and withdrawals, optional automatic monthly contribution on the 1st, deposit history, confetti when you reach a goal
- Playful design: warm cream, coral, mint and sunny yellow, Nunito font, smooth animations
- Everything stays on the phone; export and import a backup (JSON) from the ⋮ menu on the income card

## Install on your phone
Every push to `main` builds an APK with GitHub Actions.
1. On your phone, open the repository on GitHub → **Releases** → the newest **Budgit build N**.
2. Download `budgit-N.apk` and open it. Allow installing from your browser if Android asks.
3. A newer build installs over the old one and keeps your data.

The signing key (`app/budgit.keystore`) is in the repository so every build can update the previous one. Keep the repository private.
