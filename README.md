# Better Together

A Fabric mod for Hypixel SkyBlock that helps you find people for Glacite Mineshafts.

> The mod is in beta and I'm running a playtest. It's not on Modrinth yet; I plan to put it there later. For now you can download it from the [releases page](https://github.com/TeunSchuurmans/better-together/releases). Found a bug or have feedback? Open an [issue](https://github.com/TeunSchuurmans/better-together/issues) or email me at contact@better-together-sb-mod.com.

I built this with a lot of help from AI. How exactly, and how I work on it now, is in [AI.md](AI.md).

## What it does

- **Sign up for shafts.** Press `J` (or type `/bt`) to open the screen. Pick the shafts you want: crystal, gemstone, ore, Vanguard or Littlefoot's Den. For gemstone shafts you can set a minimum number of Lapis corpses. You can be in up to 3 queues at once.
- **Queue HUD.** A small panel shows your place in each queue, inside and outside shafts. Move it and resize it with `/bt gui`, or turn it off with `/bt hud off`.
- **Invites.** When you find a shaft someone is waiting for, you get a line in chat with an [Invite] button per player. You click it yourself; the mod never invites anyone on its own.
- **Points.** You get a point for every player who joins your party through the mod. Points help you get invited faster yourself (1 point counts as 10 minutes of waiting). You can turn "Use points" off per queue.
- **Pause.** `/bt pause` pauses all your queues, for example when you're doing something else. Your waiting time is kept.
- **Something wrong?** `/bt dump` shows what the mod reads from the scoreboard and tab list, so you can report a shaft it gets wrong.

## Safety and privacy

I know a mod made with AI that talks to a server sounds risky, so here's exactly what it does:

- It never sends chat messages or commands for you. Every invite is a button you click.
- Login works the same as joining any multiplayer server: Minecraft tells Mojang you're joining, and my server asks Mojang to confirm. Your session token only goes to Mojang. My server never sees it, and the mod never sees your password.
- The mod only reads the commands you type to notice a `/p invite <name>`. Nothing else is kept or sent.
- The server only stores your Minecraft name and UUID, when you logged in, your sign-ups, invite events, points and found shafts. No IP addresses long-term.
- The server address is built into the mod, so nobody can trick you into using a fake one.
- It's designed to follow Hypixel's rules on allowed modifications: no automation, no packet tricks. As with any mod, use it at your own risk.

Found a security problem? Please read [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.3, and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the latest `.jar` from the [releases page](https://github.com/TeunSchuurmans/better-together/releases).
3. Put it in your `mods` folder.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional, to open the settings from the mods list.

## Building from source

If you'd rather build it yourself, you need JDK 25:

    ./gradlew build    # the jar ends up in build/libs/

## Credits

- Item IDs and head textures for the icons come from the [NotEnoughUpdates item repository](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) (MIT, Copyright (c) 2020 Moulberry). The mod only stores the IDs; the images come from Hypixel's resource pack and Mojang's skin server.
- The crossed-pickaxes icon in the chat messages was made with AI.

## License

[MIT](LICENSE). Better Together is not affiliated with Hypixel, Mojang or Microsoft.