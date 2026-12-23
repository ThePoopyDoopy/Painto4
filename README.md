# Painto

A native Android drawing-app starter built with Kotlin and Jetpack Compose.

## Included in this starter
- Touch drawing with pencil and brush
- White-canvas eraser
- Adjustable stroke width
- Line, rectangle, and oval tools
- Text tool: tap the canvas, enter text, and place it at the tapped position
- Color swatches
- Undo and redo
- Clear canvas
- Hideable menu with an expanded full-screen canvas workspace
- Portrait/landscape responsive layout

## Build an APK locally
1. Open this folder in Android Studio (current stable version).
2. Allow Gradle sync to finish.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Android Studio will show the generated APK location.

## Build an APK on GitHub
1. Create a new GitHub repository.
2. Upload the contents of this folder to the repository root.
3. Open **Actions**. The workflow named `Android APK` will build a debug APK.
4. Download the APK from the workflow run's **Artifacts** section.

## Important scope note
This is the first working foundation, not a complete Microsoft Paint replacement yet. Advanced features such as layers, text editing, selection transforms, image import/export, custom color dialogs, pixel-level editing, stylus pressure, and multi-touch canvas navigation still need implementation and testing.


## Full-screen workspace
Use **Hide menu** to collapse the toolbars and expand the canvas. Use **Show menu** in the top-right corner to restore the controls.
