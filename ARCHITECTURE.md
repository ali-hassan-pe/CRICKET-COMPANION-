# Architecture

How Cricket Companion is put together. The rules behind it are in
[ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md); this file describes how they are applied.

## Layers

| Layer | Module | Holds | Depends on |
|---|---|---|---|
| UI | `app` | Compose screens, ViewModels, navigation, design system, Hilt modules | domain, data/local |
| Domain | `domain` | Cricket rules, use cases, repository **interfaces**, domain models | nothing (pure Kotlin) |
| Data | `data/local` | Room (finished matches), DataStore (match in progress), mappers | domain |
| Test support | `testing` | Fakes for every repository, `MainDispatcherRule`, match builders | domain |

The domain module is a plain Kotlin JVM module, so an Android import there will not compile. It
owns the interfaces (`ActiveMatchReader`, `CompletedMatchWriter`, `MatchHistoryReader`, …) and
`data/local` implements them; Hilt binds the two together. Nothing in the UI knows Room or
DataStore exists.

## A screen

Each screen is four small pieces plus a mapper:

```
XxxRoute      gets the ViewModel, collects state, turns one-time Effects into navigation
XxxScreen     stateless: draws UiState, reports taps through onAction(Action)
XxxViewModel  holds a StateFlow<UiState>, handles every Action, sends Effects down a Channel
XxxUiStateMapper  a pure function from the session's data to UiState
```

- State goes down, actions come up. The screen holds no business logic and formats nothing.
- One-time events (navigate, show a snackbar) are `Effect`s on a `Channel`, never state.
- Text is a `UiText` (a string resource plus arguments) that only the UI resolves, so ViewModels
  never touch `Context`.
- Lists in state are `ImmutableList`, and models are `@Immutable`, so Compose can skip redraws.

## Storing a match

- **While it is being played**, the match is one DataStore file: the settings plus the ordered
  list of events the umpire recorded. The score is never stored — it is replayed from the events
  by `ScoringEngine`, so undo is exact and the stored file stays small.
- **Once it is finished**, it is one row in the Room table `completed_matches`: both scores and
  the result in their own columns, the events as JSON. History lists rows without reading the
  JSON, so a long list stays fast.
- Each schema version is exported to `data/local/schemas` and committed, and
  `DatabaseMigrationTest` checks that a database from an older version still opens.

## Errors

Every repository call returns `DataResult<T>` — `Success` or `Error(AppError)`. Exceptions are
caught narrowly at the data layer and turned into an `AppError`; nothing throws into a ViewModel.
Each screen has its own error state with a way to try again.

## Navigation

Type-safe routes (`@Serializable` objects in `core/navigation/Routes.kt`) in one `NavHost`.
Setup is always the root. The Scorepad and the Summary carry a match id; History sits straight
above Setup, so Back from it is always Setup, and a Summary opened from History goes back to the
list.
