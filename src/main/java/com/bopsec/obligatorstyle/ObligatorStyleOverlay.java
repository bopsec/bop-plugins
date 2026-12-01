package com.bopsec.obligatorstyle;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ParamID;
import net.runelite.api.Point;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

class ObligatorStyleOverlay extends Overlay
{
	private static final int INVENTORY_INSET = 4;

	private final Client client;
	private int lastWeaponCategory = -1;
	private int lastCombatMode = -1;
	private String attackSpeed;

	@Inject
	ObligatorStyleOverlay(Client client)
	{
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.MANUAL);
		drawAfterInterface(InterfaceID.INVENTORY);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (client.getGameState() != GameState.LOGGED_IN || !isObligatorEquipped())
		{
			return null;
		}

		Widget inventory = client.getWidget(InterfaceID.Inventory.ITEMS);
		if (inventory == null || inventory.isHidden())
		{
			return null;
		}

		int weaponCategory = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
		int combatMode = client.getVarpValue(VarPlayerID.COM_MODE);
		if (weaponCategory != lastWeaponCategory || combatMode != lastCombatMode)
		{
			attackSpeed = resolveAttackSpeed(weaponCategory, combatMode);
			lastWeaponCategory = weaponCategory;
			lastCombatMode = combatMode;
		}

		if (attackSpeed != null)
		{
			Rectangle bounds = inventory.getBounds();
			int x = bounds.x + bounds.width - INVENTORY_INSET - graphics.getFontMetrics().stringWidth(attackSpeed);
			int y = bounds.y + bounds.height - INVENTORY_INSET;
			OverlayUtil.renderTextLocation(graphics, new Point(x, y), attackSpeed, Color.WHITE);
		}
		return null;
	}

	private boolean isObligatorEquipped()
	{
		ItemContainer equipment = client.getItemContainer(InventoryID.WORN);
		Item weapon = equipment == null ? null : equipment.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		return weapon != null && (weapon.getId() == ItemID.OBLIGATOR || weapon.getId() == ItemID.OBLIGATOR_UNCHARGED);
	}

	private String resolveAttackSpeed(int weaponCategory, int combatMode)
	{
		int stylesId = client.getEnum(EnumID.WEAPON_STYLES).getIntValue(weaponCategory);
		if (stylesId < 0)
		{
			return null;
		}

		EnumComposition styles = client.getEnum(stylesId);
		int[] modes = styles.getKeys();
		int[] styleIds = styles.getIntVals();
		if (modes == null || styleIds == null)
		{
			return null;
		}

		int visibleStyle = 0;
		for (int i = 0; i < modes.length; i++)
		{
			String name = client.getStructComposition(styleIds[i]).getStringValue(ParamID.ATTACK_STYLE_NAME);
			// The combat interface uses "Other" for empty style slots.
			if ("Other".equalsIgnoreCase(name))
			{
				continue;
			}

			visibleStyle++;
			if (modes[i] == combatMode)
			{
				switch (visibleStyle)
				{
					case 1:
					case 2:
						return "5";
					case 3:
						return "3";
					default:
						return null;
				}
			}
		}
		return null;
	}
}
