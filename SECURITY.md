# Security policy

## Supported versions
The mod is still in beta, so I only fix security problems in the latest release. If you're on an older version, please update first.

## Reporting a vulnerability
If you find a security problem, please don't open a public issue. That way it can't be abused before it's fixed.

Report it privately instead:
- Use "Report a vulnerability" in the Security tab of this repo.
- No GitHub account? Email me at security@better-together-sb-mod.com.

Please include what you found, the steps to reproduce it, and which version of the mod you used.

## What happens next
I'll reply within 7 days. I'll confirm the problem, fix it, and release an update. After that I'll publish what happened, and credit you if you want.

## Scope
In scope: this mod and the Better Together server it talks to.

Out of scope: Hypixel, Minecraft itself, and other mods. Please report problems there to their own developers.

Only test with your own accounts. Don't try a problem out on other players, and don't overload the live server.

## Security measures
- The mod never runs other programs and never downloads or loads code.
- The mod never sends chat messages or commands by itself. Invites only run when you click them.
- Your Minecraft session token only goes to Mojang, through Minecraft's own login code. The Better Together server never receives it.
- The server address is fixed in the code, so nobody can trick you into using a fake server.
- All connections use HTTPS, without redirects.
- The jar contains only the mod: no bundled libraries, and no test code (CI checks this).
- Releases are built by GitHub Actions from the public source code.
- The server only stores a hash of login tokens, has rate limits, and keeps no IP addresses long-term.

For what the mod does with your data, see the "Safety and privacy" section in the README.