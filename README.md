# ValkyriaAirdrops

Randomized Warzone/WorldEdit supply-drop events for the Mira ecosystem.

## Downloads and compatibility

| Server target | Java | Final JAR name | Download |
| --- | --- | --- | --- |
| **Paper 1.18.2** | 17 | `MiraAirdrops_1.18.2.jar` | [Download 1.18.2 JAR](https://github.com/FiveSOCE/Valkyria-Airdrops/releases/download/dev-1.18.2/MiraAirdrops_1.18.2.jar) |
| **Paper 1.21.11–26.3** | Java 21 baseline; Paper 26.3 requires Java 25 | `ValkyriaAirdrops_1.21.11-26.3.jar` | [Download modern JAR](https://github.com/FiveSOCE/Valkyria-Airdrops/releases/download/valkyria-modern-1.21.11-26.3/ValkyriaAirdrops_1.21.11-26.3.jar) |

**Build status:** Modern build passed ([CI run 46888618959](https://github.com/FiveSOCE/Valkyria-Airdrops/actions/runs/46888618959)), source `bc1628cd6bf12a16df574f3a4227c03b21b8945f`. Published JAR SHA-256: `f16822a625ef3b0e09f7a2ee90fbff31ce72f9a41b40d035696e32ad945d144c`. In-game testing remains outstanding.

**Installation:** Back up plugin data, remove older JAR copies and install only the build matching your server. Never install both builds together.

[Legacy source](https://github.com/FiveSOCE/Valkyria-Airdrops/tree/compat/1.18.2) · [Modern source](https://github.com/FiveSOCE/Valkyria-Airdrops) · [All releases](https://github.com/FiveSOCE/Valkyria-Airdrops/releases)

## v0.1.7 event/voucher integration

MiraAirdrops exposes its live `AirdropService` through the plugin entrypoint for first-party Mira integrations. MiraItems can therefore reject an Airdrop Call voucher while an event is already inbound/active, and MiraEvents can start Enhanced Airdrops without bypassing the normal Airdrop service state machine.

## v0.1.6 hardening

- MiraFactions and WorldEdit integrations are isolated behind conditionally loaded bridges, so either soft dependency can be absent without breaking the base plugin.
- WarZone resolution now uses the Bukkit ServicesManager where MiraFactions actually registers its public API.
- Active events reconcile missing falling entities and missing landed crates every configured interval, respawning the original reward payload instead of leaving unreachable remaining crates.
- Releases are no longer published from ordinary main-branch pushes. Publication only occurs from an explicit `release/*` branch based on the final successful commit.

## Requirements

- Paper 1.21.11
- Java 21
- MiraCore 0.4.1+
- MiraFactions 0.2.18+ when using WARZONE region mode
- WorldEdit 7.3.19+ when capturing a WorldEdit region

MiraFactions and WorldEdit are optional integrations. The selected region mode must have its dependency/configuration available before an event can start.

## Core behavior

- automatic or administrator-started airdrop events
- configurable 30-second inbound warning
- randomly spawns 20-50 crates by default
- no fixed crate locations
- falling chest presentation
- crates never intentionally replace existing blocks
- 1-5 ItemStack rewards per crate by default
- exact ItemStacks are preserved, including custom metadata/PDC
- right-click instantly claims a crate and removes it
- MiraCore RewardService queues rewards before the crate is consumed
- inventory overflow remains safely claimable through MiraCore rewards
- event remains active until every crate is claimed or an administrator cancels it
- remaining crate count broadcasts after claims
- completion and cancellation broadcasts
- standard Mira player-facing prefix
- MiraCore audit entries for inbound/start/claim/cancel/completion actions
- tab completion for the command suite

## Persistence and protection

Active events are persisted in `event-state.yml`.

On a clean restart, transient falling entities/chests are removed after their logical state is saved, then restored on startup. Remaining crate payloads and locations survive the restart.

Airdrop chests use PersistentDataContainer identity and are protected against:

- normal block breaking
- pistons
- explosions
- fire/burn
- fluid replacement
- relevant block physics

This avoids treating ordinary player chests as airdrop crates and reduces duplication or accidental destruction paths.

## Region modes

### MiraFactions WarZone

Set `region.mode: WARZONE`.

MiraAirdrops asks the MiraFactions public API whether sampled locations are WarZone territory. Sampling first checks around the configured world's spawn within `warzone-search-radius`, then falls back toward the world border if necessary.

Relevant config:

```yaml
region:
  mode: WARZONE
  warzone-world: world
  warzone-search-radius: 1500
  warzone-search-attempts: 2000
```

### WorldEdit

1. Make a WorldEdit selection with the wand.
2. Open `/airdrop`.
3. Click **Capture WorldEdit Selection**.
4. Switch the region mode to `WORLDEDIT`.

The captured bounds are copied into MiraAirdrops configuration so the event does not depend on the administrator keeping the WorldEdit selection active.

## Administration

`/airdrop` opens the administration GUI.

The GUI controls:

- start/cancel
- event status
- region mode
- capture WorldEdit selection
- WarZone target world
- minimum/maximum crate count
- minimum/maximum rewards per crate
- automatic event toggle
- automatic event interval
- real ItemStack loot-pool editor

Commands:

- `/airdrop`
- `/airdrop start`
- `/airdrop cancel`
- `/airdrop status`

Alias:

- `/airdrops`

## Permissions

- `miraairdrops.admin` - administration, default OP
- `miraairdrops.status` - view event status, default true

## Configuration files

- `config.yml` - event scheduling, region mode, crate counts and messages
- `loot.yml` - exact ItemStack loot-pool storage
- `event-state.yml` - runtime event persistence generated automatically

## v0.1.7 watchdog fix

- MiraFactions 0.2.17 claim/territory lookups no longer call `Location#getChunk()`; claim keys are derived directly from block coordinates.
- WarZone sampling in MiraAirdrops only considers chunks that are already loaded.
- Terrain height checks therefore cannot trigger synchronous chunk generation during airdrop spawning or reconciliation.
- This directly addresses the Paper watchdog stalls caused by WarZone probes waiting for chunk generation on the server thread.



## v0.1.7 fixed-altitude falling crates

- Supply crates now spawn at `event.spawn-y`, default **Y=110**.
- The exact spawn block must be air. Occupied Y=110 positions are skipped and another X/Z column is selected.
- WarZone mode samples loaded MiraFactions WarZone chunks.
- WorldEdit mode uses the saved selection as the X/Z footprint.
- Falling crates use normal gravity and settle as chests on the first valid solid surface below.
- Duplicate active drop columns are rejected.
- Persisted or externally removed crates respawn through the same Y=110 selector.
- The admin GUI now includes **Teleport to nearest Crate**. Each click resolves the nearest currently landed active crate, so claimed/removed crates are skipped automatically.



## v0.1.7 falling sand crate physics

- Airborne airdrops are now `FallingBlock` **sand**, not chest blocks.
- Sand spawns at the configured Y=110 air position and uses vanilla falling-block gravity.
- On a valid landing, MiraAirdrops cancels the sand placement and explicitly places the marked loot chest at the landing block.
- No sand block is left behind after a successful landing.
- Existing Y=110 spawn selection, WarZone/WorldEdit targeting, persistence, reconciliation, and nearest-crate teleport remain intact.


## Dependencies and installation

- **Required:** MiraCore; matching Paper version and Java runtime.
- **Optional integrations:** MiraFactions, WorldEdit.
- Back up plugin data, remove old JARs, and restart after installing the appropriate release.

## Commands

| Command | Purpose |
| --- | --- |
| `/airdrop` | MiraAirdrops status and administration. |

## Modern installation

Fresh Valkyria data directory; no automatic legacy data import. Legacy Java integration contracts and permission nodes remain available during the coordinated rebrand. Never install both plugin JARs.
