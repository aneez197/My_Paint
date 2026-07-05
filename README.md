# SketchStudio

SketchStudio is a modern, modular, and feature-rich Android drawing application built using Jetpack Compose and Kotlin. It is designed with clean architecture principles, offering a powerful vector drawing engine, project serialization, layers support, and multi-format exports.

---

## 🚀 Key Features

- **Advanced Drawing Engine**: Support for multiple tools including freehand **Draw** (brush color, alpha, stroke width adjustments), predefined **Shapes** (Rectangle, Circle, Ellipse, Line, Arrow, Triangle), **Text** insertion, **Image/Sticker** components, and **Eraser**.
- **Transformation & Selection**: Select elements interactively on the canvas to move, translate, scale, and rotate them.
- **Precision Snapping & Grid**: Toggleable drawing grids and snapping logic to align paths and shapes perfectly.
- **Layers System**: Support for creating, reordering, locking, hiding, and adjusting the opacity (alpha) of individual drawing layers.
- **Undo / Redo History**: Command-pattern based transaction system that records modifications for complete undo/redo capabilities.
- **Multi-Format Exports**: 
  - **Raster**: Render to high-resolution Bitmap (`PNG`, `JPEG`).
  - **Vector**: Generate standard vector `PDF` documents and XML-based `SVG` formats.
- **Project Persistence**: Automatically saves and loads projects with Room Database metadata and serialized JSON drawing elements.

---

## 📁 Architecture & Project Structure

The project follows a modular, feature-based architecture pattern, keeping features separated from core logic.

```
SketchStudio
├── app/                        # Host application module containing MainActivity and global navigation graph
├── core/                       # Shared modules supporting the drawing functionality
│   ├── common-ui/              # Shared UI theme, custom widgets (e.g., Color palettes, Brush settings panels)
│   ├── drawing-engine/         # Core drawing business logic (gestures, state managers, selection, undo/redo, shapes)
│   ├── storage/                # Database layer using Room and serializers for project persistence
│   └── export/                 # Document rendering engine for SVG, PDF, and Bitmaps
└── feature/                    # Feature modules encapsulating screens
    ├── home/                   # Project list, creation UI, and workspace setup
    ├── editor/                 # The main canvas workspace featuring tools, layer panels, and exporter controls
    └── settings/               # Preferences and configurations screen
```

---

## 🛠️ Technology Stack

- **UI Framework**: [Jetpack Compose](https://developer.android.com/compose) for a modern, declarative UI layout.
- **Programming Language**: [Kotlin](https://kotlinlang.org/) (2.1.0) with support for Coroutines and Kotlinx Serialization.
- **Dependency Injection**: [Dagger Hilt](https://dagger.dev/hilt/) for clean dependency separation and ViewModel injection.
- **Local Persistence**: [Room Database](https://developer.android.com/training/data-storage/room) for saving metadata, layers, and serialization of canvas elements.
- **Navigation**: [AndroidX Navigation Compose](https://developer.android.com/guide/navigation/navigation-getting-started) for type-safe screen transitions.
- **Image Loading**: [Coil Compose](https://coil-kt.github.io/coil/) for loading user images onto the canvas.
- **Graphics Pipeline**: Standard Android `Canvas` and `Paint` APIs used insideCompose's layout draw scope.

---

## ⚙️ Getting Started

### Prerequisites

- Android Studio **Ladybug** or newer
- JDK **17** or newer configured
- Android SDK API **26** or newer (target SDK 35+)

### Building and Running

1. Clone or import the repository in Android Studio.
2. Allow Gradle to sync and download all dependencies.
3. Select the `app` configuration.
4. Click **Run** or use terminal commands:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 📝 Design Patterns & Implementation Details

### Command Pattern for Undo/Redo

Drawing actions are executed as transaction units implementation-wise through the `Command` interface. The `UndoRedoHistory` keeps track of undoable commands (e.g., `AddElementCommand`, `RemoveElementsCommand`, `ModifyElementsCommand`), facilitating reliable state reversion.

### Viewport Transformations

Pan & Zoom functionality works by translating gestures into coordinates relative to the canvas coordinate system rather than the device viewport. Coordinates are mapped via `ViewportState` using inverse matrix transformations, guaranteeing that drawing and snapping calculations remain precise at any zoom factor.
