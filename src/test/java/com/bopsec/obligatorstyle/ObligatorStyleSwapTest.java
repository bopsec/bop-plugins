package com.bopsec.obligatorstyle;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ObligatorStyleSwapTest
{
	private final ObligatorStylePlugin plugin = new ObligatorStylePlugin();

	@Test
	public void retainsStyleSelectedBeforeSwap()
	{
		plugin.recordStyleClick(10, 3);
		plugin.recordSwapClick(10);

		assertEquals(3, plugin.confirmSwap(11));
	}

	@Test
	public void excludesStyleSelectedAfterSwap()
	{
		plugin.recordSwapClick(10);
		plugin.recordStyleClick(10, 3);

		assertEquals(0, plugin.confirmSwap(11));
	}

	@Test
	public void keepsStyleBeforeSwapWhenAnotherStyleIsSelectedAfterIt()
	{
		plugin.recordStyleClick(10, 3);
		plugin.recordSwapClick(11);
		plugin.recordStyleClick(11, 5);

		assertEquals(3, plugin.confirmSwap(12));
	}

	@Test
	public void discardsAnUnconfirmedSwap()
	{
		plugin.recordStyleClick(10, 3);
		plugin.recordSwapClick(10);

		assertFalse(plugin.isSwapPending(13));
		assertEquals(0, plugin.confirmSwap(13));
	}
}
