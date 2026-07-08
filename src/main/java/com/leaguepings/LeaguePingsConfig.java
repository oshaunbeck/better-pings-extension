package com.leaguepings;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(LeaguePingsConfig.GROUP)
public interface LeaguePingsConfig extends Config
{
	String GROUP = "leaguepings";

	@ConfigItem(
		keyName = "pingHotkey",
		name = "Ping hotkey",
		description = "Hold this key and click a tile to open the ping wheel.<br>"
			+ "Drag onto an option and release to send it.",
		position = 1
	)
	default Keybind pingHotkey()
	{
		return Keybind.ALT;
	}

	@ConfigItem(
		keyName = "quickPing",
		name = "Quick-click ping",
		description = "Ping sent when you click without dragging onto a wheel option,<br>"
			+ "like a quick Alt+click in League.",
		position = 2
	)
	default QuickPing quickPing()
	{
		return QuickPing.DANGER;
	}

	@Range(min = 2, max = 15)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "pingDuration",
		name = "Ping duration",
		description = "How long pings stay visible in the scene and on the minimap.",
		position = 3
	)
	default int pingDuration()
	{
		return 6;
	}

	@ConfigItem(
		keyName = "friendJoinOption",
		name = "Friends list \"Join party\"",
		description = "Right-clicking a name in your Friends list offers Join party, which joins that<br>"
			+ "player's name-derived ping party - no passphrase needed. Host yours with ::pingparty.<br>"
			+ "Note: anyone with this plugin who knows the name could join a derived party too.",
		position = 4
	)
	default boolean friendJoinOption()
	{
		return true;
	}

	@ConfigSection(
		name = "Alerts",
		description = "Extra feedback when a ping is sent or received.",
		position = 10
	)
	String alerts = "alerts";

	@ConfigItem(
		section = alerts,
		keyName = "playSounds",
		name = "Ping sounds",
		description = "Play a distinct sound for each ping type.",
		position = 11
	)
	default boolean playSounds()
	{
		return true;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		section = alerts,
		keyName = "soundVolume",
		name = "Sound volume",
		description = "Volume of ping sounds.",
		position = 12
	)
	default int soundVolume()
	{
		return 65;
	}

	@ConfigItem(
		section = alerts,
		keyName = "chatLines",
		name = "Chat messages",
		description = "Show a chat line when a ping is sent or received, e.g. 'Zezima: Danger!'.",
		position = 13
	)
	default boolean chatLines()
	{
		return true;
	}

	@ConfigItem(
		section = alerts,
		keyName = "minimapBlips",
		name = "Minimap blips",
		description = "Show pings on the minimap.<br>"
			+ "Pings out of minimap range are clamped to its edge to show their direction.",
		position = 14
	)
	default boolean minimapBlips()
	{
		return true;
	}

	@Range(max = 2000)
	@Units(Units.MILLISECONDS)
	@ConfigItem(
		section = alerts,
		keyName = "alertCooldown",
		name = "Alert cooldown",
		description = "Minimum time between sound/chat alerts from the same party member.<br>"
			+ "0 alerts on every single ping, League style. Raise it if pings get spammy.",
		position = 15
	)
	default int alertCooldown()
	{
		return 0;
	}

	@ConfigSection(
		name = "Compatibility",
		description = "Interoperability with the standard Party plugin.",
		position = 20,
		closedByDefault = true
	)
	String compatibility = "compatibility";

	@ConfigItem(
		section = compatibility,
		keyName = "vanillaFallback",
		name = "Vanilla fallback ping",
		description = "Also send a standard party tile-ping with every wheel ping, so party members<br>"
			+ "without League Pings still see something. Members who do run League Pings<br>"
			+ "will see both the wheel ping and the vanilla tile flash.",
		position = 21
	)
	default boolean vanillaFallback()
	{
		return false;
	}
}
