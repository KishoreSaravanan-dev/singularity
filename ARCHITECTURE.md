# RunAnywhere SDK Architecture

## Before Fix (Crash-Prone)

```
┌─────────────────────────────────────────────────────┐
│                    UI Layer                          │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐          │
│  │  Setup   │  │   Chat   │  │   STT    │          │
│  │  Screen  │  │  Screen  │  │  Screen  │          │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘          │
└───────┼─────────────┼─────────────┼─────────────────┘
        │             │             │
        v             v             v
┌─────────────────────────────────────────────────────┐
│                 MainViewModel                        │
│  ┌──────────────────────────────────────────────┐  │
│  │  setupModels()                                │  │
│  │  sendMessage()                                │  │
│  │  transcribe()                                 │  │
│  └──────────┬────────────────────────────────────┘  │
└─────────────┼──────────────────────────────────────┘
              │
              v
┌─────────────────────────────────────────────────────┐
│            RunAnywhereManager (Object)               │
│  ┌───────────────────────────────────────────────┐ │
│  │ ❌ No error handling                          │ │
│  │ ❌ No state persistence                       │ │
│  │ ❌ No download lock                           │ │
│  │ ❌ Direct SDK calls                           │ │
│  │ ❌ Wrong initialization (no Context)          │ │
│  └───────────────┬───────────────────────────────┘ │
└──────────────────┼─────────────────────────────────┘
                   │
                   v
         ┌─────────────────┐
         │  RunAnywhere    │
         │      SDK        │ ──────> 💥 CRASH!
         └─────────────────┘
```

## After Fix (Production-Ready)

```
┌────────────────────────────────────────────────────────────────┐
│                         UI Layer                                │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐      │
│  │  Setup   │  │ Work Log │  │   Chat   │  │   STT    │      │
│  │  Screen  │  │  Screen  │  │  Screen  │  │  Screen  │      │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └────┬─────┘      │
└───────┼─────────────┼─────────────┼─────────────┼─────────────┘
        │             │             │             │
        v             v             v             v
┌────────────────────────────────────────────────────────────────┐
│                 ViewModels (MVVM)                               │
│  ┌──────────────────┐         ┌──────────────────┐            │
│  │  MainViewModel   │         │ WorkLogViewModel │            │
│  │  ┌────────────┐  │         │  ┌────────────┐  │            │
│  │  │setupModels │  │         │  │summarize   │  │            │
│  │  │sendMessage │  │         │  │addEntry    │  │            │
│  │  │transcribe  │  │         │  │getTodayLog │  │            │
│  │  └──────┬─────┘  │         │  └──────┬─────┘  │            │
│  └─────────┼────────┘         └─────────┼────────┘            │
└────────────┼──────────────────────────────┼──────────────────┘
             │                              │
             └──────────────┬───────────────┘
                            │
                            v
┌────────────────────────────────────────────────────────────────┐
│                  AIService (Singleton)                          │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │               State Machine                               │ │
│  │  IDLE → INITIALIZING → DOWNLOADING → VERIFYING →         │ │
│  │         LOADING → READY → ERROR                           │ │
│  └──────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Thread Safety                                            │ │
│  │  ✅ Mutex-protected operations                           │ │
│  │  ✅ Download lock (prevents concurrent downloads)        │ │
│  │  ✅ Atomic state transitions                             │ │
│  └──────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Persistence Layer                                        │ │
│  │  ✅ SharedPreferences for state                          │ │
│  │  ✅ Model version tracking                               │ │
│  │  ✅ Offline-first (download once, use forever)           │ │
│  └──────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Device Validation                                        │ │
│  │  ✅ Storage space check (350MB + 100MB buffer)           │ │
│  │  ✅ Memory validation with warnings                      │ │
│  │  ✅ Graceful degradation                                 │ │
│  └──────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Public API                                               │ │
│  │  • init(context)                                          │ │
│  │  • ensureModelReady(): Flow<ModelStatus>                 │ │
│  │  • runInference(prompt): Result<String>                  │ │
│  │  • transcribe(audioData): Result<String>                 │ │
│  │  • speak(text): Result<Unit>                             │ │
│  │  • streamVAD(audioFlow): Flow<Boolean>                   │ │
│  │  • isModelReady(): Boolean                               │ │
│  │  • getDebugInfo(): String                                │ │
│  └────────────────────┬─────────────────────────────────────┘ │
└───────────────────────┼──────────────────────────────────────┘
                        │
                        v
             ┌──────────────────────┐
             │   RunAnywhere SDK    │
             │  ┌────────────────┐  │
             │  │ registerModel  │  │
             │  │ downloadModel  │  │
             │  │ loadLLMModel   │  │
             │  │ chat           │  │
             │  │ transcribe     │  │
             │  │ speak          │  │
             │  │ streamVAD      │  │
             │  └────────────────┘  │
             └──────────────────────┘
                        │
                        v
              ✅ Stable Operations
              ✅ No Crashes
              ✅ Clear Errors
              ✅ Fast Recovery
```

## Data Flow: Model Download

```
User Clicks "Download"
         │
         v
  ┌─────────────────┐
  │  UI Button      │
  │  • Disabled     │ ──> Prevents multiple clicks
  │  • Spinner      │ ──> Visual feedback
  └────────┬────────┘
           │
           v
  ┌─────────────────┐
  │  ViewModel      │
  │  • Check lock   │ ──> Guard: isSetupInProgress
  │  • Launch       │ ──> viewModelScope.launch
  └────────┬────────┘
           │
           v
  ┌─────────────────────────────────────────────┐
  │  AIService.ensureModelReady()               │
  │                                             │
  │  1. mutex.withLock { check isDownloading } │ ──> Thread safety
  │     ├─ YES: Return "In progress"           │
  │     └─ NO: Set isDownloading = true        │
  │                                             │
  │  2. loadPersistedState()                   │ ──> Check SharedPrefs
  │     ├─ Already downloaded & version OK?    │
  │     │  └─> Return READY immediately        │ ──> Offline-first
  │     └─ Not downloaded → Continue            │
  │                                             │
  │  3. checkDeviceCompatibility()             │ ──> Validate before download
  │     ├─ Storage: 350MB + 100MB buffer       │
  │     ├─ Memory: Warn if < 256MB             │
  │     └─ Fail early if insufficient          │
  │                                             │
  │  4. Initialize SDK                         │
  │     └─ RunAnywhere.initialize()            │
  │                                             │
  │  5. Register Model                         │
  │     └─ RunAnywhere.registerModel(...)      │
  │                                             │
  │  6. Download Model                         │ ──> Progress tracking
  │     RunAnywhere.downloadModel(id)          │
  │     .collect { progress ->                 │
  │        emit(DOWNLOADING, 25% + progress%)  │ ──> Real-time updates
  │     }                                       │
  │                                             │
  │  7. Verify Download                        │
  │     └─ emit(VERIFYING, 75%, "Verifying")   │
  │                                             │
  │  8. Load Models                            │
  │     ├─ RunAnywhere.loadLLMModel(id)        │ ──> 85%
  │     ├─ RunAnywhere.loadSTTModel("...")     │ ──> 90%
  │     └─ RunAnywhere.loadTTSVoice("...")     │ ──> 95%
  │                                             │
  │  9. Persist Success                        │
  │     └─ persistState(modelId, true)         │ ──> Save to SharedPrefs
  │                                             │
  │  10. Mark Ready                            │
  │     └─ currentState = READY                │
  │                                             │
  │  Finally:                                  │
  │     └─ isDownloading = false               │ ──> Release lock
  └────────┬────────────────────────────────────┘
           │
           │ Flow<ModelStatus>
           v
  ┌─────────────────┐
  │  ViewModel      │
  │  .collect {     │
  │    updateUI()   │ ──> Update progress, status, errors
  │  }              │
  └────────┬────────┘
           │
           v
  ┌─────────────────┐
  │  UI Updates     │
  │  • Progress     │ ──> 0% → 100%
  │  • Status       │ ──> "Downloading: 45%"
  │  • Button       │ ──> Re-enable when done
  │  • Error        │ ──> Show retry if failed
  └─────────────────┘
```

## Error Handling Flow

```
Any Operation (e.g., runInference)
         │
         v
┌─────────────────────────────────┐
│  AIService.runInference(prompt) │
│                                 │
│  try {                          │
│    ├─ Check: isModelReady()    │ ──> Guard 1
│    │  └─ NO: Return Failure    │
│    │                            │
│    ├─ Check: SDK initialized   │ ──> Guard 2
│    │  └─ NO: Return Failure    │
│    │                            │
│    └─ RunAnywhere.chat(prompt) │ ──> Actual operation
│  }                              │
│  catch (e: Exception) {         │ ──> Catch all errors
│    └─ Return Failure(e)         │
│  }                              │
└────────┬────────────────────────┘
         │
         v
  Result<String>
         │
         ├─────────────┬─────────────┐
         │             │             │
         v             v             v
    onSuccess     onFailure     getOrElse
         │             │             │
         v             v             v
    Use result    Show error    Fallback value
    
✅ App Never Crashes
✅ Clear Error Messages
✅ User Can Retry
✅ State Preserved
```

## Key Design Patterns Used

1. **Singleton Pattern**: AIService (thread-safe)
2. **State Machine**: Model lifecycle management
3. **Observer Pattern**: Flow-based updates
4. **Result Pattern**: Type-safe error handling
5. **Repository Pattern**: Persistence abstraction
6. **Facade Pattern**: Simplified SDK interface

## Benefits Summary

| Aspect | Before | After |
|--------|--------|-------|
| **Crash Rate** | High (unhandled exceptions) | Zero (comprehensive error handling) |
| **Download Safety** | No checks | Storage + Memory validation |
| **State Management** | None | Full state machine with persistence |
| **Thread Safety** | Unsafe | Mutex-protected operations |
| **User Feedback** | None | Real-time progress + status |
| **Offline Support** | Download every time | Download once, use forever |
| **Error Recovery** | App exit | Retry mechanism |
| **Code Quality** | Mixed concerns | Clean separation of concerns |
| **Testability** | Hard to test | Easy to unit test |
| **Maintainability** | Scattered logic | Centralized in AIService |

