#!/usr/bin/env python3
"""Builds a Cricket Companion history database with many finished matches, for measure_history.sh.

The file is made exactly as Room would make it, from the schema Room exports
(data/local/schemas), so the app opens it as its own. Every match is a real one-over match: its
events replay to the totals and result in its columns, so any of them opens on the Summary.

    python3 seed_history.py 300 out.db
"""
import json
import sqlite3
import sys
import time
from pathlib import Path

SCHEMA = (
    Path(__file__).resolve().parents[2]
    / "data/local/schemas/com.gullycricket.data.local.database.CricketCompanionDatabase/1.json"
)
TABLE = "completed_matches"
TEAMS = [
    "Gully Kings", "Street Tigers", "Red Devils", "Royal Challengers XI", "Lahore Qalandars",
    "Karachi Kings", "Mohalla Masters", "Rooftop Rebels", "Lane Legends", "Chowk Chargers",
]


def ball(runs):
    return {"type": "runs", "runs": runs}


def opening():
    return [{"type": "openers", "striker": 0, "nonStriker": 1}, {"type": "bowler", "bowler": 0}]


# Team 1 bats first and makes 6 off the over; then one of three chases.
FIRST = opening() + [ball(1)] * 6 + [{"type": "start_second_innings"}]
CHASES = [
    # Team 2 wins by 3 wickets with 4 balls to spare.
    (opening() + [ball(6), ball(1)], (7, 2, "target_reached"), ("won_by_wickets", "team_two", 3)),
    # Team 1 defends 6.
    (opening() + [ball(0)] * 6, (0, 6, "overs_complete"), ("won_by_runs", "team_one", 6)),
    # Scores level on 6.
    (opening() + [ball(1)] * 6, (6, 6, "overs_complete"), ("tied", None, 0)),
]


def main(count, out):
    database = json.loads(SCHEMA.read_text())["database"]
    entity = database["entities"][0]
    out.unlink(missing_ok=True)
    db = sqlite3.connect(out)
    db.execute(entity["createSql"].replace("${TABLE_NAME}", TABLE))
    for index in entity["indices"]:
        db.execute(index["createSql"].replace("${TABLE_NAME}", TABLE))
    for query in database["setupQueries"]:
        db.execute(query)
    db.execute(f"PRAGMA user_version = {database['version']}")

    now = int(time.time() * 1000)
    hour = 3_600_000
    for i in range(count):
        events, (runs, balls, end), (result, winner, margin) = CHASES[i % len(CHASES)]
        db.execute(
            f"INSERT INTO {TABLE} VALUES (" + ",".join("?" * 29) + ")",
            (
                f"seed-{i:05d}", now - i * hour,
                TEAMS[i % len(TEAMS)], TEAMS[(i + 3) % len(TEAMS)],
                1, 4, "team_one", "[]", "[]", json.dumps(FIRST + events, separators=(",", ":")),
                result, winner, margin,
                "team_one", 6, 0, 6, 0, 0, 0, "overs_complete",
                "team_two", runs, 0, balls, 0, 0, 0, end,
            ),
        )
    db.commit()
    db.close()


if __name__ == "__main__":
    main(int(sys.argv[1]), Path(sys.argv[2]))
