# LabStock

An offline-first Android inventory management application built for ITI electronics teachers using Kotlin, Jetpack Compose, Material 3, Room (SQLite), CameraX, ML Kit Barcode Scanning, ZXing QR generation, and a Light Aurora Liquid Glass design system.

## Key Capabilities

- **Simple Hindi-First Bilingual Interface**: Defaults to clear, everyday Hindi labels (`होम`, `सामान`, `विद्यार्थी`, `रिकॉर्ड`, `सामान दें`, `सामान वापस लें`, `कैमरे से वापस लें`) with an instant **Hindi / English** switch in Settings.
- **Liquid Glass UI (Haze)**: Translucent floating glass search bar and floating glass capsule bottom navigation with real-time backdrop blur on Android 12+ and multi-layered frosted fallback on Android 7.0–11.
- **Live Device Time & Clean Empty Start**: Displays live 12-hour Android time and date without greetings, and installs completely empty (0 students, 0 components, 0 stock) ready for real lab entries.
- **100% Offline Local Storage**: Powered by Room SQLite (`Students`, `Inventory`, `Logs` v2) with atomic transactions for issue, partial/full return, stock adjustments, and undo.
- **Camera-Assisted Return (`कैमरे से वापस लें`)**:
  - **QR Code Scan (Primary)**: Every issue generates a unique `LABSTOCK:XXXXXXXXXX` QR sticker (viewable, saveable as PNG, and shareable). Scanning with CameraX + ML Kit looks up the exact active issue record for one-tap confirmation.
  - **Local Photo Match (Secondary)**: Capture a photo of returned hardware and match locally on-device against component reference photos using `LocalPhotoMatcher`, letting the instructor confirm the student and optionally attach the photo to the return log.
- **Universal Liquid Glass Search**: Instant real-time search across student names, roll numbers, trades, and electronic components.
- **Excel (.xlsx) & PDF Reports**:
  - Genuine ECMA-376 `.xlsx` workbooks (`OoxmlXlsxWriter`) with 6 worksheets and date/month filters.
  - Printable multi-page `PdfDocument` reports with in-app page preview (`PdfRenderer`), Save via Document Picker, and Share via `FileProvider`.
- **JSON Backup & Restore**: Validated export and replacement restore under full teacher control.

## Architecture

```
app/src/main/java/com/example/
├── data/
│   ├── dao/            # StudentDao, InventoryDao, LogDao (reactive Flow + joined queries)
│   ├── database/       # LabStockDatabase (Room v2 + MIGRATION_1_2)
│   ├── entities/       # StudentEntity, InventoryEntity, LogEntity
│   ├── preferences/    # LabStockPreferences (DataStore: language, threshold, accessibility)
│   └── repository/     # LabStockRepository (atomic transactions, QR/photo lookup, backup)
├── domain/models/      # IssuedHolding, IssueReceipt, QrLookupResult, PhotoMatchCandidate, DashboardSummary
├── presentation/
│   ├── dashboard/      # DashboardScreen (live clock, search, 3 summary cards, quick actions)
│   ├── history/        # HistoryScreen (filters, QR/return-photo viewers)
│   ├── inventory/      # InventoryScreen, ComponentDetailScreen, ComponentEditorSheet
│   ├── issue/          # IssueComponentSheet, ReturnComponentSheet, CameraReturnSheet, QrTicketDialog
│   ├── navigation/     # Type-safe @Serializable Navigation Compose routes
│   ├── settings/       # SettingsScreen (Language toggle, Reports, Backup, Accessibility)
│   └── students/       # StudentsScreen, StudentDetailScreen, StudentEditorSheet
├── ui/
│   ├── components/     # AuroraBackground, LiquidGlassSurface, UniversalLiquidGlassSearchBar, FloatingGlassNavBar
│   └── theme/          # Light Aurora Glass Color.kt, Type.kt, Theme.kt, AppStrings.kt
└── utils/              # DateTimeUtils, QrCodeUtils, LocalPhotoMatcher, OoxmlXlsxWriter, PdfReportGenerator
```

## Build & Verification

1. Build the debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
2. Run the JVM unit tests:
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.LabStockUnitTests" --tests "com.example.ExampleUnitTest"
   ```

## Known Limitations

- Real-time GPU backdrop blur (`RenderEffect` via Haze) is active on Android 12+ (API 31+); devices on Android 7.0–11 (API 24–30) or with High-Contrast mode enabled gracefully render a multi-layered translucent frosted surface.
- All records are stored locally on the device; use **Settings → Export Backup** regularly to preserve records across app uninstallation or device changes.
