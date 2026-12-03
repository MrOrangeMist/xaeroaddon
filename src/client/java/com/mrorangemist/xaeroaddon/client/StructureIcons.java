package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.Map;

public final class StructureIcons {

	private static final Identifier ATLAS_SMALL =
			Identifier.fromNamespaceAndPath("xaeroaddon", "textures/gui/structure_icons.png");
	private static final Identifier ATLAS_LARGE =
			Identifier.fromNamespaceAndPath("xaeroaddon", "textures/gui/structure_icons_large.png");

	private static final int CELLS = 8;

	private static final Map<String, Integer> ATLAS_CELLS = Map.ofEntries(
			Map.entry("villages", 0),
			Map.entry("ancient_cities", 1),
			Map.entry("strongholds", 2),
			Map.entry("woodland_mansions", 3),
			Map.entry("ocean_monuments", 4),
			Map.entry("pillager_outposts", 5),
			Map.entry("mineshafts", 6),
			Map.entry("ruined_portals", 7),
			Map.entry("jungle_temples", 8),
			Map.entry("desert_pyramids", 9),
			Map.entry("swamp_huts", 10),
			Map.entry("buried_treasures", 11),
			Map.entry("shipwrecks", 12),
			Map.entry("igloos", 13),
			Map.entry("ocean_ruins", 14),
			Map.entry("nether_fossils", 15),
			Map.entry("trail_ruins", 16),
			Map.entry("trial_chambers", 17),
			Map.entry("abandoned_camp", 18));

	private static final String[] BASTION = {
			"...........",
			"..RR...RR..",
			"..RRRRRRR..",
			"..RRRRRRR..",
			".RRRRRRRRR.",
			".RWRRRRRWR.",
			".RRRRRRRRR.",
			"..RRRRRRR..",
			".RR.....RR.",
			".RR.....RR.",
			"..........."
	};

	private static final String[] FORTRESS = {
			"....RRR....",
			"....RNR....",
			"....RRR....",
			".NRRRRRRRN.",
			"...........",
			"RRRRRRRRRRR",
			"R.R.R.R.R.R",
			"RRRRRRRRRRR",
			"...........",
			"...........",
			"..........."
	};

	private static final String[] END_CITY = {
			".....W.....",
			"....EEE....",
			"....EEE....",
			".....E.....",
			"....PPP....",
			"....PPP....",
			".....P.....",
			".....P.....",
			"....PPP....",
			"...........",
			"..........."
	};

	private static final String[] DEFAULT = {
			"...........",
			"...........",
			"....SSS....",
			"...SSSSS...",
			"..SSSSSSS..",
			".SSSSSSSSS.",
			"..SSSSSSS..",
			"...SSSSS...",
			"....SSS....",
			"...........",
			"..........."
	};

	public static void render(GuiGraphicsExtractor extractor, String icon, int color, int x, int y, int size) {
		Integer cell = ATLAS_CELLS.get(icon);
		if (cell != null) {
			boolean large = size > 11;
			int cellPx = large ? 32 : 16;
			int iconPx = large ? 22 : 11;
			int margin = (cellPx - iconPx) / 2;
			int textureSize = cellPx * CELLS;
			int col = cell % CELLS;
			int row = cell / CELLS;
			float u0 = (col * cellPx + margin) / (float) textureSize;
			float v0 = (row * cellPx + margin) / (float) textureSize;
			float du = iconPx / (float) textureSize;
			extractor.blit(large ? ATLAS_LARGE : ATLAS_SMALL, x, y, iconPx, iconPx, u0, v0, u0 + du, v0 + du);
			return;
		}
		String[] rows = switch (icon == null ? "" : icon) {
			case "bastion_remnant" -> BASTION;
			case "fortress" -> FORTRESS;
			case "end_cities" -> END_CITY;
			default -> DEFAULT;
		};
		double factor = size / 11.0D;
		for (int r = 0; r < rows.length; r++) {
			String line = rows[r];
			for (int c = 0; c < line.length(); ) {
				char ch = line.charAt(c);
				int run = 1;
				while (c + run < line.length() && line.charAt(c + run) == ch) {
					run++;
				}
				if (ch != '.') {
					int px = (int) Math.round(c * factor);
					int pw = (int) Math.round((c + run) * factor);
					int py = (int) Math.round(r * factor);
					int ph = (int) Math.round((r + 1) * factor);
					extractor.fill(x + px, y + py, x + pw, y + ph, colorFor(ch));
				}
				c += run;
			}
		}
	}

	private static int colorFor(char c) {
		return switch (c) {
			case 'D' -> 0xFF23140C;
			case 'W' -> 0xFFF4F4F4;
			case 'K' -> 0xFF191919;
			case 'R' -> 0xFFB9442C;
			case 'G' -> 0xFF5B8731;
			case 'O' -> 0xFF96613A;
			case 'Y' -> 0xFFE8C252;
			case 'S' -> 0xFF8C8C8C;
			case 'P' -> 0xFF7E4FA4;
			case 'C' -> 0xFF5D6C5B;
			case 'N' -> 0xFF4A2A26;
			case 'E' -> 0xFFDEE68A;
			default -> 0xFFCCCCCC;
		};
	}

	private StructureIcons() {
	}
}
