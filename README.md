# Inhaler

A client-side Fabric GUI project for Minecraft 1.21.4.

## Build

- Java 21
- Gradle 8.11.1
- Fabric Loom 1.9.2

Run:

```sh
gradle build
```

The mod JAR is created in `build/libs/`. GitHub Actions builds it on pushes to `main` and uploads the JAR as the `Inhaler-Fabric-1.21.4` artifact.

## GUI controls

- **Right Shift** — open or close the GUI.
- **Left-click a module row** — toggle the module.
- **Right-click a module row** or click its **⋯** control — open module settings.
- **Left-click a category header and drag** — move the category window.
- **◇ / ◆** — pin or unpin a category window.
- Category positions, pin states, and expanded states are saved between GUI openings.
- **⌃ / ⋮** — expand or collapse a category.
- **Search modules** — filter visible modules by name or description.
- Original Inhaler category and search icons are bundled into the mod resources during the Gradle build.
- Hover over a module briefly to display its description; tooltips can be disabled in GUI Settings.
- **Mouse wheel over a category** — scroll its module list.
- **Mouse wheel over Friends, Targets, or Profiles** — scroll longer lists.
- **Settings** — toggle background dimming and compact category rows.
- Action toasts confirm module toggles, list changes, and profile actions.
- **Friends / Targets** — manage local name lists.
- **Profiles** — save, load, and delete module-toggle profiles.
- **Escape** — close the active panel or clear the search field.

## Current module set

Fullbright is currently the only registered gameplay module. The other categories are intentionally empty; the GUI infrastructure is present without placeholder gameplay features.

## Configuration

Configuration is stored in the Minecraft config directory:

- `config/inhaler/modules.json` — module enabled states.
- `config/inhaler/ui.json` — Friends, Targets, saved Profiles, GUI appearance settings, and category layout.

Friends and Targets are currently local GUI lists only. They do not alter game behavior.
