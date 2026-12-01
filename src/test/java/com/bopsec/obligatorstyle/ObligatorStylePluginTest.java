package com.bopsec.obligatorstyle;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class ObligatorStylePluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(ObligatorStylePlugin.class);
		RuneLite.main(args);
	}
}
