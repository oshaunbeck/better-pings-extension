package com.leaguepings;

import lombok.Getter;
import net.runelite.api.coords.WorldPoint;

/**
 * A ping currently being displayed.
 */
@Getter
class ActivePing
{
	private final PingType type;
	private final WorldPoint point;
	private final String memberName;
	private final boolean self;
	private long createdAt;
	private long expiresAt;

	ActivePing(PingType type, WorldPoint point, String memberName, boolean self, long createdAt, long expiresAt)
	{
		this.type = type;
		this.point = point;
		this.memberName = memberName;
		this.self = self;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
	}

	void refresh(long now, long expiresAt)
	{
		this.createdAt = now; // restart the burst animation
		this.expiresAt = expiresAt;
	}

	boolean isExpired(long now)
	{
		return now >= expiresAt;
	}
}
