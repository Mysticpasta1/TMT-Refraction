package com.teamwizardry.refraction.api.book;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class PageTextModular implements ITextModularCallback {

	private static final List<ITextModularParser> parsers = new ArrayList<>();

	public static void registerParser(ITextModularParser parser) {
		parsers.add(parser);
	}

	public PageTextModular(JsonObject jsonElement) {
	}

	@Override
	public String addCustomComponent(String component) {
		return "";
	}
}
