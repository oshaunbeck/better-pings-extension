package com.leaguepings;

import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.party.messages.PartyMemberMessage;

/**
 * Party message carrying a semantic ping. Only party members who also run
 * this plugin will understand it; other clients silently ignore it.
 */
@Value
@EqualsAndHashCode(callSuper = true)
public class LeaguePing extends PartyMemberMessage
{
	// type deserializes to null on clients that don't know a (future) enum value
	private final PingType type;
	private final WorldPoint point;
}
