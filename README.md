# Better Together

A Fabric mod for Hypixel SkyBlock that helps you find Glacite Mineshaft partners.

> **Status: in development.** There is no release yet. This page describes what the mod is for and
> how it will work.

## What it does

Glacite Mineshafts come in different types, and the one you want is rarely the one you find.
Better Together connects players who want a shaft with players who find one:

1. You sign up for the mineshaft types you want.
2. When another player with the mod finds one of those types, the mod suggests inviting up to three
   signed-up players.
3. Players who invite others earn priority to be invited themselves.

## What works today

- **Shaft detection.** Inside a Glacite Mineshaft, a small line on the left of the screen shows the
  shaft type and its category, for example `Onyx 1 · gem/ore`, plus the frozen corpses seen so
  far, for example `Corpses: Lapis 2 · Tungsten 1`. The mod reads this from the scoreboard and the
  corpses' armour; it sends nothing.
- `/bettertogether hud off` and `/bettertogether hud on` hide or show that line, and
  `/bettertogether hud move <x> <y>` moves it (GUI pixels from the top-left corner). The settings
  are saved in `config/bettertogether.json`.
- Corpses are counted once the game has loaded them, which only happens near the player, so the
  count grows as you walk through the shaft.
- `/bettertogether dump` prints what the mod reads (scoreboard lines, detected shaft, nearby corpse
  helmets) to your own chat, so you can report a shaft it gets wrong. It sends nothing to Hypixel.

## Fair play

- **You stay in control.** The mod never sends chat messages or commands for you. Invites are
  shown as a suggestion you click yourself.
- **Your account stays yours.** Login uses Mojang's standard server check. The mod never reads,
  sends or stores your session token or Microsoft password.
- **Minimal data.** Only your Minecraft UUID and name, your sign-ups and invite events are stored.
- **No unfair advantage.** The mod follows Hypixel's rules on allowed modifications: no automation
  and no packet tricks.

## Requirements

- Minecraft Java Edition 26.3
- [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- Java 25 (bundled with the official Minecraft launcher)

## Installing

Once a release is out, download the `.jar` from the
[releases page](https://github.com/TeunSchuurmans/better-together/releases) (or Modrinth) and put
it in your `.minecraft/mods` folder together with Fabric API.

## Building from source

You need JDK 25.

```sh
./gradlew build          # compile, run tests and lint; the jar ends up in build/libs/
./gradlew test           # tests only
./gradlew spotlessApply  # fix formatting
```

## License

[MIT](LICENSE). Better Together is not affiliated with Hypixel, Mojang or Microsoft.
