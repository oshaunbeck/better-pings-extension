package com.leaguepings;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Config choice for what a quick hotkey+click (released inside the wheel's
 * dead zone, without dragging onto a segment) should send.
 */
@Getter
@RequiredArgsConstructor
public enum QuickPing
{
	DANGER(PingType.DANGER),
	PRAY_MELEE(PingType.PRAY_MELEE),
	PRAY_MAGIC(PingType.PRAY_MAGIC),
	PRAY_RANGED(PingType.PRAY_RANGED),
	NONE(null);

	private final PingType pingType;

	@Override
	public String toString()
	{
		return pingType != null ? pingType.getLabel() : "Off (wheel only)";
	}
}
