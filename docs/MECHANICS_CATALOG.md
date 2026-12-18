# Existing mechanics inventory

This document records the functional behavior that must survive the UI rewrite. The current implementation is preserved unchanged on the `legacy/mechanics-preserved` branch. The rebuild is being developed on `rebuild/glasmio`.

## Save discovery and access
- Shizuku binder/permission lifecycle and status refresh.
- Access to Slime Rancher Mobile's `pt_saves` directory.
- Enumerate saves, read files with a 64 MiB limit, inspect raw or ZIP-wrapped save payloads, and identify likely world names.
- Confirm editing before staging a save.
- Stage a local working copy; optionally create a verified backup before editing.
- Keep the live game save in place while editing.

## Backup and restore
- Ensure the game's Backup directory exists.
- Create timestamped, collision-safe backups.
- Verify backups byte-for-byte.
- List backups newest-first.
- Restore a selected backup, preserve a conflicting current save as another backup, verify the restored bytes, then remove the restored backup.
- Clear backup files with a confirmation step.
- Create a full verified copy of `pt_saves` under `/storage/emulated/0/BackupPT_SAVES/pt_saves`.

## Save editor
- Read and rewrite the game's ZIP archive while preserving other archive entries and metadata.
- Parse the player block and locate known save fields using binary markers.
- Edit Newbucks, keys, health, energy, 7Zee level, and inventory slot IDs/counts.
- Handle the water slot and water type separately.
- Select items through the item catalog and picker.
- Validate numeric ranges and offsets before writing.
- Save through a staged file, with cancellation and completion handling.
- Write atomically and verify output before replacing/renaming the live save.

## PC to Mobile converter
- Pick and validate a PC `.sav` file with the `SRGAME` signature.
- Validate the supported PC game version.
- Parse player data including health, energy, player position, and facing direction.
- Read the bundled Mobile template, replace the relevant player data and timestamp, preserve unrelated Mobile world data, and create the output archive.
- Install a converted save under the expected Mobile save naming convention without overwriting an existing save.

## Read-only save analyzer
- Open a save archive without modifying it.
- Identify the game payload, version, candidate world name, player block, Newbucks pattern, and inventory records.
- Report uncertain or unsupported fields as unknown instead of guessing.
- Keep the original file unchanged.

## Supporting features
- Item catalog and display-name lookup.
- Item picker dialog.
- App log collection and log sharing.
- Russian/English language preference.
- Dark/light appearance preference.
- About page and external project links.
- Existing bundled game icons, interface icons, fonts, and Mobile save template supplied by the CI workflow.

## Source ownership map
- `MainActivity.java`: home navigation, Shizuku permission/status, save discovery, backup UI, settings, About, logs, and launch flow.
- `SaveEditorActivity.kt`: save parsing, editor state, field validation, inventory editing, archive writing, and editor UI.
- `SaveConverterActivity.kt`: PC parsing, Mobile template conversion, archive writing, and converter UI.
- `SaveAnalyzerActivity.kt`: read-only archive parsing and analysis UI.
- `ShizukuFileAccess.java`: Shizuku shell access, save I/O, backup/restore, atomic writes, and verification.
- `SaveSlotReader.java`: save payload inspection and save-list metadata.
- `ItemCatalog.kt`: item IDs and display names.
- `ItemPickerDialog.kt`: searchable/selectable item catalog UI.
- `AppLog.java`: application logging.

## Non-negotiable migration rule
Do not delete or rewrite a mechanic merely to make the new UI easier. Move behavior into testable services/use-cases first, then connect the Glasmio screens to those APIs. The old implementation remains available on the preservation branch until the new app passes build and feature regression checks.
