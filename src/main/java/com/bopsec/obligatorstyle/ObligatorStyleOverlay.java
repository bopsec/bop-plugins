package com.bopsec.obligatorstyle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Point;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

class ObligatorStyleOverlay extends WidgetItemOverlay
{
	private final ObligatorStylePlugin plugin;
	private final ObligatorStyleConfig config;

	@Inject
	ObligatorStyleOverlay(ObligatorStylePlugin plugin, ObligatorStyleConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		showOnInterfaces(InterfaceID.INVENTORY);
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem item)
	{
		if (!ObligatorStylePlugin.isObligator(itemId) || !config.showInventoryOverlay())
		{
			return;
		}

		int speed = plugin.getInventoryAttackSpeed();
		if (speed == 0)
		{
			return;
		}

		String text = Integer.toString(speed);
		Rectangle bounds = item.getCanvasBounds();
		int x = bounds.x + bounds.width - graphics.getFontMetrics().stringWidth(text) - 2;
		int y = bounds.y + bounds.height - 2;
		OverlayUtil.renderTextLocation(graphics, new Point(x, y), text, Color.WHITE);
	}
}
