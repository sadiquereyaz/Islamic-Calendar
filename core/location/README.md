# core:location

Approximate device location for features that depend on where the user is, without Google Play services.

- `LocationRepository` finds the device (coarse permission only), caches the last place in its own DataStore, and gives the country code.
- `LocationViewModel` holds the permission and lookup state. Call `rememberLocationPermission(viewModel)` in a screen: it re-checks on resume and remembers when the user denied for good.
- `LocationStateMessage` shows "permission required", "open settings", "location off" or "not found" with the right action. `LocationSettingItem` is a ready settings row.
- Koin apps add `locationModule`. Others build `LocationRepository(context)` and `LocationViewModel(repository)` themselves.

Strings are translated into the same 13 languages as the app.
