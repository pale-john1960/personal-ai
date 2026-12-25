# Monetization framework

This app ships a **paywall framework that is wired but deliberately
disabled**: the current APK restricts nothing. Every gate call is a no-op
constant until the master switch is flipped, so users experience zero
difference today and zero risk of a broken upgrade later.

## The one switch

`domain/Monetization.kt`:

```kotlin
object FeatureGates {
    const val ENFORCE_LIMITS: Boolean = false   // ← flip to true to gate
    ...
}
```

Set `ENFORCE_LIMITS = true` and the free/pro table below is enforced by
every `isUnlocked` call site. `false` (today) short-circuits every check
to `true`.

## The gate table

| Feature      | Free limit          | Notes                          |
|--------------|---------------------|--------------------------------|
| COMPANIONS   | 3 personas          | then paywall on creation       |
| SCENARIOS    | 2 custom scenarios  | built-ins always free          |
| VISION       | 20 Ask-Image turns  | per counter                    |
| WEB_SEARCH   | 10 searches         | per counter                    |
| EXPORT       | 5 exports           | per counter                    |
| MODELS       | 2 configured models | catalog downloads stay free    |

`proOnly: true` makes a feature paid entirely (none are, today).

## How to use a gate (already wired at creation points)

```kotlin
if (!FeatureGates.isUnlocked(FeatureGates.Feature.COMPANIONS, personas.size)) {
    // show the upgrade sheet — never silently block
    return
}
```

`FeatureGates.limitFor(...)` feeds the UI ("Free limit: 3") and
`FeatureGates.gateMessage(...)` gives the explanation string.

## Attaching real payments later

1. Flip `ENFORCE_LIMITS = true`.
2. Replace the `proUnlocked` stub with a real entitlement source:
   - Play Billing: listen for `PURCHASED` acknowledgements of your SKU,
     store the token in DataStore/Keystore, set `proUnlocked`.
   - Any other provider: the framework is provider-agnostic — a single
     boolean drives everything.
3. Add an upgrade sheet at the existing call sites (persona creation,
   scenario creation, vision, search, export).

## Deliberate non-goals today

- No remote-config: the table is code-reviewed, versioned with the APK,
  and honest — limits change with an app update, not silently.
- No dark patterns: gated actions show the limit BEFORE the action, and
  the current build gates nothing at all.
