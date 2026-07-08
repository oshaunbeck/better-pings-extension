package com.leaguepings;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The semantic ping types. Enum order is the wheel order, starting at the
 * top segment and going clockwise: Danger up, melee right, magic down,
 * ranged left. Danger is warning-yellow; the prayers use combat-triangle
 * colors (melee red, ranged green, magic blue).
 */
@Getter
@RequiredArgsConstructor
public enum PingType
{
	DANGER("Danger", "Danger!", new Color(0xFD, 0xD8, 0x35)),
	PRAY_MELEE("Pray melee", "Pray melee!", new Color(0xE5, 0x39, 0x35)),
	PRAY_MAGIC("Pray magic", "Pray magic!", new Color(0x1E, 0x88, 0xE5)),
	PRAY_RANGED("Pray ranged", "Pray ranged!", new Color(0x43, 0xA0, 0x47));

	private final String label;
	private final String chatText;
	private final Color color;
}
