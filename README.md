# League Style Pings

League of Legends style semantic pings for the RuneLite **Party** system.

Hold **Alt** (configurable) and **click a tile** to open a radial ping wheel. Drag onto an
option and release to send it to your party:

| Ping | Meaning | Color |
|---|---|---|
| Danger (top) | Get out / mechanics incoming | Yellow |
| Pray melee (right) | You should pray melee | Red |
| Pray magic (bottom) | You should pray magic | Blue |
| Pray ranged (left) | You should pray ranged | Green |

A quick click without dragging sends your configured **quick-click ping** (Danger by
default), just like a plain Alt+click in League. The prayer calls show the real
prayer-book icons (Protect from Melee/Missiles/Magic, loaded from the game's sprite
cache at runtime), use combat-triangle colors, and have distinct pitch registers
(melee low, ranged mid, magic high) so they're easy to tell apart without looking.

Every ping shows for all party members running this plugin:

- **In the scene** - colored tile, burst ring, and a bobbing type icon with the pinger's name
- **On the minimap** - a colored blip; far-away pings clamp to the minimap edge to show direction
- **In chat** - a colored line like `[Ping] Zezima: Pray magic!`
- **As sound** - a short distinct chime per ping type

Chat lines, minimap blips, and sounds (plus volume) can each be toggled off in the
plugin config.

## Parties without passphrases

No more copy-pasting passphrases:

1. The host types `::pingparty` - this hosts a party derived from their name.
2. Everyone else right-clicks the host's name in their **Friends list** and picks
   **Join party**. That's it.
3. `::pingparty <name>` also joins someone's party by name, for anyone not on your list.

Derived passphrases are computed from the host's name, so anyone running this plugin
who knows the name could join that party too. For a fully private group, create a normal
party with a passphrase in the Party panel instead - pings work identically either way.
The Friends list option can be turned off in the config.

## Requirements & notes

- You need to be in a **party** (the built-in Party plugin's side panel) for pings to reach
  other players. Everyone who should *see* the pings needs this plugin installed too.
- Members without League Pings simply see nothing - or enable **Vanilla fallback ping**
  in the config to also send a standard party tile-ping with every wheel ping.
- The built-in Party plugin's own "Ping hotkey" is unset by default. If you bind it to the
  same key as League Pings, the wheel takes over (this plugin consumes the click first).
- Pings work outside parties too (shown only to you), which is handy for trying out the wheel.

## Development

Requires JDK 11+ (JDK 21 works).

```
./gradlew build      # compile + package
./gradlew run        # launch a RuneLite dev client with the plugin loaded
```

If you use a Jagex account, follow the
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) guide
once so the dev client can log in: run "RuneLite (configure)" from the Start menu, add
`--insecure-write-credentials` to *Client arguments*, save, then launch RuneLite once via
the Jagex launcher. After that, `./gradlew run` logs straight into your account - no
password needed at any point.

Note: dropping the jar into `.runelite/sideloaded-plugins` does **not** work for plugins
that subscribe to events (the sideload classloader can't create event subscriptions on
modern JVMs) - use `./gradlew run` for development and the Plugin Hub for the production
client.

To test party features solo, join a party (any passphrase) - your own pings render locally,
and a second client/account in the same party will receive them.

## License

BSD 2-Clause. See [LICENSE](LICENSE).
