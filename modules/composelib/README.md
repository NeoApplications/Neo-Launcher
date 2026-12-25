# Launcher3 ComposeLib

This directory holds all compose related shared libraries and helpers for use across Launcher.

## Build Targets

A new build target should be added in `Android.bp` for each distinct area. For example, currently there is a library for ui components and modifiers.

## Shared Components

For shared components, the following guidelines should be followed:
* They should contain generic reusable components.
* Each file should have only one public function if possible.
* Let the clients style the component via input arguments (namely, colors and font styles).
* Each file should host its dimensions within in its own file.
* Follow the **state hoisting** pattern. Components should be as stateless as possible, receiving their state via parameters and communicating events upwards via lambdas.
* Ensure data classes used as parameters are immutable or marked as stable to prevent unnecessary recompositions.
