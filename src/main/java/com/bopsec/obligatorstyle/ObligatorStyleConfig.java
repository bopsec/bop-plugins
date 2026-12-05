package com.bopsec.obligatorstyle;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("obligatorStyle")
public interface ObligatorStyleConfig extends Config
{
	@ConfigItem(
		keyName = "showInventoryOverlay",
		name = "Inventory overlay",
		description = "Show the last observed attack speed on the unequipped Obligator",
		position = 0
	)
	default boolean showInventoryOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showEquippedInfobox",
		name = "Equipped infobox",
		description = "Show the current attack speed in an infobox while the Obligator is equipped",
		position = 1
	)
	default boolean showEquippedInfobox()
	{
		return false;
	}

	@ConfigItem(keyName = "lastAttackSpeed", name = "Last attack speed", description = "Cached Obligator attack speed", hidden = true)
	default int lastAttackSpeed()
	{
		return 0;
	}

	@ConfigItem(keyName = "lastAttackSpeed", name = "Last attack speed", description = "Cached Obligator attack speed", hidden = true)
	void setLastAttackSpeed(int speed);
}
