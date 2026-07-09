package com.leaguepings;

import com.google.common.base.Strings;
import com.google.inject.Provides;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Tile;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.FocusChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.party.WSClient;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.party.messages.TilePing;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

@Slf4j
@PluginDescriptor(
	name = "Better Pings",
	description = "League of Legends style ping wheel for parties - hold Alt and click a tile to call "
		+ "Danger, Pray melee, Pray magic or Pray ranged",
	tags = {"party", "ping", "pings", "wheel", "pvm", "raids", "prayer", "communication", "lol"}
)
public class LeaguePingsPlugin extends Plugin
{
	static final int WHEEL_RADIUS = 88;
	static final int WHEEL_DEAD_ZONE = 30;

	// guards against a single gesture ever double-firing; not a spam limiter
	private static final long SEND_COOLDOWN_MS = 150;
	private static final int MAX_ACTIVE_PINGS = 32;
	private static final String UNKNOWN_MEMBER_NAME = "<unknown>";

	@Inject
	private Client client;

	@Inject
	private PartyService party;

	@Inject
	private WSClient wsClient;

	@Inject
	private KeyManager keyManager;

	@Inject
	private MouseManager mouseManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Inject
	private LeaguePingsConfig config;

	@Inject
	private PingSounds pingSounds;

	@Inject
	private PingWheelOverlay wheelOverlay;

	@Inject
	private PingSceneOverlay sceneOverlay;

	@Inject
	private PingMinimapOverlay minimapOverlay;

	@Getter
	private final List<ActivePing> activePings = Collections.synchronizedList(new ArrayList<>());

	/**
	 * The open ping wheel, or null when closed. Written on the AWT thread,
	 * read on the client thread by the overlay.
	 */
	@Getter
	private volatile WheelSession wheelSession;

	private volatile boolean hotkeyDown;
	private boolean consumeNextClick;
	private long lastSendAt;
	private final Map<String, Long> lastAlertAt = new HashMap<>();

	private final HotkeyListener hotkeyListener = new HotkeyListener(() -> config.pingHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			hotkeyDown = true;

			if (config.hotkeyOnlyWheel() && wheelSession == null && client.getGameState() == GameState.LOGGED_IN)
			{
				Tile tile = client.getSelectedSceneTile();
				net.runelite.api.Point mouse = client.getMouseCanvasPosition();
				if (tile != null && mouse != null && mouse.getX() != -1)
				{
					wheelSession = new WheelSession(new Point(mouse.getX(), mouse.getY()), tile.getWorldLocation(), true);
				}
			}
		}

		@Override
		public void hotkeyReleased()
		{
			hotkeyDown = false;

			WheelSession session = wheelSession;
			if (session != null && session.keyOnly)
			{
				wheelSession = null;

				PingType selected = hoveredType(session.center, session.getDrag());
				if (selected == null)
				{
					selected = config.quickPing().getPingType();
				}
				if (selected != null)
				{
					sendPing(selected, session.target);
				}
			}
		}

		@Override
		public void focusLost()
		{
			// alt-tab and the like: close the wheel without pinging, before
			// super's focusLost invokes hotkeyReleased
			WheelSession session = wheelSession;
			if (session != null && session.keyOnly)
			{
				wheelSession = null;
			}
			super.focusLost();
		}
	};

	private final MouseAdapter mouseAdapter = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent e)
		{
			if (e.isConsumed())
			{
				return e;
			}

			consumeNextClick = false;

			WheelSession session = wheelSession;
			if (session != null)
			{
				if (session.keyOnly)
				{
					// keyboard-opened wheel: clicks pass through untouched so
					// pinging never blocks movement
					return e;
				}
				// a second button while the wheel is open cancels it
				if (!SwingUtilities.isLeftMouseButton(e))
				{
					wheelSession = null;
				}
				consumeNextClick = true;
				e.consume();
				return e;
			}

			if (hotkeyDown && !config.hotkeyOnlyWheel()
				&& SwingUtilities.isLeftMouseButton(e) && client.getGameState() == GameState.LOGGED_IN)
			{
				Tile tile = client.getSelectedSceneTile();
				if (tile != null)
				{
					wheelSession = new WheelSession(e.getPoint(), tile.getWorldLocation(), false);
					consumeNextClick = true;
					e.consume();
				}
			}

			return e;
		}

		@Override
		public MouseEvent mouseDragged(MouseEvent e)
		{
			WheelSession session = wheelSession;
			if (session != null)
			{
				session.setDrag(e.getPoint());
				if (!session.keyOnly)
				{
					e.consume();
				}
			}
			return e;
		}

		@Override
		public MouseEvent mouseMoved(MouseEvent e)
		{
			WheelSession session = wheelSession;
			if (session != null)
			{
				session.setDrag(e.getPoint());
			}
			return e;
		}

		@Override
		public MouseEvent mouseReleased(MouseEvent e)
		{
			WheelSession session = wheelSession;
			if (session != null && !session.keyOnly && SwingUtilities.isLeftMouseButton(e))
			{
				wheelSession = null;

				PingType selected = hoveredType(session.center, session.getDrag());
				if (selected == null)
				{
					selected = config.quickPing().getPingType();
				}
				if (selected != null)
				{
					sendPing(selected, session.target);
				}
				e.consume();
			}
			return e;
		}

		@Override
		public MouseEvent mouseClicked(MouseEvent e)
		{
			// swallow the click event paired with a press/release we consumed
			if (consumeNextClick)
			{
				consumeNextClick = false;
				e.consume();
			}
			return e;
		}
	};

	@Provides
	LeaguePingsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(LeaguePingsConfig.class);
	}

	@Override
	protected void startUp()
	{
		wsClient.registerMessage(LeaguePing.class);
		overlayManager.add(sceneOverlay);
		overlayManager.add(minimapOverlay);
		overlayManager.add(wheelOverlay);
		keyManager.registerKeyListener(hotkeyListener);
		mouseManager.registerMouseListener(mouseAdapter);
	}

	@Override
	protected void shutDown()
	{
		wsClient.unregisterMessage(LeaguePing.class);
		overlayManager.remove(sceneOverlay);
		overlayManager.remove(minimapOverlay);
		overlayManager.remove(wheelOverlay);
		keyManager.unregisterKeyListener(hotkeyListener);
		mouseManager.unregisterMouseListener(mouseAdapter);
		wheelSession = null;
		hotkeyDown = false;
		activePings.clear();
		synchronized (lastAlertAt)
		{
			lastAlertAt.clear();
		}
	}

	@Subscribe
	public void onFocusChanged(FocusChanged event)
	{
		if (!event.isFocused())
		{
			hotkeyDown = false;
			wheelSession = null;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			wheelSession = null;
			activePings.clear();
		}
	}

	@Subscribe
	public void onLeaguePing(LeaguePing ping)
	{
		if (ping.getPingType() == null || ping.getPoint() == null)
		{
			// message from a newer plugin version with an unknown ping type
			return;
		}

		PartyMember local = party.getLocalMember();
		if (local != null && ping.getMemberId() == local.getMemberId())
		{
			// our own ping echoed back; it was already shown on send
			return;
		}

		PartyMember member = party.getMemberById(ping.getMemberId());
		String name = member != null && !Strings.isNullOrEmpty(member.getDisplayName())
			&& !UNKNOWN_MEMBER_NAME.equals(member.getDisplayName())
			? member.getDisplayName()
			: "Party member";

		addPing(ping.getPingType(), ping.getPoint(), name, false);
	}

	private void sendPing(PingType type, WorldPoint point)
	{
		long now = System.currentTimeMillis();
		if (now - lastSendAt < SEND_COOLDOWN_MS)
		{
			return;
		}
		lastSendAt = now;

		// show it locally right away; the party echo of this message is skipped
		addPing(type, point, localName(), true);

		if (party.isInParty())
		{
			party.send(new LeaguePing(type, point));
			if (config.vanillaFallback())
			{
				party.send(new TilePing(point));
			}
		}
	}

	private String localName()
	{
		PartyMember local = party.getLocalMember();
		if (local != null && !Strings.isNullOrEmpty(local.getDisplayName())
			&& !UNKNOWN_MEMBER_NAME.equals(local.getDisplayName()))
		{
			return local.getDisplayName();
		}

		Player player = client.getLocalPlayer();
		return player != null && player.getName() != null ? player.getName() : "You";
	}

	private void addPing(PingType type, WorldPoint point, String memberName, boolean self)
	{
		long now = System.currentTimeMillis();
		long expiresAt = now + config.pingDuration() * 1000L;

		boolean refreshed = false;
		synchronized (activePings)
		{
			for (ActivePing existing : activePings)
			{
				if (existing.getType() == type && existing.getPoint().equals(point)
					&& existing.getMemberName().equals(memberName))
				{
					// same ping again: re-pulse it instead of stacking another copy
					existing.refresh(now, expiresAt);
					refreshed = true;
					break;
				}
			}

			if (!refreshed)
			{
				while (activePings.size() >= MAX_ACTIVE_PINGS)
				{
					activePings.remove(0);
				}
				activePings.add(new ActivePing(type, point, memberName, self, now, expiresAt));
			}
		}

		alert(type, memberName);
	}

	private void alert(PingType type, String memberName)
	{
		int cooldownMs = config.alertCooldown();
		if (cooldownMs > 0)
		{
			long now = System.currentTimeMillis();
			synchronized (lastAlertAt)
			{
				Long last = lastAlertAt.get(memberName);
				if (last != null && now - last < cooldownMs)
				{
					return;
				}
				lastAlertAt.put(memberName, now);
			}
		}

		if (config.chatLines())
		{
			chatMessageManager.queue(QueuedMessage.builder()
				.type(ChatMessageType.GAMEMESSAGE)
				.runeLiteFormattedMessage(new ChatMessageBuilder()
					.append(type.getColor(), "[Ping] ")
					.append(memberName)
					.append(": ")
					.append(type.getColor(), type.getChatText())
					.build())
				.build());
		}

		if (config.playSounds())
		{
			pingSounds.play(type, config.soundVolume());
		}
	}

	/**
	 * Maps a drag position to a wheel segment; null inside the dead zone.
	 * Segment 0 is centered on top, continuing clockwise in enum order; the
	 * wheel divides evenly among however many ping types exist.
	 */
	static PingType hoveredType(Point center, Point drag)
	{
		int dx = drag.x - center.x;
		int dy = drag.y - center.y;
		if (dx * dx + dy * dy < WHEEL_DEAD_ZONE * WHEEL_DEAD_ZONE)
		{
			return null;
		}

		PingType[] types = PingType.values();
		double segment = 360.0 / types.length;
		double angle = Math.toDegrees(Math.atan2(dy, dx)); // 0 = east, clockwise positive
		int index = (int) Math.floor((((angle + 90 + segment / 2) % 360) + 360) % 360 / segment);
		return types[index];
	}

	static class WheelSession
	{
		final Point center;
		final WorldPoint target;
		final boolean keyOnly; // opened by the hotkey alone (vs hotkey+click)
		private volatile Point drag;

		WheelSession(Point center, WorldPoint target, boolean keyOnly)
		{
			this.center = center;
			this.target = target;
			this.keyOnly = keyOnly;
			this.drag = center;
		}

		Point getDrag()
		{
			return drag;
		}

		void setDrag(Point drag)
		{
			this.drag = drag;
		}
	}
}
