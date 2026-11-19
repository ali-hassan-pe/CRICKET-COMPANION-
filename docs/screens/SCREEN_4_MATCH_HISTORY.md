# Screen 4: Match History

Build order: **4 of 4** (optional in the original brief, so it can come last). Follow `ENGINEERING_GUIDELINES.md` for every rule on architecture, strings, colors and testing.

## Goal

Show every finished match saved on the phone, newest first. Tapping a match opens its scorecard.

## What the screen shows

```
←  Match history                    ⋮ (Clear history)

17 Nov 2026, 5:42 PM
Gully Boys won by 3 wickets
Royal Challengers      60 / 4 (6.0)
Gully Boys             61 / 2 (5.3)

16 Nov 2026, 6:10 PM
Match tied
Street Kings           38 / 5 (4.0)
Gully Boys             38 / 3 (4.0)
```

With no matches:

```
        No matches yet
 Finished matches show up here.
        [ Start a match ]
```

## Features

| ID | Feature | Details |
|---|---|---|
| HIS-01 | Entry points | A History icon on Setup and a "Match history" button on the Summary both open this screen. |
| HIS-02 | Match list | Newest first. Each card shows date and time, the result and both innings (team, score, overs). |
| HIS-03 | Live updates | The list updates by itself when matches are added or removed. |
| HIS-04 | Open a match | Tapping a card opens its Scorecard Summary. Back returns to the list. |
| HIS-05 | Empty state | "No matches yet" with a "Start a match" button that goes to Setup. |
| HIS-06 | Clear history | A menu item asks "Delete all matches?" first. Hidden when the list is empty. |
| HIS-07 | Swipe to delete (optional) | Swiping a card deletes it and shows "Match deleted" with an Undo action. |
| HIS-08 | Smooth scrolling | Use `LazyColumn` with the match id as the key, so hundreds of matches scroll well. |
| HIS-09 | Error | If history can't be read, show "Match history couldn’t be loaded." with "Try again". |
| HIS-10 | Accessibility | TalkBack reads each card as one item and announces "Open scorecard". |

## Backend (what has to exist)

- **Uses Screen 3's Room database.** The table already exists, so no new table is needed.
- **New queries:** list all matches newest first, delete one, delete all.
- **New interfaces:** one to read all matches (as a `Flow`) and one to delete. Don't change the interfaces from Screen 3.
- **Date formatter:** an interface that turns a time into text for the phone's language and time zone, so tests can give it a fixed zone.
- **ViewModel:** exposes one `StateFlow<HistoryUiState>` (loading, empty, error or list) and effects for navigation and snackbars. Date formatting happens here, not in the composable.
- **Changes to earlier screens:** add the History icon to Setup and the History button to Summary, each with a new action and navigation effect.

## Testing

### 1. Unit tests per feature (`src/test`)

| Feature | Tests |
|---|---|
| HIS-02 | list keeps newest-first order · each card has date, result and both innings · date uses the given time zone |
| HIS-05 | an empty list becomes the empty state |
| HIS-06 | clear history deletes every match |
| HIS-07 | deleting one match removes only that match · undo restores it |
| HIS-09 | a storage error becomes the error state |

### 2. Database tests (`src/androidTest`, in-memory Room)

- The list comes back newest first.
- The list emits again after an insert.
- Deleting by id removes only that match.
- Deleting all empties the table.

### 3. ViewModel tests (`src/test`)

- Shows loading, then the matches newest first.
- Shows the empty state when there are none.
- The list updates when a match is saved.
- Tapping a match sends the navigate-to-Summary effect.
- "Start a match" sends the navigate-to-Setup effect.
- Clear history asks first, then empties the list after confirming. Dismissing the dialog keeps everything.
- A failed delete shows a message and keeps the matches.
- A read error shows the error state, and "Try again" reloads.
- History icon (Setup) and History button (Summary) each send a navigate effect.

### 4. UI tests (`src/androidTest`)

Test the stateless `HistoryContent` with fake state.

- Cards show date, result and scores.
- Tapping a card sends its match id.
- The empty state shows the message and the Start button.
- "Clear history" is hidden when the list is empty.
- The clear dialog sends the confirm action.
- A list of 100 matches scrolls to the last one.
- The error state shows "Try again".
- Each card is one accessible item with a click label.
- The History icon on Setup and the History button on Summary send their actions.

### 5. Integration tests (`src/androidTest`)

- The History icon on Setup opens History.
- The History button on Summary opens History.
- Finished matches appear newest first.
- Tapping a match opens its Summary, and back returns to the list.
- Clearing history shows the empty state.

### 6. Manual checks

- Play three matches and check the order, the results and opening each one.
- Check the empty state on a fresh install.

## Definition of done

- [ ] HIS-01 to HIS-10 work on a real phone (HIS-07 only if built).
- [ ] The list uses `LazyColumn` with the match id as the key.
- [ ] No hardcoded strings, colors, dimensions or date formats in composables.
- [ ] All unit, database, ViewModel, UI and integration tests above pass.
- [ ] Lint and formatting checks pass with zero warnings.

## Final release checklist (end of the project)

1. Write one full-journey UI test: Setup → toss → first innings → innings break → chase → Summary → History → open the match → New match.
2. Run all tests and checks: `./gradlew lint ktlintCheck testDebugUnitTest connectedDebugAndroidTest`, then check coverage against `ENGINEERING_GUIDELINES.md`.
3. Play a full match outdoors on a fresh install.
4. Walk through all four screens with TalkBack, in dark mode and at 200% font size.
5. Build and test a release (minified) version, because code shrinking can break navigation or saving if the keep rules are missing.
