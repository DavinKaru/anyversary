# Notification wording

Every notification Anyversary shows: each template, with one example per kind of moment and owner. The examples are produced by the real planner (`core.reminder.ReminderPlanner` and `MomentWording`), and `NotificationWordingSheetTest` fails when this file and the code disagree. Don't edit the examples by hand: when the test fails, it writes the up-to-date sheet to `core/build/NOTIFICATION-WORDING.md`.

Only Big milestones notify. Notifications arrive at the delivery time (9:00 am unless changed). Titles are the moment's timeline sentence (docs/DECISIONS.md § 2).

## Placeholders

| Placeholder | Means | Example |
|---|---|---|
| `{count}` | A number and its unit. In heads-ups, 1 to 9 are spelled out. | 1,000 days · 6 years · 100 weeks · six years |
| `{N}` | An age in years. | 27 |
| `{words}` | The person's own words from the sentence frame ("I started ___", "I ___", "The day we ___"). For their own and shared moments, first person turns into second: I → you, my → your, we → you, our → your. Someone else's words stay as written. | ran my first marathon → ran your first marathon |
| `{Name}` | Someone else's name (or the name a remembrance is for). Never a pronoun. | Sam · Mum and Dad · Nana |
| `{Partner}` | The name a shared moment is with. | Alex |
| `{date}` | The moment's date. | 11 March 2024 |
| `{month}` | The moment's month, when only the month is known. | March 2024 |
| `{title}` | The moment's title. | Our wedding |
| `{day}` | The milestone's day. | Saturday 12 December |
| `{sentence}` | The title on the day, as it reads mid-sentence: lower case unless it starts with a name, small numbers spelled out. | six years married · you turn 27 · Sam turns 27 |

## Heads-ups

A heads-up arrives a day or a week before a Big milestone, at the delivery time, if the moment asks for one.

| Moment | When | Title template | Example title | Body template | Example body |
|---|---|---|---|---|---|
| Any other | A day before | `Tomorrow: {sentence}` | Tomorrow: six years married | `{title} · {day}` | Our wedding · Saturday 12 December |
| Any other | A week before | `In a week: {sentence}` | In a week: six years married | `{title} · {day}` | Our wedding · Saturday 12 December |
| Remembrance | A day before | `{Name}’s remembrance day is tomorrow` | Nana’s remembrance day is tomorrow | `{count} since {Name} · {day}` | 11 years since Nana · Sunday 6 December |
| Remembrance | A week before | `{Name}’s remembrance day is a week away` | Nana’s remembrance day is a week away | `{count} since {Name} · {day}` | 11 years since Nana · Sunday 6 December |

## On the day, by kind of moment

Each row also shows that moment's heads-up a day before, so every kind and owner can be read both ways.

### Birthday

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Yours, an age | `You turn {N}` | You turn 27 | `You were born on {date}. Tap to celebrate.` | You were born on 2 August 1999. Tap to celebrate. | Tomorrow: you turn 27<br>My birthday · Sunday 2 August |
| Yours, a count | `You turn {count} old` | You turn 10,000 days old | `You were born on {date}. Tap to celebrate.` | You were born on 2 August 1999. Tap to celebrate. | Tomorrow: you turn 10,000 days old<br>My birthday · Friday 18 December |
| Yours, no year | `Your birthday` | Your birthday | `Tap to celebrate.` | Tap to celebrate. | Tomorrow: your birthday<br>My birthday · Sunday 2 August |
| Someone’s, an age | `{Name} turns {N}` | Sam turns 27 | `{Name} was born on {date}. Tap to celebrate.` | Sam was born on 2 August 1999. Tap to celebrate. | Tomorrow: Sam turns 27<br>Sam’s birthday · Sunday 2 August |
| Someone’s, a count | `{Name} turns {count} old` | Sam turns 10,000 days old | `{Name} was born on {date}. Tap to celebrate.` | Sam was born on 2 August 1999. Tap to celebrate. | Tomorrow: Sam turns 10,000 days old<br>Sam’s birthday · Friday 18 December |
| Someone’s, no year | `{Name}’s birthday` | Sam’s birthday | `Tap to celebrate.` | Tap to celebrate. | Tomorrow: Sam’s birthday<br>Sam’s birthday · Sunday 2 August |

### Anniversary

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Ours, wedding | `{count} married` | 6 years married | `You & {Partner} got married on {date}. Tap to celebrate.` | You & Alex got married on 12 December 2020. Tap to celebrate. | Tomorrow: six years married<br>Our wedding · Saturday 12 December |
| Ours, getting together | `{count} together` | 10 years together | `You & {Partner} got together on {date}. Tap to celebrate.` | You & Alex got together on 14 February 2016. Tap to celebrate. | Tomorrow: 10 years together<br>Us · Saturday 14 February |
| Ours, engagement | `{count} engaged` | 7 years engaged | `You & {Partner} got engaged on {date}. Tap to celebrate.` | You & Alex got engaged on 1 June 2019. Tap to celebrate. | Tomorrow: seven years engaged<br>Our engagement · Monday 1 June |
| Ours, something else | `{count} since you & {Partner} {words}` | 10 years since you & Alex opened your café | `You & {Partner} {words} on {date}. Tap to celebrate.` | You & Alex opened your café on 10 September 2016. Tap to celebrate. | Tomorrow: 10 years since you & Alex opened your café<br>The café · Thursday 10 September |
| Someone’s, wedding | `{count} since {Name} got married` | 30 years since Mum and Dad got married | `{Name} got married on {date}. Tap to celebrate.` | Mum and Dad got married on 23 November 1996. Tap to celebrate. | Tomorrow: 30 years since Mum and Dad got married<br>Mum and Dad’s wedding · Monday 23 November |
| Someone’s, getting together | `{count} since {Name} got together` | 5 years since Mum and Dad got together | `{Name} got together on {date}. Tap to celebrate.` | Mum and Dad got together on 8 May 2021. Tap to celebrate. | Tomorrow: five years since Mum and Dad got together<br>Mum and Dad · Friday 8 May |
| Someone’s, engagement | `{count} since {Name} got engaged` | 1 year since Mum and Dad got engaged | `{Name} got engaged on {date}. Tap to celebrate.` | Mum and Dad got engaged on 4 October 2025. Tap to celebrate. | Tomorrow: one year since Mum and Dad got engaged<br>Mum and Dad’s engagement · Sunday 4 October |
| Someone’s, something else | `{count} since {Name} {words}` | 20 years since Mum and Dad opened their bakery | `{Name} {words} on {date}. Tap to celebrate.` | Mum and Dad opened their bakery on 1 March 2006. Tap to celebrate. | Tomorrow: 20 years since Mum and Dad opened their bakery<br>The bakery · Sunday 1 March |

### Started something

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Yours | `{count} of {words}` | 1,000 days of running | `You started on {date}. Tap to celebrate.` | You started on 11 March 2024. Tap to celebrate. | Tomorrow: 1,000 days of running<br>Running · Sunday 6 December |
| Yours, month only | `{count} of {words}` | 1,000 days of learning Spanish | `You started in {month}. Tap to celebrate.` | You started in March 2024. Tap to celebrate. | Tomorrow: 1,000 days of learning Spanish<br>Spanish · Thursday 26 November |
| Ours | `{count} of {words}` | 8 years of living in your first home | `You & {Partner} started on {date}. Tap to celebrate.` | You & Alex started on 21 April 2018. Tap to celebrate. | Tomorrow: eight years of living in your first home<br>Our first home · Tuesday 21 April |
| Someone’s | `{count} since {Name} started {words}` | 100 weeks since Sam started learning the piano | `{Name} started on {date}. Tap to celebrate.` | Sam started on 14 September 2025. Tap to celebrate. | Tomorrow: 100 weeks since Sam started learning the piano<br>Sam’s piano · Sunday 15 August |

### Achieved something

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Yours | `{count} since you {words}` | 1 year since you ran your first marathon | `You {words} on {date}. Tap to celebrate.` | You ran your first marathon on 3 February 2026. Tap to celebrate. | Tomorrow: one year since you ran your first marathon<br>First marathon · Wednesday 3 February |
| Ours | `{count} since you & {Partner} {words}` | 1,000 days since you & Alex climbed Kilimanjaro | `You & {Partner} {words} on {date}. Tap to celebrate.` | You & Alex climbed Kilimanjaro on 20 March 2024. Tap to celebrate. | Tomorrow: 1,000 days since you & Alex climbed Kilimanjaro<br>Kilimanjaro · Tuesday 15 December |
| Someone’s | `{count} since {Name} {words}` | 5 years since Sam graduated from uni | `{Name} {words} on {date}. Tap to celebrate.` | Sam graduated from uni on 30 November 2021. Tap to celebrate. | Tomorrow: five years since Sam graduated from uni<br>Sam’s graduation · Monday 30 November |
| Without words | `{count} since {title}` | 1 year since First marathon | `{title}, {date}. Tap to celebrate.` | First marathon, 3 February 2026. Tap to celebrate. | Tomorrow: one year since First marathon<br>First marathon · Wednesday 3 February |

### Something else

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Yours | `{count} since you {words}` | 10 years since you moved to Melbourne | `You {words} on {date}. Tap to celebrate.` | You moved to Melbourne on 1 July 2016. Tap to celebrate. | Tomorrow: 10 years since you moved to Melbourne<br>Melbourne · Wednesday 1 July |
| Ours | `{count} since you & {Partner} {words}` | 100 months since you & Alex got the keys to your first home | `You & {Partner} {words} on {date}. Tap to celebrate.` | You & Alex got the keys to your first home on 21 April 2018. Tap to celebrate. | Tomorrow: 100 months since you & Alex got the keys to your first home<br>Our first home · Friday 21 August |
| Someone’s | `{count} since {Name} {words}` | 3 years since Sam moved to Perth | `{Name} {words} on {date}. Tap to celebrate.` | Sam moved to Perth on 15 January 2023. Tap to celebrate. | Tomorrow: three years since Sam moved to Perth<br>Sam in Perth · Thursday 15 January |

### Remembrance

| Who | Title template | Example title | Body template | Example body | Heads-up a day before |
|---|---|---|---|---|---|
| Someone remembered, years | `{count} since {Name}` | 11 years since Nana | `Thinking of {Name} today.` | Thinking of Nana today. | Nana’s remembrance day is tomorrow<br>11 years since Nana · Sunday 6 December |
| Someone remembered, a count | `{count} since {Name}` | 10,000 days since Grandad | `Thinking of {Name} today.` | Thinking of Grandad today. | Grandad’s remembrance day is tomorrow<br>10,000 days since Grandad · Friday 18 December |

## Notes

- Remembrance notifications, heads-ups included, never say "celebrate" and arrive quietly: no sound on Android ("Remembrance days" channel, low importance) or iOS (passive).
- "Without words" covers a moment saved with no sentence-frame words, such as one from an older moments file. Setup always asks for them.
- A birthday without a year has no age, so it has no "born on" line either.
- English only for now. Translations will move these templates into resources.
