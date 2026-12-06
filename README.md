# Passive Income Bot V1

Android companion app and optional Termux ledger for tracking legitimate, verified rewards.

## Important
- This app does not mine cryptocurrency or generate money by itself.
- It does not automate clicks, views, ad interactions, traffic, scraping, or platform actions.
- Reward entries are recorded only after the user verifies that a platform actually credited them.
- The $1–$3/day figure is a goal, not a promise or guaranteed return.
- No deposit or paid upgrade is required by this project.

## Android app
- Package: `com.tdp.passiveincomebot`
- Local dashboard and reward ledger
- Daily goal progress
- Local data storage on the device
- Exportable CSV ledger

## Build APK
GitHub Actions builds a debug APK on every push to `main`.
Open the repository's **Actions** tab, select the latest successful run, and download the `passive-income-bot-debug-apk` artifact.

## Termux companion
See `termux/passive_income_engine.py` for a simple local ledger and daily goal calculator. It does not connect to third-party platforms or perform automated earning actions.

## Privacy
All reward entries are stored locally in the app or in the Termux CSV file. No account credentials or API keys are collected.
