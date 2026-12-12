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

- **Shaft detection.** Inside a Glacite Mineshaft the mod reads the shaft type from the scoreboard
  and the frozen corpses from the tab list's Frozen Corpses section; it sends nothing.
- `/bettertogether dump` prints what the mod reads (scoreboard lines, detected shaft and corpses)
  to your own chat, so you can report a shaft it gets wrong. It sends nothing to Hypixel.
- **Sign up for shafts.** `/bettertogether` (or the J key, changeable under Controls as "Open
  Better Together") opens a screen with three tabs. **Shafts** lists every shaft under Crystal,
  Gemstone, Ore and Misc (Vanguard and Littlefoot's Den); turn on the ones you want. Gemstone
  shafts take a minimum number of Lapis, Umber and Tungsten corpses: left-click a corpse button to
  raise it and right-click to lower it (at most 4 each and 4 in total, 0 means any). **Settings**
  holds the queue HUD switch and the connection status. **About** shows the mod's version, author
  and license, with buttons to open the GitHub page or report a bug. Save and quit sends your list
  to the Better Together server; Cancel forgets the changes.
  With [Mod Menu](https://modrinth.com/mod/modmenu) installed, clicking Better Together there opens
  the same screen.
- **Queue HUD.** While you wait for shafts, a small panel on the left shows one block per shaft,
  for example `Jade | 2l, 1t`, `Queue: -`, `Status: registered`, in and outside shafts. Turn it off
  in the settings or with `/bt hud off` (`hud on` brings it back). The queue position and statuses
  such as "invite pending" arrive with the queue (milestone M3).
- **Move the HUD with the mouse.** `/bt gui` (or "Move HUD..." in the settings) opens the HUD
  editor: drag the queue HUD where you want it and scroll on it to make it bigger or smaller. Reset
  puts it back; Done or Escape saves. The HUD sticks to the nearest screen corner, so it stays in
  place when you resize the window or change the GUI scale.
- **Messages.** Better Together only writes to your chat when it matters: errors (not saved,
  server offline, update required), back online, and the output of commands you type. Each line
  starts with `[BetterTogether]` with a crossed-pickaxes icon inside the brackets. They are local: nothing is sent to
  the server or to other players.
- **Short command.** `/bt` works everywhere `/bettertogether` does, for example `/bt dump`.
- **Login.** When you join Hypixel, the mod logs you in to the Better Together server with
  Mojang's standard server check. `/bettertogether login` retries by hand and
  `/bettertogether status` shows whether you're connected. If the server is down you see
  "Better Together offline" once and the game keeps working. The server address is built into the mod and
  can't be changed in the settings, so nobody can trick you into sending your login to a fake
  server. There is no public server yet, so for now it is a local test server
  (`http://localhost:8080`). Developers can point a test build elsewhere with the JVM option
  `-Dbettertogether.serverUrl=<url>`.

## Fair play

- **You stay in control.** The mod never sends chat messages or commands for you. Invites are
  shown as a suggestion you click yourself.
- **Your account stays yours.** Login uses Mojang's standard server check, the same one every
  multiplayer server uses: Minecraft's own login code tells Mojang you're joining, and the Better
  Together server asks Mojang to confirm. Your session token only goes from Minecraft to Mojang;
  the mod never stores, logs or sends it anywhere else, and never sees your Microsoft password.
- **Minimal data.** Only your Minecraft UUID and name, your sign-ups and invite events are stored.
- **No unfair advantage.** The mod follows Hypixel's rules on allowed modifications: no automation
  and no packet tricks.

## Credits

- Item model IDs and head textures for the icons come from the
  [NotEnoughUpdates item repository](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO)
  (MIT License, Copyright (c) 2020 Moulberry). The mod only stores these IDs: the pictures come
  from Hypixel's own resource pack while you play there and from Mojang's skin server.

## Requirements

- Minecraft Java Edition 26.3
- [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- Optional: [Mod Menu](https://modrinth.com/mod/modmenu) 21.0.0 or newer, to open the screen from
  the mods list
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
