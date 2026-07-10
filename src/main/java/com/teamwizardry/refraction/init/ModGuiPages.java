package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.book.PageTextModular;
import com.teamwizardry.refraction.client.gui.tablet.TextModularConfigParser;
import com.teamwizardry.refraction.client.gui.tablet.TextModularPlayerParser;

public class ModGuiPages {

	public static void init() {
		PageTextModular.registerParser(new TextModularConfigParser());
		PageTextModular.registerParser(new TextModularPlayerParser());
	}
}
