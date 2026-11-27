# MartialKingHcmus

MartialKingHcmus is the repository for the UniFlow mobile project. It contains the Android project, project documents, automation scripts, and the HTML project plan.

## Repository layout

```text
.github/workflows/  GitHub Actions for Pages deployment and Android CI
android/            Android Studio project (currently one app module)
docs/analysis/      Analysis documents and extracted text
docs/requirements/  Project requirements
docs/reports/       Project plan and generated reports
gen_sections/       Python source sections used to assemble the project HTML
scripts/            Python automation scripts
index.html          Root HTML entry point
```

`docs/design/` is reserved for design documents as they are added. The Android project currently contains the `app` module; no additional `core`, `data`, `domain`, or `feature` modules are configured.

## Confirmed technologies

- Android Gradle project with an existing app module and Kotlin test sources.
- Python scripts for assembling HTML from `gen_sections/` and generating report content.
- GitHub Actions for GitHub Pages deployment and Android build/test automation.

## Run the Android project

Open the `android/` folder in Android Studio and allow Gradle sync to complete. Configure the Android SDK in Android Studio or provide a local `android/local.properties` file; it is intentionally excluded from Git.

From PowerShell, the Gradle wrapper can also run the existing tasks:

```powershell
cd android
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

## Run the Python scripts

Run commands from the repository root with Python installed:

```powershell
python scripts\build_html.py
python scripts\generate_report.py
```

`build_html.py` assembles `gen_sections/` into `index.html` and the matching report under `docs/reports/`. `generate_report.py` writes its current first report section to `docs/reports/generated_report_part1.html`.

## Contributing

1. Create a branch from the team's current integration branch.
2. Make a focused change and run the relevant Android or Python checks.
3. Review `git status` and the diff; do not commit local SDK settings, credentials, or build outputs.
4. Commit with a descriptive message and open a pull request for review.
5. Keep the branch up to date with the integration branch and resolve conflicts before merging.
