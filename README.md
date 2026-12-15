# Valheim Bot

A Discord bot that manages a WoW guild. This first version ships a single feature: **Council
Channels**, which keeps a private `council-<username>` channel for every eligible member (Raider or
Trial) and archives/deletes them automatically.

The bot is stateless: all of its state lives in Discord (roles, categories and channel topics). It
follows an **observe → decide → act** split so the decision logic is a pure, unit-tested function
and Discord only appears behind two thin adapters (a state reader and an action gateway).

## Feature summary

| Action   | When                                                                 |
|----------|----------------------------------------------------------------------|
| Create   | Eligible member with no channel                                      |
| Archive  | Active channel whose member is no longer eligible (or left)          |
| Restore  | Archived channel whose member is eligible again                      |
| Delete   | Archived channel older than 30 days                                  |

- Channel name: `council-<username>` (lowercased/sanitized), `council-<username>-archived` when archived.
- Channel owner lives in the topic: `member:<user id>`; archive date in `archived:<YYYY-MM-DD>`.
- Channels without a valid `member:` tag are never touched.

## Requirements
- Discord bot token with the privileged `GUILD_MEMBERS` intent enabled, and the member cache
  chunked (configured in `Main.kt`).
- The `Council` and `Council Archive` categories set up with the permissions  (everyone denied, officers allowed, bot manage permissions). The bot only manages
  the per-member overwrite.

## Configuration (environment variables)

| Variable                | Default            |
|-------------------------|--------------------|
| `GUILD_ID`              | (required)         |
| `BOT_TOKEN`             | (required)         |
| `RAIDER_ROLE_NAME`      | `Raider`           |
| `TRIAL_ROLE_NAME`       | `Trial`            |
| `OFFICER_ROLE_NAME`     | `Officer`          |
| `COUNCIL_CATEGORY_NAME` | `Council`          |
| `ARCHIVE_CATEGORY_NAME` | `Council Archive`  |

Role and category names are resolved once on startup, exact and case-sensitive. A missing or
ambiguous name stops the valheim with a clear error.

If your roles carry an emoji in their name (e.g. `⚔️ Raider`), the match is still exact: set the
variable to the full role name including the emoji (`RAIDER_ROLE_NAME="⚔️ Raider"`). The defaults
only work for roles named exactly `Raider`, `Trial` and `Officer`.

