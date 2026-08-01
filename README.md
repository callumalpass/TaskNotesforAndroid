# TaskNotes for Android

> [!WARNING]
> **Superseded — development has moved to [tasknotes-app](https://github.com/callumalpass/tasknotes-app).**
>
> This experimental native Android client is no longer maintained and will not
> receive new features, bug fixes, or releases. It remains available for
> historical reference.
>
> `tasknotes-app` is the current TaskNotes application for Android, iOS, and the
> web. Please use that repository for new development and issue reports.

An Android companion app for the [TaskNotes Obsidian plugin](https://github.com/callumgare/tasknotes).

## What it does

This app provides mobile access to tasks managed by the TaskNotes Obsidian plugin. It reads and writes markdown files in your Obsidian vault using the same configuration and field mappings as the desktop plugin.

The app has three main functions:

1. **Display today's tasks** - Shows tasks that are scheduled or due today, including overdue tasks
2. **Send notifications** - Alerts you for tasks based on their reminder settings
3. **Create and edit tasks** - Quick task entry with support for all task fields

## Requirements

- Android device with access to your Obsidian vault (local or synced via Syncthing, etc.)
- TaskNotes plugin configured in your vault at `.obsidian/plugins/tasknotes/data.json`

## How it works

The app reads your TaskNotes configuration to understand your custom field mappings, statuses, priorities, and default settings. Tasks are stored as markdown files with YAML frontmatter, matching the format used by the Obsidian plugin.

### Task filtering

The "Today's Tasks" view shows:
- Tasks scheduled for today
- Tasks due today
- Overdue tasks (past their due or scheduled date)
- Recurring tasks with an uncompleted occurrence for today

## Historical build and release process

### Creating a Release

To create a new release, push a version tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

This triggers a GitHub Actions workflow that builds and attaches the APK to the release.

For debug builds (unsigned), use a `-debug` suffix:

```bash
git tag v1.0.0-debug
git push origin v1.0.0-debug
```

### Signed Releases

To create signed release builds, add these secrets to your GitHub repository:
- `SIGNING_KEY` - Base64-encoded keystore file
- `KEY_ALIAS` - Keystore alias
- `KEY_STORE_PASSWORD` - Keystore password
- `KEY_PASSWORD` - Key password

## Technical notes

- Uses Android Storage Access Framework for vault access
- Task data is stored locally in a Room database for quick access
- Syncs with the vault on app launch and after task modifications
- Field mappings from your TaskNotes config determine which frontmatter fields are used
