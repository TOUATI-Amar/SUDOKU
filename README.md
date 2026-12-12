# 🧩 Android Sudoku Game (TP 8)

An interactive, feature-rich Android Sudoku game developed in Java with Jetpack components and Material 3 design.

## 🚀 Features

- **Dynamic Grid Layout**: Automatically generates 4x4, 6x6, or 9x9 Sudoku boards dynamically from 2D data arrays using Android `GridLayout`.
- **Multiple Difficulty Levels**:
  - 🟢 **Easy (4x4)**: 2x2 sub-blocks (2 minutes limit)
  - 🟡 **Medium (6x6)**: 2x3 sub-blocks (4 minutes limit)
  - 🔴 **Hard (9x9)**: 3x3 sub-blocks (7 minutes limit)
- **Live Input Validation**: Highlight incorrect entries in red and correct entries in green in real-time using `TextWatcher`.
- **❤️ 3 Hearts Life System**: Players have 3 lives (hearts). Entering an incorrect digit breaks a heart. The game ends when all 3 hearts are broken.
- **⏱ Countdown Timer**: Time-limited gameplay with `CountDownTimer`.
- **📊 Progress & Best Time Persistence**: Tracks total completed games and best completion time per level using `SharedPreferences`.
- **🎨 Custom Cell & Sub-grid Styling**: Visual sub-block borders and distinct themes for fixed vs. editable cells.

## 🛠 Tech Stack & Architecture

- **Language**: Java
- **Framework**: Android SDK (API 24+)
- **UI Components**: Material Design 3, ConstraintLayout, CardView, GridLayout
- **Data Storage**: `SharedPreferences`
- **Build Tool**: Gradle (Kotlin DSL)

## 📋 Prerequisites

- Android Studio Ladybug (2024.2.1+) or newer
- JDK 11+
- Android SDK 34/37

## 🚀 How to Run

1. Clone this repository:
   ```bash
   git clone https://github.com/TOUATI-Amar/Sudoku-Android-Game.git
   ```
2. Open the project in **Android Studio**.
3. Sync Gradle and run on an emulator or connected Android device.

## 📄 License

This project is created as part of the L3 Mobile Development curriculum (TP 8) at Université Badji Mokhtar Annaba.
