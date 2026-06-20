# Comprehensive Bug Audit Report: PromptPlay Android App

A complete audit of the PromptPlay Android application codebase has been completed. By coordinating multiple parallel auditing scopes and manually verifying key architectural areas, we identified several critical bugs, logic flaws, and potential runtime crashes.

---

## 🔌 Navigation & DI Auditor Focus Area

This audit reviewed [AppContainer.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/di/AppContainer.kt), [AppViewModelProvider.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/di/AppViewModelProvider.kt), [PromptPlayNavigation.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/navigation/PromptPlayNavigation.kt), and the main wiring hooks.

### 1. Unregistered ViewModels in AppViewModelProvider.Factory
The ViewModels for several core screens are imported in the file but **never declared in the provider factory**:
* `PreviewViewModel`
* `EditorViewModel`
* `AssetViewModel`
* `ExportViewModel`

> [!IMPORTANT]
> Because these ViewModels are not registered in the DI factory, they default to parameterless constructor instantiation in their screens. This disconnects them from the dependency graph (leaving them without access to repositories or session managers) and forces them to display static mock data.

### 2. Dangling / Unwired 3D Preview Screen
The codebase contains [Preview3DScreen.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/ui/screens/preview3d/Preview3DScreen.kt) and [Game3DRenderer.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/runtime/three/Game3DRenderer.kt) for rendering 3D GLB assets. However, no route exists for this screen and it is **completely missing from the NavHost** in [PromptPlayNavigation.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/navigation/PromptPlayNavigation.kt).

### 3. Stage-Skipping Navigation Bug
In the variant selection screen, clicking continue triggers:
```kotlin
onContinue = { navController.navigate(PreviewRoute(route.sessionId)) }
```
This immediately sends the user to the preview page after the *very first stage*, completely skipping design stages 2, 3, and 4 (out of 5 total stages).

### 4. Empty Navigation Back-Handlers
The back `IconButton` click callback across multiple screens (e.g. `PromptScreen`, `AssetScreen`) is left as an empty `TODO` callback.

### 5. Random UUID Session Mismatch
In `PromptScreen.kt` when `onCreateGame` completes successfully, it redirects navigation using a newly generated random UUID rather than using the actual ID of the session initialized by the `sessionManager`.

---

## 💾 Data Layer Auditor Focus Area

This audit reviewed Room DB/persistence structures, repository operations, caching mechanisms, and exporters.

### 1. Fatal Startup Crash (Missing Permission)
The app-wide `NetworkMonitor` is eagerly initialized inside `AppContainer` during application startup (`Application.onCreate()`). 

> [!CAUTION]
> The application manifest (`AndroidManifest.xml`) does **not** declare the `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />` permission. Checking capabilities or registering callbacks without this permission triggers an uncaught `SecurityException`, causing the application to crash instantly on startup on all devices.

### 2. Missing Database Layer
There is **no Room database** used in the codebase. All persistence is implemented via raw JSON serialization (`manifest.json` and `session.json`) packaged inside ZIP files (`.game`) in [ProjectRepositoryImpl.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/data/project/ProjectRepositoryImpl.kt).

### 3. AndroidStudioExporter Empty Folder Crash
In [AndroidStudioExporter.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/data/export/AndroidStudioExporter.kt), if the generator encounters an empty folder, `assetManager.list(path)` returns an empty array. The code assumes this means it is a file and calls `assetManager.open(path)`, which immediately crashes the export flow with an `IOException`.

### 4. Activity Context Memory Leak
`ExportViewModel` accepts a `Context` from the UI composable (which resolves to the hosting Activity) and passes it directly to `AndroidStudioExporter`. Because the exporter runs on background threads in `viewModelScope`, this leaks the Activity context on configuration change (e.g. screen rotation).

### 5. Asset Cache Extension Mismatch
`AssetCacheImpl` saves files as `$hashed.$extension` but queries them by checking if `nameWithoutExtension == hashed`. If the same key is cached with multiple extensions (e.g. `model.png` and `model.glb`), `get()` yields non-deterministic results depending on OS filesystem list ordering.

### 6. Model3DCache Corrupt Fallback Crash
When GLB generation fails, `generateProceduralFallback` writes a dummy 12-byte GLB header containing only version/length metadata. This is not a valid GLB file and will cause Filament's native GLTF parser to crash when rendered in composition.

### 7. Thread Safety & Race Conditions
`ProjectRepositoryImpl` does not synchronize zip operations. Simultaneous duplicate, save, or pin operations on the same project file will lead to file corruption. Also, `AssetCacheImpl.getSize()` is not synchronized with cache write operations.

---

## 🤖 LLM Provider Auditor Focus Area

This audit reviewed all 24 providers, routing strategies, error classifiers, and key stores.

### 1. User-Defined Routing Priorities Ignored
Under `RoutingStrategy.PRIORITY`, `ProviderManager.chat()` attempts to sort providers by score. However, it returns a hardcoded `0.0` score for all providers:
```kotlin
if (strategy == RoutingStrategy.PRIORITY) {
    0.0 
} else { ... }
```
This causes `sortedByDescending` to fall back on the default instantiation order from `AppContainer.kt`, completely ignoring the user-configured `"provider_order"` list stored in `UserKeyStore`.

### 2. Hugging Face API Key Retrieval Mismatch
`SettingsViewModel` stores the Hugging Face API token in preferences under the key `"HuggingFace"`, but [HuggingFaceImageGenerator.kt](file:///data/data/com.termux/files/home/projects/promptplay/app/src/main/java/com/promptplay/app/data/assets/HuggingFaceImageGenerator.kt) queries `keyStore.getKey("Hugging Face")` (with space). As a result, the image generator never finds the saved token and always falls back to Pollinations.

### 3. Hardcoded Empty Key for 3D Generator
In `AppContainer.kt`, `huggingFace3DGenerator` is instantiated with an empty string `HuggingFace3DGenerator(httpClient, "")` rather than querying the key store.

### 4. Brittle LLM Response Extraction
`GamePlanner` uses a naive regex to strip Markdown code fences (`"```json|```"`). If the LLM generates any conversational text around the block, parsing fails and throws a `SerializationException`.

### 5. Misleading Exception Mapping
`ErrorHandler` maps all `SecurityException` errors to `ApiKeyMissing`. Since the startup network crash throws a `SecurityException`, users will see a confusing popup claiming their API key is missing.

---

## 🖼️ UI & ViewModel Auditor Focus Area

This audit reviewed all Screen/ViewModel pairs, Compose states, and lifecycle bounds.

### 1. Compose collectAsState Leaks
Across all composable screens, StateFlows are collected using `collectAsState()` instead of `collectAsStateWithLifecycle()`. This keeps flow collections active even when the app goes into the background, leaking resources and triggering background crashes.

### 2. Library Screen Swipe-to-Delete Coroutine Bug
In `LibraryScreen.kt`, deleting a project launches a coroutine on the UI composition scope:
```kotlin
coroutineScope.launch {
    val result = snackbarHostState.showSnackbar(...)
    if (result == SnackbarResult.ActionPerformed) {
        viewModel.undoDelete(project.id)
    } else {
        viewModel.commitDelete(project.id)
    }
}
```
If the user navigates away before the snackbar disappears, the coroutine is cancelled and the deletion is never committed to the database.

### 3. Exporting Empty Directory
`ExportScreen` creates an empty folder in cache and passes it to the exporter without copying the project's actual scripts and assets, exporting an empty project template.

### 4. ScrollableTabRow Hardcoded Index
In `DebugConsoleScreen.kt`, the selected tab index is hardcoded to `0`, locking the tab indicator visually to "All" even when other tabs are clicked.

### 5. Unsafe Application Casting in Compose Previews
Multiple screens perform direct casts: `context.applicationContext as PromptPlayApplication` which instantly crashes Compose previews in the Android Studio layout editor.
