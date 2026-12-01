package com.bopsec.obligatorstyle;

import javax.inject.Inject;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Obligator Style",
	description = "Shows the equipped Obligator's attack speed in the inventory",
	tags = {"obligator", "attack style", "attack speed", "inventory"}
)
public class ObligatorStylePlugin extends Plugin
{
	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ObligatorStyleOverlay overlay;

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
	}
}
