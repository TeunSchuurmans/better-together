# How AI was used

## The idea

### Where it came from
I got the idea while playing Hypixel SkyBlock. I often skipped a Vanguard corpse because I had no Skeleton Key, while lots of other players were looking for exactly that shaft. So I thought: what if a mod could connect the player who finds a shaft with the players who are looking for it? I searched online (and asked Claude to search too), but no mod like that existed.

### How it works
When I think of a programming project, I start by working out its structure in my head:
1. The mod detects which mineshaft a player is in. I knew this was possible, because other mods already do it.
2. It sends that to a server, which looks for players waiting for that shaft type.
3. The server sends their names back to the finder.
4. The finder clicks to invite them and warps them in.

### Points
I wanted players to have a reason to help each other, so I came up with the points system: inviting others earns points that move you up the queue when you are looking for a shaft yourself. That makes the mod useful for finders too.

### Features
I'm pretty invested in the mining skill myself. So I had a pretty good idea of what features would be useful in this mod. Like the minimum lapis corpse requirement. I know that a lot of users who shaft mine, often only do so when a minimum amount of lapis corpses are present in the mineshaft. Which is why I wanted to add that. automatic pausing, for example during a Dungeons run, was my idea (not built yet). manual pausing with `/bt pause` was something Claude added during development.

### The name
I came up with the name myself. It's based on Better Together, one of the mining events in the Dwarven Mines. It fits, because the mod is about mining and helping each other.

## AI generated images/textures
There is one AI generated texture in the mod (crossed_pickaxes.png), which is a 9x9 icon. The rest of the textures are pulled from the hypixel skyblock resource pack. Without that pack, the mod shows vanilla items, and heads come from Mojang.

## AI generated code

### Up to commit `a23fe39`
Up to commit `a23fe39`, all of the code was written by Claude (Anthropic's AI). I came up with the idea and the rough structure of the code, and made the decisions about how the mod should work. Claude made a branch for each change, wrote the code and tests, and opened a pull request. I reviewed and merged the PRs that touched important parts (login, invites, chat, points), and tested the mod in game. Small low-risk PRs, such as docs, tests and dependency updates, Claude was allowed to merge itself once all checks passed.

I chose to start this way because it began as a personal project, and I wanted to try out coding with AI. When the mod got close to a playtest release, I wanted to publish it on Modrinth. Their rules say AI use must be disclosed, and that a project may not be primarily or entirely AI-generated. I also got some feedback on the overall security and credibility of the mod since it was written with AI. And I realised that if I want people to actually download something they believe is safe, that I should understand the codebase and be on top of its security. That's why I changed how I work from this point on.

### From now on
From now on I write the code myself, because that gives me a better understanding of the codebase and its security. I still use AI to review my code, to explain new technologies, and to help with the wording of texts like this one. I might still let AI write some small, low-risk changes, but that will always be disclosed.

### How to check
- Every commit up to `a23fe39` has a `Co-Authored-By: Claude` line, and those PRs say "Generated with Claude Code" in their description.
- The first change I wrote myself is PR #98 (this file).
- From now on, every PR says whether AI was used: not at all, for review only, or for code.

## Mod backend transparency
The mod talks to a server that keeps the queues, matches finders with waiters, and keeps track of points. It was built the same way as the mod: written by Claude up to now, and I'm taking it over in the same way.

The backend code is not public, because it also contains the server setup and anti-abuse details such as rate limits. Reviewers, such as Modrinth moderators or developers from the SkyBlock modding community, can get read access on request: contact me at contact@better-together-sb-mod.com. I decide on each request individually.

It stores only what it needs: your Minecraft UUID and name, when you first and last logged in, your shaft sign-ups, invite events, points, and the Hypixel server id of found shafts. It never receives your password or Minecraft session token, and doesn't keep IP addresses long-term. Backups are kept for 14 days.