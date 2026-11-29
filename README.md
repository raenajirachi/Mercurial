# Mercurial

A 100% offline-first ADHD medication, caffeine, and daily routine tracker built as a single-file web app and Android APK. No accounts, no cloud sync, no ads, and no analytics.

## Features

### Overview and Pharmacokinetic Curve
- **Status and Curve Swipe:** Switch between today's active dose status and a pinch-to-zoom 24-hour pharmacokinetic curve comparing stimulant levels against caffeine overlap.
- **Medication Profiles:** Built-in curves for Lisdexamfetamine (Elvanse, Vyvanse), Methylphenidate (Concerta XL, Medikinet XL, IR), Dexamfetamine, Mixed Amphetamine Salts, and non-stimulants (Atomoxetine, Guanfacine, Clonidine, Viloxazine, Bupropion, Modafinil), plus custom or generic entries.
- **Adherence and Supply:** 7-day adherence strip, pill supply counter with automatic low-supply alerts, and doctor check-in reminders.

### Intake Tracking
- **Favorites-First Logging:** Pin up to 4 everyday drinks or meals for one-tap logging.
- **Regional Presets:** Searchable library tailored to UK, US, EU, Canada, Australia, and international staples.
- **Stimulant-Aware Checks:** Tracks daily caffeine (mg), hydration, and protein, and flags Vitamin C logged within 1 hour of a dose.

### Journal
- **Low-Friction Capture:** 1-tap quick stamps, optional daily notes with dose linking, and categorized quick capture for tasks, thoughts, and body/side effects.

### Privacy and Security
- **Local-Only Storage:** All logs stay on your device in `localStorage`.
- **PIN Lock:** Optional 4-digit PIN (2,000-round salted SHA-256) with brute-force lockout, 60-second background auto-lock, and local security question recovery.
- **Strict CSP:** Blocks external scripts and limits network access strictly to read-only GitHub Releases update checks.
- **Anonymous Doctor Export:** Print/PDF or plain-text clinician summaries over 7, 30, or 90 days. Name, age, tasks, and personal thoughts are never included.
- **Safe Backups:** Export and restore local JSON backups (authentication hashes are stripped automatically on export).

### Appearance
- Dark and light modes with 4 accent palettes: Mint, Amber, Indigo, and Rose.

## Install

### Android (APK)
1. Open the [Releases](https://github.com/raenajirachi/Mercurial/releases) page on your phone.
2. Download the latest `.apk` file and install it.
3. When a new release is published, Mercurial can check for updates from Settings without wiping your saved logs.

### Browser (Local)
Download `index.html` from the repository and open it directly in any modern mobile or desktop browser.

## Screenshots

<!-- Upload screenshots to a /screenshots folder in your repo, then uncomment below -->
<!--
<p align="center">
  <img src="screenshots/overview.png" width="30%" alt="Overview screen" />
  <img src="screenshots/curve.png" width="30%" alt="Pharmacokinetic curve" />
  <img src="screenshots/intake.png" width="30%" alt="Intake tab" />
</p>
-->

## Medical Disclaimer

Mercurial is a personal logging tool, not a medical device and not a substitute for professional medical advice, diagnosis, or treatment. Active windows and stimulant/caffeine curves are rough mathematical estimates based on general averages and vary from person to person. Always follow your prescriber's instructions before changing your medication or dosage.

## License

Released under the MIT License.
