# Singularity

An Android application built with Kotlin and Jetpack Compose. The project includes an AI service layer, audio recording, work-log features, task and project screens, a dashboard, local data models, and a "Run Anywhere" workflow.

## Key areas

- `ui/` — Compose screens for the dashboard, tasks/projects, assistant/settings, and work log
- `services/AIService.kt` — AI integration service
- `AudioRecorder.kt` — device audio recording support
- `data/` — application models and repository layer
- `ARCHITECTURE.md` and `IMPLEMENTATION_GUIDE.md` — deeper technical notes

## Build and run

Open the project in Android Studio, or build a debug APK from the repository root:

```powershell
.\gradlew.bat assembleDebug
```

## Notes

`local.properties` is machine-specific and must not contain shared credentials. Review the troubleshooting documents if model download or AI-service initialization fails.
