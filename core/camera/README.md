# core:camera

A live camera picture to draw over. Needs no dependency injection and nothing from the apps. Adds the CAMERA permission to an app that includes it, but no app has to have a camera.

- `rememberCameraPermission()` gives `CameraPermission`: its `access` (granted, not asked, denied, no camera) and `request()`. It never asks by itself.
- `CameraView(onLens, onError)` shows the back camera while on screen.
- `CameraLens.project(turn, rise, size)` says where a direction shows on the picture. Start with `DefaultLens`, then use the one from `onLens`.
