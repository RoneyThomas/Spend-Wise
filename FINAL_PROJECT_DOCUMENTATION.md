# COMP318 – UI for Smart Devices: Final Group Project Report

## Project: SpendWise — AI-Powered Personal Finance & Expense Tracker for Android

- **Course:** COMP318 – UI for Smart Devices
- **Project Category:** Android Smartphone Application & Gemini AI (`AI on Android`)
- **Contributors:** Roney Thomas (`RoneyThomas`), ClaireTingting
- **Platform & Target:** Android (Kotlin, Jetpack Compose, Material Design 3, Room SQLite, Gemini
  REST API)
- **Repository Root:** `SpendWise` (`me.roneythomas.spendwise`)

---

## 1. Introduction to the Requirements / Specifications (20%)

### 1.1 Project Overview & Problem Statement

Managing day-to-day personal expenses manually is tedious and error-prone—users often abandon
expense trackers because typing merchant names, totals, dates, and categories for every paper
receipt creates too much friction. **SpendWise** solves this by pairing an intuitive, Material
Design 3 Android smartphone interface with **Google Gemini AI multimodal receipt recognition** and
**offline-first local Room database persistence**. Users can snap a photo or choose a receipt from
their gallery to auto-fill expense forms in seconds, track real-time monthly budget health,
reconcile multi-account balances, and customize their profile and display currency.

### 1.2 Target Users & Smart Device Context

- **Target Users:** Everyday smartphone users, students, and households tracking monthly budgets
  across multiple payment accounts (Checking, Credit Card, Savings, Investment, Cash).
- **Smart Device Capabilities Utilized:**
    - Smartphone camera & gallery image capture via Android `ActivityResultContracts` and
      `FileProvider`.
    - Responsive, touch-optimized edge-to-edge Jetpack Compose UI supporting 48dp minimum touch
      targets, font scaling, and TalkBack accessibility.
    - Android Adaptive Icons supporting Light mode, Dark mode, Material You monochrome wallpaper
      tinting (Android 13+), and all launcher shapes (circle, squircle, rounded square, teardrop).

### 1.3 Functional Requirements

| ID        | Requirement                                                 | Description                                                                                                                                                                                                                                                 |
|-----------|-------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **FR-1**  | **Transaction Feed & Live Search**                          | Display recent transactions with category icons, merchant names, dates, accounts, and signed amounts; support real-time search by merchant/category/account and category filter chips (`All`, `Groceries`, `Income`, `Subscriptions`) with a one-tap reset. |
| **FR-2**  | **Dynamic Budget & Spending Dashboard**                     | Compute monthly spend, remaining budget, groceries share, and budget-health progress indicators dynamically from stored transactions.                                                                                                                       |
| **FR-3**  | **Add Expense & Gemini AI Receipt Scanning**                | Allow manual expense/income entry with form validation and Material 3 `DatePickerDialog`, plus camera capture or gallery upload sent to Gemini AI to extract `merchant`, `amount`, `category`, `date`, and `notes` automatically.                           |
| **FR-4**  | **Transaction Detail, Edit, Favorite & Delete (with Undo)** | View full transaction metadata, toggle favorites, share receipt summaries, edit details with live projected budget impact, and delete transactions safely via a confirmation dialog and snackbar **Undo** restoration.                                      |
| **FR-5**  | **Summary & Monthly Cash Flow Visualization**               | Display a Summary tab with category filters, budget health cards, a segmented Monthly Cash Flow chart (Checking vs. Credit Card vs. Savings), and a chronological Recent Activity log.                                                                      |
| **FR-6**  | **Timeline Calendar & Recurring Bills**                     | Provide an interactive monthly calendar with quick range presets (`This week`, `Last 7 days`, `Month to date`, `Custom range`), date-filtered daily agendas, and an Upcoming Recurring Bills list.                                                          |
| **FR-7**  | **Manage Account Balances**                                 | Provide a dedicated screen to view live Total Net Worth (Assets vs. Debt/Owed), edit/set balances for each account (with `Balance (+)` / `Owed (-)` toggle), and add new accounts.                                                                          |
| **FR-8**  | **Profile & Multi-Currency Settings**                       | Provide a Profile & Settings screen to edit the user's display name and select a display currency (`USD`, `EUR`, `GBP`, `CAD`, `AUD`, `INR`, `JPY`) that updates formatting across every screen.                                                            |
| **FR-9**  | **Persistent Local Storage**                                | Persist all transactions, activities, account balances, recurring bills, and user settings locally in SQLite via Room so data survives app restarts, with safe schema migrations.                                                                           |
| **FR-10** | **Empty State Handling**                                    | Present a friendly, actionable empty state when no transactions exist or when filters return zero matches.                                                                                                                                                  |

### 1.4 Non-Functional Requirements & Technical Specifications

- **UI/UX & Accessibility:** Material Design 3 dark theme, tabular numerals (`tnum`) for aligned
  currency figures, minimum `48dp` interactive touch targets, TalkBack semantic headings/merged
  rows, edge-to-edge `statusBarsPadding()` / `navigationBarsPadding()` / `imePadding()` /
  `displayCutoutPadding()`.
- **Architecture:** Unidirectional Data Flow (UDF) — `Room SQLite` → `DAO (Flow)` →
  `SpendWiseRepository` → `SpendWiseViewModel (StateFlow)` → `Jetpack Compose UI`.
- **Security & Privacy:** Gemini API key injected from local `local.properties` via
  `BuildConfig.GEMINI_API_KEY` (never hardcoded in source control); temporary camera receipt images
  deleted immediately after AI analysis.
- **Tech Stack:**
    - Kotlin `2.2.10`, Android Gradle Plugin `9.5.3`, `compileSdk = 37`, `targetSdk = 37`,
      `minSdk = 24`.
    - Jetpack Compose BOM `2026.02.01`, Material 3 `1.4.0`, Lifecycle Compose `2.11.1`.
    - Room `2.8.5` with KSP `2.3.15` and exported schemas (`1.json`, `2.json`).
    - Gemini REST API (`gemini-3.5-flash-lite`) with JSON response parsing and retry/backoff
      handling.

---

## 2. Implementation of Functional Requirements for the Digital Prototype (70%)

### 2.1 Requirement-to-Implementation Traceability Matrix

| Req ID    | Feature                                         | Key Implemented Files                                                                                                                    | Status                 |
|-----------|-------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------|------------------------|
| **FR-1**  | Feed, Search & Filters                          | `ui/screens/FeedScreen.kt`, `ui/components/SpendWiseComponents.kt`                                                                       | Implemented & Verified |
| **FR-2**  | Dynamic Budget Health & Metrics                 | `ui/SpendWiseApp.kt`, `ui/components/SpendWiseComponents.kt` (`BudgetHeroCard`, `BudgetMetricCard`)                                      | Implemented & Verified |
| **FR-3**  | Add Expense & Gemini AI Receipt Scanner         | `ui/screens/AddExpenseScreen.kt`, `ai/GeminiService.kt`, `ai/ReceiptAnalyzer.kt`, `ai/ReceiptData.kt`, `res/xml/receipt_file_paths.xml`  | Implemented & Verified |
| **FR-4**  | Detail, Edit, Favorite, Delete + Undo           | `ui/screens/TransactionDetailScreen.kt`, `ui/screens/EditTransactionScreen.kt`, `ui/SpendWiseApp.kt`                                     | Implemented & Verified |
| **FR-5**  | Summary, Cash Flow Chart & Activity Feed        | `ui/screens/SummaryScreen.kt`                                                                                                            | Implemented & Verified |
| **FR-6**  | Interactive Timeline Calendar & Recurring Bills | `ui/screens/TimelineScreen.kt`                                                                                                           | Implemented & Verified |
| **FR-7**  | Manage Account Balances & Add Account           | `ui/screens/ManageAccountsScreen.kt`, `data/SpendWiseRepository.kt`                                                                      | Implemented & Verified |
| **FR-8**  | Profile Name & Multi-Currency Settings          | `ui/screens/ProfileSettingsScreen.kt`, `ui/theme/Theme.kt` (`LocalSpendWiseCurrency`)                                                    | Implemented & Verified |
| **FR-9**  | Room SQLite Persistence & Migration v1→v2       | `data/local/SpendWiseEntities.kt`, `SpendWiseDaos.kt`, `SpendWiseDatabase.kt`, `data/SpendWiseRepository.kt`, `ui/SpendWiseViewModel.kt` | Implemented & Verified |
| **FR-10** | Empty State & Adaptive Launcher Icons           | `ui/screens/NoTransactionsScreen.kt`, `res/mipmap-anydpi-v26/`, `res/drawable/`, `res/drawable-night/`                                   | Implemented & Verified |

### 2.2 Architecture & Core Subsystems

1. **Navigation & State Orchestration (`ui/SpendWiseApp.kt`, `ui/SpendWiseViewModel.kt`):**
    - `SpendWiseApp` observes `SpendWiseViewModel.uiState` via `collectAsStateWithLifecycle()` and
      provides `LocalSpendWiseCurrency` via `CompositionLocalProvider` so currency changes
      immediately recompose every screen.
    - Top-level Material 3 `NavigationBar` (`Feed`, `Summary`, `Timeline`) and
      `FloatingActionButton` appear only on top-level tabs and hide automatically on secondary/modal
      screens (`AddExpense`, `TransactionDetail`, `EditTransaction`, `ManageAccounts`,
      `ProfileSettings`, `NoTransactions`).
    - Supports hardware/gesture `BackHandler` navigation and `LocalInspectionMode` fallback for
      Android Studio Compose Previews.

2. **Gemini AI Receipt Recognition Pipeline (`ai/`):**
    - `AddExpenseScreen` launches the system camera (`TakePicture` with `FileProvider`) or gallery
      (`GetContent`), validates JPEG/PNG MIME types off the main thread (`Dispatchers.IO`), and
      invokes `ReceiptAnalyzer.analyzeReceipt(...)`.
    - `ReceiptAnalyzer` builds a structured JSON extraction prompt constrained to SpendWise's
      categories and parses/validates returned fields into `ReceiptData`.
    - `GeminiService` Base64-encodes the image and calls the Gemini `generateContent` REST endpoint
      with error handling and retry logic, auto-filling Merchant, Amount, Category, Date, and Notes
      in the UI.

3. **Room Persistence & Atomic Transactions (`data/local/`, `data/SpendWiseRepository.kt`):**
    - **5 Room Tables (`spendwise.db`, version 2):** `transactions`, `activities`,
      `account_balances`, `recurring_bills`, and `user_settings`.
    - **First-Launch Seeding:** `SpendWiseDatabase.InitialSeedCallback` populates realistic sample
      data once in `onCreate(...)` without ever overwriting user changes or re-seeding after
      deletions.
    - **Safe Schema Migration:** `MIGRATION_1_2` upgrades existing v1 installations by creating
      `user_settings` and inserting default preferences (`Jordan`, `USD`) with zero data loss.
    - **Atomic Multi-Table Consistency:** Adding, editing, deleting, or undoing a transaction uses
      `database.withTransaction { ... }` to simultaneously update `transactions`, log an
      `ActivityEvent`, and adjust the linked account's balance.

4. **Verification & Automated Testing:**
    - **Unit Tests (`app/src/test/...`):** `ExampleUnitTest` + `SpendWiseEntityMappingTest` (entity
      round-trip mappings, fallback enum handling, multi-currency formatting for `EUR`, `GBP`,
      `JPY`, `USD`) — **5/5 passing**.
    - **Instrumented Tests (`app/src/androidTest/...`):** `SpendWiseDatabaseTest` (in-memory Room
      verification of seeding, transaction CRUD, Undo restore, balance reconciliation, account
      creation, and user settings persistence) and `DynamicReceiptTest` (AI receipt pipeline
      testing).
    - **UI & Visual Verification:** All Compose previews visually rendered and verified across
      screens, plus 12-variant Adaptive Icon verification (Circle, Squircle, Rounded Square,
      Teardrop × Light, Dark, Material You Monochrome).

### 2.3 Submission Deliverables Checklist (Per Course Instructions)

- [ ] **Zip Archive of Digital Prototype:** Clean project archive excluding `local.properties` (keep
  API key private!) and large `build/` caches, or provide instructions for setting `GEMINI_API_KEY`.
- [ ] **Presentation Deck (5%):** Cover problem statement, UI/UX design & Material 3 decisions,
  architecture diagram (Compose + ViewModel + Room + Gemini AI), live screenshots, and lessons
  learned.
- [ ] **3–5 Minute Demo Video:** Walk through Feed & Search → Gemini Receipt Scan → Transaction
  Detail/Edit/Delete+Undo → Summary Cash Flow → Timeline Calendar → Manage Accounts → Profile &
  Currency switch → App Restart (proving Room persistence) → Launcher Icon in Light & Dark mode.

---

## 3. Internal Documentation in the Digital Prototype (10%)

Below is the exact grading breakdown from `Final Project_Instructions (1).docx`, an audit of
SpendWise's **current** compliance, and what to add before submitting to earn the full **10/10**.

### 3.1 Rubric Breakdown & Current Codebase Audit

| Rubric Criterion                                                                                                                             | Weight        | Current Status in SpendWise                                                                                                                                                                                                                                      | Action Needed for Full Marks                                                                                                                                                                  |
|----------------------------------------------------------------------------------------------------------------------------------------------|---------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **1. Program Header for each module** (`Author's name`, `Last Modified by`, `Date Last Modified`, `Program description`, `Revision History`) | **4 pts**     | **Missing (0/23 Kotlin files currently have the standardized module header block).**                                                                                                                                                                             | Add the standardized file header block (template below) at the top of every `.kt` file in `app/src/main/java/me/roneythomas/spendwise/`.                                                      |
| **2. Header (KDoc) for all functions and modules/classes**                                                                                   | **2 pts**     | **Partial.** `ai/GeminiService.kt`, `ai/ReceiptAnalyzer.kt`, and `ai/ReceiptData.kt` have good KDoc headers; `ui/`, `data/`, and `MainActivity.kt` currently lack KDoc headers on most classes and `@Composable` functions.                                      | Add concise KDoc (`/** ... */`) headers above every class, interface, object, and function across `MainActivity.kt`, `data/**`, and `ui/**`.                                                  |
| **3. Self-documenting style of programming** (clear variable & function naming)                                                              | **2 pts**     | **Strong / Complete.** Clear descriptive identifiers throughout (e.g., `BudgetHeroCard`, `updateAccountBalances`, `deleteTransactionWithUndo`, `analyzeReceiptImage`, `LocalSpendWiseCurrency`).                                                                 | Maintain current naming conventions; no renames needed.                                                                                                                                       |
| **4. Inline comments describing elements of modules/classes**                                                                                | **2 pts**     | **Good / Partial.** `ai/` files and `SpendWiseApp.kt` / `ManageAccountsScreen.kt` have clear inline section comments; add brief clarifying inline comments in `SpendWiseEntities.kt`, `SpendWiseDaos.kt`, `SpendWiseRepository.kt`, and `SpendWiseViewModel.kt`. | Add targeted inline comments explaining non-obvious logic (e.g., `MIGRATION_1_2`, atomic `withTransaction` balance deltas, UTC `DatePicker` formatting, `LocalInspectionMode` preview guard). |
| **External Code Citation Policy** (Required by rubric rules)                                                                                 | **Mandatory** | **Missing explicit citations.** Uses official AndroidX Jetpack libraries (Compose, Material 3, Room, Lifecycle), Material Icons vector paths, and Gemini REST API specs.                                                                                         | Cite Android Jetpack / Material 3 / Material Icons / Google Gemini API documentation in relevant file headers and in `README.md` / report.                                                    |

---

### 3.2 Standard Kotlin Module Header Template (4 pts)

Place this header at the top of each `.kt` file (customized per file's purpose and contributors):

```kotlin
/*
 * Module: <FileName.kt>
 * Author: Roney Thomas (or ClaireTingting for AI modules)
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-13
 * Program Description:
 *     <Brief 1–2 sentence description of what this module/screen/layer does in SpendWise.>
 *
 * External Sources / References:
 *     - Jetpack Compose & Material Design 3: https://developer.android.com/develop/ui/compose
 *     - Android Room Persistence Library: https://developer.android.com/training/data-storage/room
 *     - Google Gemini API Documentation: https://ai.google.dev/gemini-api/docs
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial SpendWise prototype implementation.
 *     - 2026-12-09 (ClaireTingting): Implemented Gemini AI receipt recognition & tests.
 *     - 2026-12-12 (ClaireTingting): Integrated AI receipt scanning with UI and dynamic stats.
 *     - 2026-12-13 (Roney Thomas): Refined Material 3 UX, added Room v1/v2 persistence,
 *                                  Manage Accounts, Profile & Currency settings, and adaptive icons.
 */
```

### 3.3 Standard Class & Function KDoc Header Template (2 pts)

```kotlin
/**
 * Persists updated account balances atomically and records a corresponding activity event.
 *
 * @param updatedBalances Map of account IDs to their new signed balances.
 * @param timestampMillis Epoch timestamp used for ordering the generated activity event.
 * @return The number of accounts whose balance actually changed.
 */
suspend fun updateAccountBalances(
    updatedBalances: Map<String, Double>,
    timestampMillis: Long = System.currentTimeMillis(),
): Int {
    // Only write to Room when at least one balance changed beyond floating-point tolerance.
    ...
}
```

### 3.4 Complete Inventory of Source Modules to Document (23 Kotlin Files)

| Package                                  | Files                                                                                                                                                                                                                       | Primary Author(s)            |
|------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------|
| `me.roneythomas.spendwise`               | `MainActivity.kt`                                                                                                                                                                                                           | Roney Thomas                 |
| `me.roneythomas.spendwise.ai`            | `GeminiService.kt`, `ReceiptAnalyzer.kt`, `ReceiptData.kt`                                                                                                                                                                  | ClaireTingting               |
| `me.roneythomas.spendwise.data`          | `SpendWiseModels.kt`, `SpendWiseRepository.kt`                                                                                                                                                                              | Roney Thomas                 |
| `me.roneythomas.spendwise.data.local`    | `SpendWiseEntities.kt`, `SpendWiseDaos.kt`, `SpendWiseDatabase.kt`                                                                                                                                                          | Roney Thomas                 |
| `me.roneythomas.spendwise.ui`            | `SpendWiseApp.kt`, `SpendWiseViewModel.kt`                                                                                                                                                                                  | Roney Thomas, ClaireTingting |
| `me.roneythomas.spendwise.ui.components` | `SpendWiseComponents.kt`                                                                                                                                                                                                    | Roney Thomas                 |
| `me.roneythomas.spendwise.ui.icons`      | `SpendWiseIcons.kt`                                                                                                                                                                                                         | Roney Thomas                 |
| `me.roneythomas.spendwise.ui.theme`      | `Color.kt`, `Theme.kt`, `Type.kt`                                                                                                                                                                                           | Roney Thomas                 |
| `me.roneythomas.spendwise.ui.screens`    | `FeedScreen.kt`, `SummaryScreen.kt`, `TimelineScreen.kt`, `AddExpenseScreen.kt`, `TransactionDetailScreen.kt`, `EditTransactionScreen.kt`, `ManageAccountsScreen.kt`, `ProfileSettingsScreen.kt`, `NoTransactionsScreen.kt` | Roney Thomas, ClaireTingting |

### 3.5 External Sources & Citations (Required for Academic Compliance)

1. **Jetpack Compose & Material Design 3** — Google Android Developers (`androidx.compose.*`,
   `androidx.compose.material3`). Used for declarative UI, Material 3 components, edge-to-edge
   insets, and theming. Source: <https://developer.android.com/develop/ui/compose>
2. **Material Design Icons Vector Paths** — Google Material Symbols / Material Icons (Apache 2.0)
   encoded as Compose `ImageVector`s in `SpendWiseIcons.kt`.
   Source: <https://fonts.google.com/icons>
3. **AndroidX Room & KSP** — Google Android Developers (`androidx.room.*`). Used for SQLite
   persistence, reactive `Flow` queries, atomic transactions, and schema migrations (`1.json` →
   `2.json`). Source: <https://developer.android.com/training/data-storage/room>
4. **Google Gemini API (`generateContent`)** — Google AI for Developers. Used in `GeminiService.kt`
   and `ReceiptAnalyzer.kt` for multimodal receipt extraction.
   Source: <https://ai.google.dev/gemini-api/docs>
