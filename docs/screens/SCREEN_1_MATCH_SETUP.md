# Screen 1: Match Setup

Build order: **1 of 4**. Follow `ENGINEERING_GUIDELINES.md` for every rule on architecture, strings, colors and testing.

## Goal

The user enters the team names and the number of overs, chooses who bats first, and starts the match.

## What the screen shows

```
Gully Cricket

Team 1   [ Gully Boys           ]
Team 2   [ Royal Challengers    ]

Overs per innings: 5
1 ●━━━━━○────────────────── 20

Players per side     [ − ]  6  [ + ]

Batting first
[ Gully Boys ✓ ] [ Royal Challengers ]
[ Toss coin ]

[          Start match          ]
```

## Features

| ID | Feature | Details |
|---|---|---|
| SET-01 | Team names | Two text fields. Placeholders: "Gully Boys" and "Royal Challengers". |
| SET-02 | Name validation | Required, 20 characters at most, and the two names must be different (ignore upper and lower case). Show the error only after the user has typed in the field. |
| SET-03 | Overs | Slider from 1 to 20. Default 5. The current value is shown in the label. |
| SET-04 | Players per side | − and + buttons, from 2 to 11. Default 6. An innings ends when players − 1 wickets fall. |
| SET-05 | Batting first | Pick one of the two teams. Default is Team 1. |
| SET-06 | Coin toss | "Toss coin" picks a random winner, who chooses to bat or bowl. The result sets who bats first. |
| SET-07 | Start match | Enabled only when the form is valid. Saves the match and opens the Live Scorepad. A double tap must not create two matches. |
| SET-08 | Resume | If an unfinished match exists, show a "Resume" card. Starting a new match then asks for confirmation to delete the old one. |
| SET-09 | Rotation | Typed values survive screen rotation. |
| SET-10 | Save error | If saving fails, show a snackbar and keep the form as it is. |

## Backend (what has to exist)

- **Match model:** team names, overs, players per side, who bats first.
- **Validator:** checks names, overs and players.
- **Coin tosser:** an interface, so tests can control the result.
- **Create match use case:** builds the match and saves it.
- **Active match repository:** an interface that saves and loads the one unfinished match. Implement it with DataStore.
- **ViewModel:** one `StateFlow<SetupUiState>`, one `onAction()` function and one-time effects for navigation and snackbars.

## Testing

### 1. Unit tests per feature (`src/test`)

| Feature | Tests |
|---|---|
| SET-02 | blank name rejected · name of only spaces rejected · 21 characters rejected · 20 characters accepted · same name in a different case rejected |
| SET-03 | overs below 1 and above 20 rejected · 1 and 20 accepted |
| SET-04 | players below 2 and above 11 rejected · 2 and 11 accepted |
| SET-06 | a fake coin tosser makes heads give Team 1 and tails give Team 2 · choosing "bowl" makes the other team bat first |
| SET-07 | create match saves trimmed names, overs and players · returns the new match id · returns an error when saving fails |
| SET-08 | saving a new match replaces the unfinished one |

### 2. ViewModel tests (`src/test`)

Use fake repositories and a fake coin tosser.

- Initial state: 5 overs, 6 players, Team 1 batting first.
- Start is disabled until both names are valid.
- No error is shown before the user types.
- Duplicate names show an error and disable Start.
- The players stepper stops at 2 and 11.
- Toss result updates who bats first.
- Start saves the match and sends the navigate effect.
- Tapping Start twice creates only one match.
- Start with an unfinished match shows the confirm dialog first.
- A save failure sends a snackbar effect and enables Start again.

### 3. UI tests (`src/androidTest`)

Test the stateless `SetupContent` with fake state, and check which actions it sends.

- Both name fields and the Start button are shown.
- Typing in a field sends the right action.
- Start is disabled when the form is invalid, and sends `StartClicked` when valid.
- An error message is shown under the field.
- The overs label shows the current value.
- The − button is disabled at 2 players, and + at 11.
- Selecting Team 2 sends the "batting first" action.
- The toss dialog shows and sends the choice.
- The Resume card shows only when an unfinished match exists.

### 4. Integration tests (`src/androidTest`)

- Fill in valid names, tap Start, and the Scorepad opens.
- Typed names survive activity recreation.

### 5. Manual checks

- Rotate the phone. Test with 200% font size. Test dark mode. Test with TalkBack.

## Definition of done

- [ ] SET-01 to SET-10 work on a real phone.
- [ ] No hardcoded strings, colors, dimensions or cricket numbers.
- [ ] All unit, ViewModel, UI and integration tests above pass.
- [ ] Lint and formatting checks pass with zero warnings.
