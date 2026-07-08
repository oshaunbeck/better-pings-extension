package com.leaguepings;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class LeaguePingsPluginTest
{
	public static void main(String[] args) throws Exception
	{
		// RuneLite's dev entry point requires assertions; enable them here so the
		// standalone jar also works from a plain double-click (no -ea flag)
		LeaguePingsPluginTest.class.getClassLoader().setDefaultAssertionStatus(true);
		ExternalPluginManager.loadBuiltin(LeaguePingsPlugin.class);
		RuneLite.main(args);
	}
}
