# Screen 2: Live Scorepad

Build order: **2 of 4**. This is the core of the app. Follow `ENGINEERING_GUIDELINES.md` for every rule on architecture, strings, colors and testing.

## Goal

The umpire records every ball with one tap. The app keeps the score, the overs and the target, ends each innings by itself, and opens the Summary when the match is over.

## What the screen shows

```
Gully Boys batting
        45 / 2
Overs: 4.2 / 6        Run rate: 10.38
Target 61. Need 16 from 10 balls.      ← second innings only

This over:  (1) (Wd) (4) (W)

[ 0 ] [ 1 ] [ 2 ] [ 3 ]
[ 4 ] [ 6 ] [ Wide ] [ No ball ]
[      Wicket      ] [ Undo ]
```

## Cricket rules the app follows

| Button | Runs added | Counts as a ball? | Other |
|---|---|---|---|
| 0, 1, 2, 3, 4, 6 | that number | Yes | |
| Wicket | 0 | Yes | wickets + 1 |
| Wide | 1 | No | |
| No ball | 1 | No | |

An innings ends when any of these happens:

1. All overs are bowled (overs × 6 legal balls).
2. The team is all out (players − 1 wickets).
3. Second innings only: the team passes the first innings score.
4. The umpire taps "End innings".

Overs are shown as completed overs, a dot, then balls in the current over (26 balls = `4.2`). Run rate is runs × 6 ÷ legal balls. The target is the first innings score + 1.

## Features

| ID | Feature | Details |
|---|---|---|
| SCO-01 | Scoreboard | Batting team, score as "runs / wickets", overs and run rate. |
| SCO-02 | Chase info | In the second innings, show the target, runs needed and balls left. |
| SCO-03 | Scoring buttons | 0, 1, 2, 3, 4, 6, Wide, No ball and Wicket. Buttons are large (at least 72dp tall). |
| SCO-04 | This over | Shows each ball of the current over, extras included. Clears when the over is complete. |
| SCO-05 | Undo | Removes the last ball, even across the innings break. Disabled when there is nothing to undo. |
| SCO-06 | Innings break | When the first innings ends, show its score and the target, with "Start second innings" and Undo. |
| SCO-07 | Auto finish | When the second innings ends, open the Summary without an extra tap. |
| SCO-08 | Menu | "End innings" and "Quit match", each with a confirm dialog. |
| SCO-09 | Auto save | Save after every tap. Closing the app or rotating never loses a ball. |
| SCO-10 | Fast taps | Two fast taps are both recorded, in order. |
| SCO-11 | Screen on | The screen stays on while scoring. |
| SCO-12 | Save error | If saving fails, show a snackbar and keep the old score. |

## Backend (what has to exist)

- **Events:** the saved match holds the list of events (runs, wicket, wide, no ball, end innings, start second innings). Don't save the score itself.
- **Scoring engine:** a plain Kotlin class with no Android code. It reads the event list and returns the current score, overs, phase and chase info. Undo means removing the last event.
- **Use cases:** record an event, undo, quit match.
- **ViewModel:** gets the match id from navigation, exposes one `StateFlow<ScorepadUiState>`, processes taps one at a time, and sends effects for the Summary and snackbars.

## Testing

### 1. Unit tests per feature (`src/test`)

Test the scoring engine first. It is the most important code in the app.

| Feature | Tests |
|---|---|
| SCO-01 | new match starts at 0 / 0 · each run option adds its runs and one ball · wicket adds a wicket and one ball |
| Extras | wide adds 1 run and no ball · no ball adds 1 run and no ball |
| Overs | 26 legal balls shows `4.2` · 6 balls shows `1.0` · wides and no balls don't change the overs · run rate is `0.00` with no balls |
| SCO-04 | this-over list keeps the order · clears after the 6th legal ball · extras don't complete an over |
| Innings end | ends after all overs · ends when players − 1 wickets fall · ends when "End innings" is used |
| SCO-06 | scoring is not allowed during the break · starting the second innings switches the batting team |
| SCO-02 | target = first score + 1 · runs needed and balls left update after every ball · wides don't reduce balls left |
| SCO-07 | second innings ends the moment the target is passed (even on a wide) · ends when overs or wickets run out · nothing can be scored after the match ends |
| SCO-05 | removing the last event restores the previous state · removing the ball that ended an innings returns to that innings · undo is unavailable with no events |

### 2. ViewModel tests (`src/test`)

- Shows loading, then the current score.
- Shows an error when the match does not exist.
- Tapping 4 changes the score to 4 / 0.
- A wide adds a run and does not change the overs.
- Undo restores the previous score.
- Finishing the second innings sends the "go to Summary" effect.
- "End innings" and "Quit" ask for confirmation first.
- Confirming Quit deletes the match and goes back to Setup.
- Two fast taps are both recorded in order.
- A failed save sends a snackbar effect and keeps the old score.

### 3. UI tests (`src/androidTest`)

Test the stateless `ScorepadContent` with fake state.

- The scoreboard shows the score, overs and run rate.
- The chase line shows only in the second innings.
- Each run button sends its runs. Wicket, Wide and No ball send their actions.
- Ball chips in "This over" have content descriptions.
- Undo is disabled when there is nothing to undo.
- The innings break panel replaces the scoring buttons.
- "End innings" is hidden during the break.
- Scoring buttons are at least 72dp tall.

### 4. Integration tests (`src/androidTest`)

- Score a full first innings and see the innings break.
- Rotate the screen (recreate the activity) and the score is unchanged.
- Press back, and the Resume card is on Setup.
- Pass the target and the Summary opens.

### 5. Manual checks

- Score a real street match outdoors, in bright light.
- Tap as fast as possible and compare the score with the number of taps.
- Turn on "Don't keep activities", leave the app mid-over, and come back.
- Check that the screen never dims or locks while scoring.

## Definition of done

- [ ] SCO-01 to SCO-12 work on a real phone.
- [ ] The scoring engine has no Android imports, and every rule above has a test.
- [ ] Undo works back to the first ball.
- [ ] No hardcoded strings, colors, dimensions or cricket numbers.
- [ ] All unit, ViewModel, UI and integration tests above pass.
- [ ] Lint and formatting checks pass with zero warnings.
