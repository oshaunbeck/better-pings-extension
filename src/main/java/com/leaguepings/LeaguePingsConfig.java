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
		keyName = "hotkeyOnlyWheel",
		name = "Hotkey-only wheel",
		description = "Open the wheel by just holding the hotkey - no clicking. Aim by moving the mouse<br>"
			+ "and release the key to ping the tile you hovered when it opened. Mouse clicks pass<br>"
			+ "through to the game, so pinging never interferes with movement.",
		position = 2
	)
	default boolean hotkeyOnlyWheel()
	{
		return false;
	}

	@ConfigItem(
		keyName = "quickPing",
		name = "Quick ping",
		description = "Ping sent without choosing a wheel option: a quick hotkey+click,<br>"
			+ "or a quick hotkey tap in hotkey-only mode.",
		position = 3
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
		position = 4
	)
	default int pingDuration()
	{
		return 6;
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
