"""Writes the demo moments for the store screenshots as an Anyversary import file.

The dates are worked out back from the day the screenshots are taken, so the milestones land
where the slides need them: learning the piano reaches 500 days on the day itself (the milestone
slide), and the rest have milestones coming up over the next few weeks and months.

    python3 store-graphics/make_demo_moments.py --release 0.1.1                    # for today
    python3 store-graphics/make_demo_moments.py --release 0.1.1 --date 2026-12-20

It writes store-graphics/<release>/demo-moments.json, beside that release's screenshots and art.
Import it in the app (Settings, import) on that day.
"""

import argparse
import datetime as dt
import json
from pathlib import Path


def years_before(day: dt.date, years: int) -> dt.date:
    try:
        return day.replace(year=day.year - years)
    except ValueError:  # 29 February
        return day.replace(year=day.year - years, day=28)


def moments(t: dt.date) -> list[dict]:
    d = dt.timedelta
    return [
        # Slide 2: today is 500 days of piano.
        {
            "id": "demo-piano", "title": "Learning the piano", "phrase": "learning the piano",
            "date": (t - d(days=500)).isoformat(), "datePrecision": "day",
            "kind": "started", "owner": {"type": "mine"}, "colour": "amber", "illustration": "keys",
            "countingIn": ["days", "weeks"], "headsUp": "day_before",
        },
        # Mia turns 5 in about three weeks.
        {
            "id": "demo-mia", "title": "Mia’s birthday",
            "date": years_before(t + d(days=19), 5).isoformat(), "datePrecision": "day",
            "kind": "birthday", "owner": {"type": "someone", "name": "Mia"}, "colour": "rose", "illustration": "balloons",
            "headsUp": "week_before",
        },
        # 3,000 days married in 12 days.
        {
            "id": "demo-wedding", "title": "Our wedding",
            "date": (t - d(days=3000 - 12)).isoformat(), "datePrecision": "day",
            "kind": "anniversary", "owner": {"type": "ours", "with": "Sam"}, "colour": "lilac", "illustration": "rings",
            "headsUp": "week_before", "anniversaryOf": "wedding",
        },
        # 2,000 days with Biscuit in about five weeks.
        {
            "id": "demo-biscuit", "title": "Biscuit came home", "phrase": "brought Biscuit home",
            "date": (t - d(days=2000 - 36)).isoformat(), "datePrecision": "day",
            "kind": "other", "owner": {"type": "mine"}, "colour": "sky", "illustration": "dog",
            "headsUp": "day_before",
        },
        # A first marathon, counted in full moons as well.
        {
            "id": "demo-marathon", "title": "My first marathon", "phrase": "ran my first marathon",
            "date": (t - d(days=1462)).isoformat(), "datePrecision": "day",
            "kind": "achieved", "owner": {"type": "mine"}, "colour": "sage", "illustration": "medal",
            "countingIn": ["days", "full_moons"], "headsUp": "day_before",
        },
        # A remembrance: 11 years in about two months, with a quote on the day.
        {
            "id": "demo-nana", "title": "Remembering Nana",
            "date": years_before(t + d(days=58), 11).isoformat(), "datePrecision": "day",
            "kind": "remembrance", "owner": {"type": "someone", "name": "Nana"}, "colour": "sand", "illustration": "forgetmenot",
            "headsUp": "week_before", "remembranceQuotes": True,
        },
        # A trip, counted in weeks too: 3 years since Lisbon in about two months.
        {
            "id": "demo-lisbon", "title": "Lisbon", "phrase": "landed in Lisbon",
            "date": years_before(t + d(days=61), 3).isoformat(), "datePrecision": "day",
            "kind": "other", "owner": {"type": "mine"}, "colour": "sky", "illustration": "plane",
            "countingIn": ["days", "weeks"], "headsUp": "none",
        },
        # Only the month is known.
        {
            "id": "demo-home", "title": "Our first home", "phrase": "living in our first home",
            "date": years_before(t.replace(day=1), 8).replace(month=3).isoformat(), "datePrecision": "month",
            "kind": "started", "owner": {"type": "ours", "with": "Sam"}, "colour": "sage", "illustration": "house",
            "headsUp": "day_before",
        },
        # A birthday with no year: counted on the day itself each year.
        {
            "id": "demo-mum", "title": "Mum’s birthday",
            "date": dt.date(2000, ((t.month + 1) % 12) + 1, 22).isoformat(), "datePrecision": "no_year",
            "kind": "birthday", "owner": {"type": "someone", "name": "Mum"}, "colour": "rose", "illustration": "bouquet",
            "headsUp": "week_before",
        },
    ]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--date", type=dt.date.fromisoformat, default=dt.date.today(),
                        help="the day the screenshots will be taken (default: today)")
    parser.add_argument("--release", required=True,
                        help="the app version these store graphics are for, such as 0.1.1")
    args = parser.parse_args()
    out = Path(__file__).parent / args.release / "demo-moments.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    document = {"format": "anyversary-moments", "version": 3, "moments": moments(args.date)}
    out.write_text(json.dumps(document, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {len(document['moments'])} moments for {args.date} to {out}")


if __name__ == "__main__":
    main()
