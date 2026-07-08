package com.leaguepings;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws active pings in the 3D scene: a colored tile, an expanding burst
 * ring, and a bobbing type icon with the pinger's name. Also prunes expired
 * pings for all overlays.
 */
class PingSceneOverlay extends Overlay
{
	private static final int ICON_SIZE = 24;
	private static final int ICON_HEIGHT_OFFSET = 150; // local units above the ground
	private static final long BURST_MS = 500;
	private static final long FADE_MS = 500;

	private final Client client;
	private final LeaguePingsPlugin plugin;
	private final PingIcons pingIcons;

	@Inject
	PingSceneOverlay(Client client, LeaguePingsPlugin plugin, PingIcons pingIcons)
	{
		this.client = client;
		this.plugin = plugin;
		this.pingIcons = pingIcons;
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		List<ActivePing> pings = plugin.getActivePings();
		long now = System.currentTimeMillis();

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		synchronized (pings)
		{
			Iterator<ActivePing> it = pings.iterator();
			while (it.hasNext())
			{
				ActivePing ping = it.next();
				if (ping.isExpired(now))
				{
					it.remove();
					continue;
				}
				renderPing(g, ping, now);
			}
		}

		return null;
	}

	private void renderPing(Graphics2D g, ActivePing ping, long now)
	{
		if (ping.getPoint().getPlane() != client.getPlane())
		{
			return;
		}

		LocalPoint lp = LocalPoint.fromWorld(client, ping.getPoint());
		if (lp == null)
		{
			return;
		}

		long age = now - ping.getCreatedAt();
		float fade = Math.min(1f, (ping.getExpiresAt() - now) / (float) FADE_MS);
		Color color = ping.getType().getColor();

		Composite oldComposite = g.getComposite();
		g.setComposite(AlphaComposite.SrcOver.derive(fade));

		Polygon poly = Perspective.getCanvasTilePoly(client, lp);
		if (poly != null)
		{
			g.setColor(translucent(color, 50));
			g.fill(poly);
			g.setColor(translucent(color, 210));
			g.setStroke(new BasicStroke(2));
			g.draw(poly);

			if (age < BURST_MS)
			{
				double f = age / (double) BURST_MS;
				Rectangle b = poly.getBounds();
				int w = (int) (b.width * (0.4 + f));
				int h = (int) (b.height * (0.4 + f));
				g.setColor(translucent(color, (int) (190 * (1 - f))));
				g.setStroke(new BasicStroke(3));
				g.draw(new Ellipse2D.Double(b.getCenterX() - w / 2.0, b.getCenterY() - h / 2.0, w, h));
			}
		}

		BufferedImage icon = pingIcons.get(ping.getType(), ICON_SIZE);
		Point iconLoc = Perspective.getCanvasImageLocation(client, lp, icon, ICON_HEIGHT_OFFSET);
		if (iconLoc != null)
		{
			int bob = (int) Math.round(Math.sin(age / 220.0) * 3);
			int ix = iconLoc.getX();
			int iy = iconLoc.getY() + bob;
			g.drawImage(icon, ix, iy, null);

			g.setFont(FontManager.getRunescapeSmallFont());
			FontMetrics fm = g.getFontMetrics();
			String name = ping.getMemberName();
			int tx = ix + ICON_SIZE / 2 - fm.stringWidth(name) / 2;
			int ty = iy + ICON_SIZE + 12;
			g.setColor(Color.BLACK);
			g.drawString(name, tx + 1, ty + 1);
			g.setColor(Color.WHITE);
			g.drawString(name, tx, ty);
		}

		g.setComposite(oldComposite);
	}

	private static Color translucent(Color c, int alpha)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
	}
}
