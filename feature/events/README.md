# feature:events

Events the user adds to a day, with an optional reminder notification.

- `EventsRepository` saves events in its own Room database (`events.db`) and keeps an alarm for each upcoming reminder. Alarms are set again after a restart, a clock change or an app update.
- `EventsSection(date, events, onEventClick)` lists a day's events. `EventEditorSheet` adds, changes or deletes one.
- Depends on `:core:reminders`. Koin apps add `eventsModule`.
