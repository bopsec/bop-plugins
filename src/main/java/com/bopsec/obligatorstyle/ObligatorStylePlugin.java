package com.bopsec.obligatorstyle;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.ParamID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.infobox.Counter;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;

@PluginDescriptor(
	name = "Obligator Style",
	description = "Shows the Obligator's attack speed on its inventory icon or in an equipped infobox",
	tags = {"obligator", "attack style", "attack speed", "inventory"}
)
public class ObligatorStylePlugin extends Plugin
{
	private static final int SWAP_CONFIRMATION_TICKS = 2;

	@Inject
	private Client client;

	@Inject
	private ObligatorStyleConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ObligatorStyleOverlay overlay;

	@Inject
	private ItemManager itemManager;

	@Inject
	private InfoBoxManager infoBoxManager;

	private boolean equipped;
	private int currentAttackSpeed;
	private int styleTick = -1;
	private int selectedSpeed;
	private int swapTick = -1;
	private Counter infobox;

	@Provides
	ObligatorStyleConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(ObligatorStyleConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		removeInfobox();
		resetCombatClicks();
		equipped = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			resetCombatClicks();
			equipped = false;
			removeInfobox();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		ItemContainer equipment = client.getItemContainer(InventoryID.WORN);
		Item weapon = equipment == null ? null : equipment.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		boolean wasEquipped = equipped;
		equipped = weapon != null && isObligator(weapon.getId());
		int tick = client.getTickCount();
		if (!equipped)
		{
			if (wasEquipped && equipment != null)
			{
				recordAttackSpeed(confirmSwap(tick));
			}
			removeInfobox();
			return;
		}

		if (!isSwapPending(tick))
		{
			int weaponCategory = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
			int combatMode = client.getServerVarpValue(VarPlayerID.COM_MODE);
			currentAttackSpeed = resolveAttackSpeed(weaponCategory, combatMode);
			recordAttackSpeed(currentAttackSpeed);
		}

		if (config.showEquippedInfobox() && currentAttackSpeed != 0)
		{
			if (infobox == null)
			{
				infobox = new Counter(itemManager.getImage(ItemID.OBLIGATOR), this, currentAttackSpeed);
				infobox.setTooltip("Obligator style");
				infoBoxManager.addInfoBox(infobox);
			}
			infobox.setCount(currentAttackSpeed);
		}
		else
		{
			removeInfobox();
		}
	}

	@Subscribe(priority = -1)
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!equipped || event.isConsumed() || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		int tick = client.getTickCount();
		MenuAction action = event.getMenuAction();
		if (action == MenuAction.CC_OP || action == MenuAction.CC_OP_LOW_PRIORITY
			|| action == MenuAction.WIDGET_TYPE_1 || action == MenuAction.WIDGET_TYPE_4 || action == MenuAction.WIDGET_TYPE_5)
		{
			int mode = combatModeForWidget(event.getParam1());
			if (mode >= 0)
			{
				int category = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
				int speed = resolveAttackSpeed(category, mode);
				if (speed != 0)
				{
					recordStyleClick(tick, speed);
				}
				return;
			}
		}

		if (isWeaponSwap(event))
		{
			recordSwapClick(tick);
		}
	}

	void recordStyleClick(int tick, int speed)
	{
		if (!isSwapPending(tick))
		{
			styleTick = tick;
			selectedSpeed = speed;
		}
	}

	void recordSwapClick(int tick)
	{
		if (!isSwapPending(tick))
		{
			swapTick = tick;
		}
	}

	boolean isSwapPending(int tick)
	{
		return swapTick >= 0 && tick - swapTick <= SWAP_CONFIRMATION_TICKS;
	}

	int confirmSwap(int tick)
	{
		// Clicks in one server update can span RuneLite's tick counter boundary.
		boolean recentStyle = styleTick >= 0 && swapTick - styleTick <= 1;
		int speed = isSwapPending(tick) && recentStyle ? selectedSpeed : 0;
		resetCombatClicks();
		return speed;
	}

	private void resetCombatClicks()
	{
		styleTick = -1;
		swapTick = -1;
	}

	private boolean isWeaponSwap(MenuOptionClicked event)
	{
		int itemId = event.getItemId();
		if (itemId <= 0)
		{
			return false;
		}

		String option = event.getMenuOption();
		if (isObligator(itemId))
		{
			return "Remove".equals(option);
		}
		if ("Wield".equals(option))
		{
			return true;
		}
		if ("Wear".equals(option) || "Equip".equals(option))
		{
			ItemStats stats = itemManager.getItemStats(itemId);
			ItemEquipmentStats equipment = stats == null ? null : stats.getEquipment();
			return equipment != null && (equipment.getSlot() == EquipmentInventorySlot.WEAPON.getSlotIdx()
				|| equipment.getSlot() == EquipmentInventorySlot.SHIELD.getSlotIdx());
		}
		return false;
	}

	private static int combatModeForWidget(int widgetId)
	{
		switch (widgetId)
		{
			case InterfaceID.CombatInterface._0:
				return 0;
			case InterfaceID.CombatInterface._1:
				return 1;
			case InterfaceID.CombatInterface._2:
				return 2;
			case InterfaceID.CombatInterface._3:
				return 3;
			default:
				return -1;
		}
	}

	private void recordAttackSpeed(int speed)
	{
		if (speed != 0 && speed != config.lastAttackSpeed())
		{
			config.setLastAttackSpeed(speed);
		}
	}

	int getInventoryAttackSpeed()
	{
		return !equipped && client.getGameState() == GameState.LOGGED_IN ? config.lastAttackSpeed() : 0;
	}

	static boolean isObligator(int itemId)
	{
		return itemId == ItemID.OBLIGATOR || itemId == ItemID.OBLIGATOR_UNCHARGED;
	}

	private void removeInfobox()
	{
		if (infobox != null)
		{
			infoBoxManager.removeInfoBox(infobox);
			infobox = null;
		}
	}

	private int resolveAttackSpeed(int weaponCategory, int combatMode)
	{
		int stylesId = client.getEnum(EnumID.WEAPON_STYLES).getIntValue(weaponCategory);
		if (stylesId < 0)
		{
			return 0;
		}

		EnumComposition styles = client.getEnum(stylesId);
		int[] modes = styles.getKeys();
		int[] styleIds = styles.getIntVals();
		if (modes == null || styleIds == null)
		{
			return 0;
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
				if (visibleStyle <= 2)
				{
					return 5;
				}
				return visibleStyle == 3 ? 3 : 0;
			}
		}
		return 0;
	}
}
