# Screen 3: Scorecard Summary

Build order: **3 of 4**. Follow `ENGINEERING_GUIDELINES.md` for every rule on architecture, strings, colors and testing.

## Goal

When the second innings ends, the app shows who won and both teams' scores. It also saves the finished match to history.

## What the screen shows

```
Match result

   Gully Boys won by 3 wickets
   6 overs per side, 6 players per team

Royal Challengers          60 / 4
6.0 overs. Extras 3 (wides 2, no balls 1)

Gully Boys  [trophy] Winner  61 / 2
5.3 overs. Extras 1 (wides 1, no balls 0)

[          New match          ]
[        Match history        ]   ← added in Screen 4
```

## Result rules

| Situation | Result |
|---|---|
| Second team scored more | Second team wins by (players − 1 − wickets lost) wickets |
| Second team scored less | First team wins by the difference in runs |
| Scores are level | Match tied |

Use singular words for 1: "1 wicket", "1 run".

## Features

| ID | Feature | Details |
|---|---|---|
| SUM-01 | Opens automatically | Opens when the second innings ends (the Scorepad sends the user here). |
| SUM-02 | Result headline | "Gully Boys won by 3 wickets", "Royal Challengers won by 12 runs" or "Match tied". |
| SUM-03 | Match format | A line such as "6 overs per side, 6 players per team". |
| SUM-04 | Scorecard | Both innings in batting order: team, score, overs and extras (wides and no balls). |
| SUM-05 | Winner marker | The winning team gets a trophy icon and the word "Winner" (not color alone). A tie has no winner. |
| SUM-06 | Save to history | The finished match is saved automatically, **exactly once**, even after rotation or reopening. |
| SUM-07 | Clear unfinished match | After a successful save, the unfinished match is removed. If saving fails, it is kept so nothing is lost. |
| SUM-08 | New match | "New match" goes to Setup. System back also goes to Setup, never back to the finished Scorepad. |
| SUM-09 | Open a saved match | The screen can also open a match already in history (used by Screen 4). |
| SUM-10 | Error | If saving fails, show "The result wasn’t saved. Your match is safe." with "Try again" and "Back to setup". |

## Backend (what has to exist)

- **Result calculator:** a plain Kotlin class that returns the winner and the margin.
- **Completed match model:** id, settings, both innings scores, result and finish time.
- **History storage:** a Room database with one table for finished matches. The match id is the primary key, so saving the same match twice replaces it instead of adding a second row.
- **Interfaces:** one to save a finished match and one to find a match by id.
- **Finish match use case:** reads the unfinished match, works out the result, saves it to history, then clears the unfinished match.
- **Load summary use case:** looks in history first. If the match is not there yet, it finishes the unfinished match.
- **ViewModel:** loads the result and exposes a `StateFlow<SummaryUiState>` (loading, error or ready).

## Testing

### 1. Unit tests per feature (`src/test`)

| Feature | Tests |
|---|---|
| SUM-02 | chasing team passes the target and wins by the wickets left · wins by 1 wicket · falls short and loses by the run difference · level scores give a tie · correct winner when Team 2 batted first |
| SUM-02 text | "1 wicket" and "1 run" use singular · tie text is correct |
| SUM-03 / SUM-04 | format line uses the right overs and players · both innings listed in batting order |
| SUM-05 | only the winning innings is marked as winner · a tie marks nobody |
| SUM-06 | finish match saves scores, result and time · loading a saved match does not save it again · running finish twice leaves one history row |
| SUM-07 | the unfinished match is cleared after saving · it is kept when saving fails |
| SUM-10 | a storage error becomes the error state · a match that is not finished returns "not found" |

### 2. Database tests (`src/androidTest`, in-memory Room)

- Save and find by id returns the same match.
- Saving the same id twice keeps one row.
- Finding an unknown id returns nothing.

### 3. ViewModel tests (`src/test`)

- Shows loading, then the result.
- Shows the error state when saving fails, and "Try again" loads again.
- "New match" and "Back to setup" send the navigate-to-Setup effect.

### 4. UI tests (`src/androidTest`)

Test the stateless `SummaryContent` with fake state.

- The headline and the format line are shown.
- Both innings rows are shown in order.
- The winner row shows "Winner". A tie shows no "Winner".
- "New match" sends its action.
- The error state shows "Try again" and "Back to setup".

### 5. Integration tests (`src/androidTest`)

- Finish a match and see the right winner on the Summary.
- Press back and Setup opens with no Resume card.
- Rotate the screen and the result is the same.
- Recreating the screen does not add a second history row.

### 6. Manual checks

- Play three short matches: won by runs, won by wickets, and tied. Check each headline.
- Win by exactly 1 run and by 1 wicket to check the wording.
- With TalkBack on, the headline is read first.

## Definition of done

- [ ] SUM-01 to SUM-10 work on a real phone.
- [ ] A finished match is saved exactly once, and a failed save never loses the match.
- [ ] The result calculator has no Android imports and full test coverage.
- [ ] No hardcoded strings, colors, dimensions or cricket numbers.
- [ ] All unit, database, ViewModel, UI and integration tests above pass.
- [ ] Lint and formatting checks pass with zero warnings.
