# Prehooked configuration

Prehooked creates `config/hooked.cfg` on first launch. Configuration is loaded during startup, so restart the client or
server after changing it.

## General settings

| Property | Default | Range | Purpose |
| --- | ---: | ---: | --- |
| `searchLocations` | `1` | `1`–`15` | Bit mask selecting where equipped hooks are discovered |
| `stateSyncInterval` | `2` | `1`–`20` ticks | Interval between active server hook-state updates |
| `enableRedHookFlight` | `true` | Boolean | Enables flight once at least two Red Hook anchors have planted |

`searchLocations` uses `1=Baubles`, `2=held item`, `4=hotbar`, and `8=main inventory`. Add values to enable multiple
locations. Search order is always Baubles, held item, hotbar, then main inventory.

## Per-tier hook settings

Each `hooks.<tier>` category (`wood`, `iron`, `diamond`, `red`, and `ender`) contains:

| Property | Range | Purpose |
| --- | ---: | --- |
| `maxAnchors` | `1`–`16` | Maximum simultaneous anchors; Red Hook is limited to `1`–`4` |
| `rangeBlocks` | `1`–`256` | Maximum firing distance and rope length, in blocks |
| `projectileSpeedBlocksPerTick` | `0.01`–`128` | Hook-head extension speed |
| `pullSpeedBlocksPerTick` | `0.01`–`128` | Maximum player speed toward planted anchors |
| `retractSpeedBlocksPerTick` | `0.01`–`256` | Base return speed, increased by the owner's current speed |

Default speeds are in blocks per tick. When upgrading from 1.1.x, each value matching its old default is updated once. Custom values carry forward.

| Tier | Anchors | Range | Projectile speed | Pull speed | Retract speed |
| --- | ---: | ---: | ---: | ---: | ---: |
| Wood | 1 | 16 | 0.6 | 0.3 | 1.2 |
| Iron | 2 | 32 | 1.2 | 0.6 | 2.4 |
| Diamond | 4 | 64 | 2.4 | 1.2 | 4.8 |
| Red | 3 | 16 | 0.4 | 0.3 | 0.8 |
| Ender | 1 | 96 | 96 | 2.4 | 192 |

## Multiplayer authority

The server automatically sends `searchLocations`, `enableRedHookFlight`, and every per-tier statistic to a client on
login and respawn. Client prediction and rendering therefore use the authoritative server values even when the
client's local file differs. The local configuration is restored automatically on disconnect for later single-player
worlds or another server. `stateSyncInterval` remains server-only because it controls packet frequency.

Client and server must still install the same Prehooked JAR version.
