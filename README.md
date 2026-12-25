# Controlling Context

A client-side Mixin addon for [Controlling](https://github.com/Jaredlll08/Controlling) that makes the key
binds screen tell you **when** a conflict actually matters. A fun side project, built because the red
"conflict" marker in Controlling only compares key codes and says nothing about *which action fires when*.

> Unofficial. Not affiliated with Controlling or its author. The addon contains no Controlling code; it
> only targets Controlling's classes by name and does nothing when they are absent.

| Before | After |
|---|---|
| ![before](docs/img/02-before-jei-false-conflict.png) | ![after](docs/img/03-after-harmless.png) |

*Strafe Left [A] was red because of a JEI bookmark bind that can only fire while hovering a JEI list. The
addon recognises that the two can never be active together.*

## Features

- **Context in every tooltip.** Hover a key button: its conflict context, the binds it really clashes with
  (red, each with its context) and binds on the same key that can never fire together (grey).
- **Fewer false conflicts.** Binds whose contexts cannot be active at the same time (in game vs. in a
  screen) are no longer marked red and no longer listed by *Show Conflicts*.
- **Group by context.** Filter on a key (`key:"A"`, or the *Key* search type on old Controlling) and the
  list is split into groups: In game / In a screen / custom contexts / Anytime.

![grouped](docs/img/04-grouped-by-context.png)
![tooltip](docs/img/05-tooltip-three-sections.png)

## Supported targets

One jar cannot cover every Minecraft version (class names, rendering API and mappings change), so there is
one build per target and a Prism launcher hook that installs the matching one.

| Target | Minecraft range in the index | Tested in game with |
|---|---|---|
| Forge 1.20.1 (repo root) | 1.20.1 | Controlling 12.0.2 |
| NeoForge `targets/neoforge-1.21.1` | 1.21 – 1.21.1 | Controlling 19.0.5 (1.21.1) |
| NeoForge `targets/neoforge-26.1.2` | 26.1 – 26.1.2 | Controlling 26.1.2.7 |
| Forge `targets/forge-1.19.2` | 1.19 – 1.19.2 | Controlling 10.0 (1.19.2) |
| Forge `targets/forge-1.18.2` | 1.18 – 1.18.2 | Controlling 9.0 (1.18.2) |

- **Fabric / Quilt:** nothing to add, those loaders have no key conflict contexts.
- **Everything else** (Forge 1.20.2 – 1.20.6, 1.19.3/4, 1.17 and older, NeoForge 1.20.x and 1.21.2+, ...)
  has no build yet. Add one by copying the nearest `targets/` folder (see below).
- A different Controlling version on the same Minecraft version should work, because row fields are read
  by *type* and every injection is optional (`require = 0`), but only the versions above were tested.

### Differences between the eras

- Minecraft 1.20+: Controlling computes the conflict in `refreshEntry()` and renders with `GuiGraphics`.
  The addon injects after that method.
- Minecraft 1.18 / 1.19: the conflict is computed while rendering the row and the tooltip comes from
  `renderDecorations`. The addon redirects the `KeyMapping.same()` call and replaces the tooltip. Old
  Controlling has no `key:` query syntax; grouping triggers with the *Key* search type. *Show Conflicts*
  is not adjusted there.
- 26.1 renders through `GuiGraphicsExtractor` and returns an unmodifiable child list, so the group rows
  are added through Controlling's own `clearEntries`/`addEntryInternal`.

## How a conflict is decided

Each bind has a Forge/NeoForge `IKeyConflictContext`. The addon maps it to a domain: `GAME` (vanilla
`IN_GAME`, or a custom context whose name says so), `GUI` (vanilla `GUI`, names containing GUI / SCREEN /
MENU / WINDOW) or `ANY` (`UNIVERSAL`, unknown). Two binds on the same key are a **real clash** when
Forge says they conflict and their domains are not strictly `GAME` vs. `GUI`. Otherwise they are listed as
harmless. Unknown custom contexts can be classified by hand with `contextDomains` in the config.

What it **cannot** know: conditions inside a mod's handler ("only with the Mekasuit equipped", "only with
an item in hand"). Such binds still show as conflicts.

## Install

Manual: build the target (below) and put `ctrlcontext-<version>.jar` into the instance's `mods/` folder.
The mod is client-side only and optional-depends on Controlling.

### Prism Launcher pre-launch hook (automatic)

`hook/prism-install-ctrlcontext.py` runs before an instance starts. It finds Controlling in `mods/` (by
file name, or by its classes if the jar was renamed), reads Minecraft version and loader from
`mmc-pack.json`, picks the build whose range fits from `~/.local/share/controlling-context/index.json`
and copies it to `mods/ctrlcontext-addon.jar`. It never deletes anything and always exits 0, so it can
not block a launch. Messages go to `~/.local/share/controlling-context/hook.log`
(`no addon build for mc X / loader`, `installed ... (UNTESTED on this exact version)`).

```sh
# after building a target:
hook/install-to-store.sh              # repo root (Forge 1.20.1)
hook/install-to-store.sh targets/neoforge-1.21.1
```

Then in Prism: *Settings → Minecraft → Custom Commands → Pre-launch command*, set the **absolute** path, e.g.
`/home/<you>/.local/share/controlling-context/prism-install-ctrlcontext.py`. Prism does not expand `~`:
with `~` the launch fails with `execve: No such file or directory` / `Pre-Launch command failed`.

## Build

Each target is a standalone Gradle project (Forge 1.18/1.19: ForgeGradle 5 + Gradle 7.6, Forge 1.20.1:
ForgeGradle 6, NeoForge: ModDevGradle, 26.1 needs Java 25 and Gradle 9). The first build downloads
Minecraft and takes several minutes.

```sh
cd targets/neoforge-1.21.1 && ./gradlew build     # build/libs/ctrlcontext-0.1.0.jar
```

### Adding a target

1. Copy the closest folder in `targets/` and edit `gradle.properties` (Minecraft / loader versions) and
   `target.json` (`id`, `loader`, `mc_min`, `mc_max`, `tested`).
2. Fix compile errors. Typical causes: a moved package (`screens.controls` became
   `screens.options.controls`), `Component` factories, the rendering API, config API names.
3. Find the real method names in the shipped Controlling jar (`javap -p -c`), because methods that
   override vanilla ones carry SRG names (`m_xxxxx_`) on Forge before 1.20.2.
4. `./gradlew build`, then `hook/install-to-store.sh targets/<your-target>` and test in game.

## Configuration

`config/ctrlcontext-client.toml` in the instance (created on first start).

| Option | Default | Meaning |
|---|---|---|
| `groupOnKeyFilter` | `true` | group the list by context when searching by key |
| `showContextInTooltip` | `true` | show the context of the bind and of binds it clashes with |
| `showHarmless` | `true` | list same-key binds that can never fire together (grey) |
| `maxTooltipLines` | `8` | lines per tooltip section before "+N more" (1 – 64) |
| `hideHarmlessConflicts` | `true` | no red marker and no *Show Conflicts* entry for harmless ones |
| `contextDomains` | `[]` | e.g. `"JeiForgeKeyConflictContexts.JEI_GUI_HOVER=GUI"` |

## Side note: Prism, Forge and zlib-ng

While testing on Arch/CachyOS, first launches of Forge 1.18.2 / 1.19.2 in Prism failed with
`Processor failed, invalid outputs`. Prism's downloaded Mojang JREs link the system `libz`, and with
`zlib-ng-compat` the Forge installer's `slim.jar`/`extra.jar` are compressed to different bytes, so their
SHA-1 no longer matches. A system OpenJDK (zlib bundled) produces the expected hashes.
`hook/prism-set-java.py` points Forge/NeoForge instances at the system Java; run it with Prism closed
(Prism rewrites `instance.cfg` while running). It is tied to the Arch layout (`/usr/lib/jvm/java-N-openjdk`).

## Project layout

```
src/                     Forge 1.20.1 sources (repo root is that target)
targets/<name>/          other targets, same package layout, own Gradle project
hook/                    Prism hook, store installer, Java switch script
docs/overview.cs.html    longer overview (Czech) with screenshots
```

Key classes: `mixin/ControllingKeyEntryMixin` (tooltip / false-conflict suppression),
`mixin/ControllingScreenMixin` (grouping, *Show Conflicts*), `client/ContextInfo` (context ids, domains,
relation of two binds), `client/GroupingHelper`, `client/EntryAccess` (reads Controlling's row fields by type).

## License

MIT, see [LICENSE](LICENSE).
