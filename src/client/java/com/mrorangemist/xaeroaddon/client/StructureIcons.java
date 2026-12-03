package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

public final class StructureIcons {

	private static final String[] VILLAGE = {
			".....W.....",
			"....WWW....",
			"...WWWWW...",
			"..WWWWWWW..",
			".WWWWWWWWW.",
			".DCCCCCCCD.",
			".DCCCCCCCD.",
			".DCWDDCWCD.",
			".DCWDDCWCD.",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] PYRAMID = {
			".....C.....",
			"....CCC....",
			"...CCCCC...",
			"...CCCCC...",
			"..CCCCCCC..",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			".CCCCCCCCC.",
			"CCCCCCCCCCC",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] OUTPOST = {
			".....D.....",
			"....CCC....",
			"....CCC....",
			".D..CCC..D.",
			".D..CCC..D.",
			".DDCCCCCDD.",
			"..DCCCCCD..",
			"....CCC....",
			"....CCC....",
			"....DDD....",
			"..........."
	};

	private static final String[] TEMPLE = {
			"...........",
			"....CCC....",
			"....CCC....",
			"...CCCCC...",
			"...CCCCC...",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			".DCCCCCCCD.",
			"..DCCCCCD..",
			"...DDDDD...",
			"..........."
	};

	private static final String[] HUT = {
			"...........",
			"..DDDDDDD..",
			".DCCCCCCCD.",
			".DCWCCWCCD.",
			".DCCCCCCCD.",
			".DDDDDDDDD.",
			"...D...D...",
			"...D...D...",
			"..DD...DD..",
			"...........",
			"..........."
	};

	private static final String[] IGLOO = {
			"...........",
			"....CCC....",
			"...CCCCC...",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			".CCCWWCCCC.",
			".DCCWWCCCD.",
			".DCCWWCCCD.",
			"..DCCCCCD..",
			"...DDDDD...",
			"..........."
	};

	private static final String[] RUIN_ARCH = {
			"...........",
			"....CCC....",
			"...CCCCC...",
			"..CCC.CCC..",
			"..CC...CC..",
			".CC.....CC.",
			".CC.....CC.",
			".CC.....CC.",
			".C.......C.",
			"...........",
			"..........."
	};

	private static final String[] SHIP = {
			".....WWW...",
			".....WWW...",
			".....WW....",
			".....W.....",
			"..D..W..D..",
			"..DD.W.DD..",
			"..DDDWDDD..",
			".DCCCCCCCC.",
			".DCCCCCCCCD",
			"..DDDDDDDD.",
			"..........."
	};

	private static final String[] MANSION = {
			"...........",
			".DDDDDDDDD.",
			".DCCCCCCCD.",
			".DCWCCCWCD.",
			".DCCCCCCCD.",
			".DDDDDDDDD.",
			".DCCCCCCCD.",
			".DCWCCCWCD.",
			".DCCCCCCCD.",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] MONUMENT = {
			".CC.....CC.",
			".CCC...CCC.",
			".CCCCCCCCC.",
			".CCCCCCCCC.",
			"..CCCCCCC..",
			"..CCCCCCC..",
			"..CWWWWWC..",
			"..CWWWWWC..",
			"..CCCCCCC..",
			"..DDDDDDD..",
			"..........."
	};

	private static final String[] CHEST = {
			"...........",
			"...........",
			"..DDDDDDD..",
			".DCCCCCCCD.",
			".DCCCCCCCD.",
			".DDDDDDDDD.",
			".DCCWWCCCD.",
			".DCCCCCCCD.",
			"..DDDDDDD..",
			"...........",
			"..........."
	};

	private static final String[] RAILS = {
			".D.......D.",
			".DCCCCCCCD.",
			".D.......D.",
			".DCCCCCCCD.",
			".D.......D.",
			".DCCCCCCCD.",
			".D.......D.",
			".DCCCCCCCD.",
			".D.......D.",
			".D.......D.",
			"..........."
	};

	private static final String[] PORTAL = {
			"...........",
			"..DDDDDDD..",
			"..DCCCCCD..",
			"..DCCCCCD..",
			"..DCCCCCD..",
			"..DCCCCCD..",
			"..DDDDDDD..",
			"..DD...DD..",
			"...........",
			"...........",
			"..........."
	};

	private static final String[] TRAIL = {
			"...........",
			".....CC....",
			"....CWCC...",
			"...CWCCC...",
			"...CCCC....",
			"...CCCCC...",
			"....CCCC...",
			"....DCCC...",
			".....DCC...",
			"......DD...",
			"..........."
	};

	private static final String[] CHAMBER = {
			"...........",
			"....DDD....",
			"...DCCCD...",
			"..DCCWCCD..",
			"..DCCCCCD..",
			"...DCCCD...",
			"....DDD....",
			".....D.....",
			".....D.....",
			".....DD....",
			"..........."
	};

	private static final String[] CITY = {
			".....C.....",
			"....CCC....",
			"....CCC....",
			".....C.....",
			"....CCC....",
			"....CCC....",
			"...CCCCC...",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] CAMP = {
			"...........",
			"...........",
			"....CCC....",
			"...CCCCC...",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			"...........",
			".....W.....",
			"....WWW....",
			".....W.....",
			"..........."
	};

	private static final String[] STRONGHOLD = {
			"...........",
			"..DDDDDDD..",
			".DCCCCCCCD.",
			".DCC...CCD.",
			".DC.WWW.CD.",
			".DC.WWW.CD.",
			".DCC...CCD.",
			".DCCCCCCCD.",
			"..DDDDDDD..",
			"...........",
			"..........."
	};

	private static final String[] BASTION = {
			"...........",
			"..CC...CC..",
			"..CCCCCCC..",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			".CWCCCCCWC.",
			".CCCCCCCCC.",
			"..CCCCCCC..",
			".CC.....CC.",
			".CC.....CC.",
			"..........."
	};

	private static final String[] FORTRESS = {
			"....CCC....",
			"....CCC....",
			"....CCC....",
			".DCCCCCCCD.",
			"...........",
			"CCCCCCCCCCC",
			"C.C.C.C.C.C",
			"CCCCCCCCCCC",
			"...........",
			"...........",
			"..........."
	};

	private static final String[] FOSSIL = {
			"...........",
			".CC.....CC.",
			".CCC...CCC.",
			".CC.....CC.",
			".CC.....CC.",
			".CC.....CC.",
			".CC.....CC.",
			".CCC...CCC.",
			".CC.....CC.",
			"...........",
			"..........."
	};

	private static final String[] END_CITY = {
			".....W.....",
			"....CCC....",
			"....CCC....",
			".....C.....",
			"....CCC....",
			"....CCC....",
			".....C.....",
			".....C.....",
			"....DDD....",
			"...........",
			"..........."
	};

	private static final String[] DEFAULT = {
			"...........",
			"...........",
			"....CCC....",
			"...CCCCC...",
			"..CCCCCCC..",
			".CCCCCCCCC.",
			"..CCCCCCC..",
			"...CCCCC...",
			"....CCC....",
			"...........",
			"..........."
	};

	private static final Map<String, String[]> ICONS = Map.ofEntries(
			Map.entry("villages", VILLAGE),
			Map.entry("desert_pyramids", PYRAMID),
			Map.entry("pillager_outposts", OUTPOST),
			Map.entry("jungle_temples", TEMPLE),
			Map.entry("swamp_huts", HUT),
			Map.entry("igloos", IGLOO),
			Map.entry("ocean_ruins", RUIN_ARCH),
			Map.entry("shipwrecks", SHIP),
			Map.entry("woodland_mansions", MANSION),
			Map.entry("ocean_monuments", MONUMENT),
			Map.entry("buried_treasures", CHEST),
			Map.entry("mineshafts", RAILS),
			Map.entry("ruined_portals", PORTAL),
			Map.entry("trail_ruins", TRAIL),
			Map.entry("trial_chambers", CHAMBER),
			Map.entry("ancient_cities", CITY),
			Map.entry("abandoned_camp", CAMP),
			Map.entry("strongholds", STRONGHOLD),
			Map.entry("bastion_remnant", BASTION),
			Map.entry("fortress", FORTRESS),
			Map.entry("nether_fossils", FOSSIL),
			Map.entry("end_cities", END_CITY));

	public static void render(GuiGraphicsExtractor extractor, String icon, int color, int x, int y) {
		String[] rows = ICONS.getOrDefault(icon, DEFAULT);
		extractor.fill(x - 2, y - 2, x + 13, y + 13, 0xC0101010);
		for (int row = 0; row < rows.length; row++) {
			String line = rows[row];
			for (int col = 0; col < line.length(); ) {
				char c = line.charAt(col);
				int run = 1;
				while (col + run < line.length() && line.charAt(col + run) == c) {
					run++;
				}
				if (c != '.') {
					extractor.fill(x + col, y + row, x + col + run, y + row + 1, colorFor(c, color));
				}
				col += run;
			}
		}
	}

	private static int colorFor(char c, int color) {
		return switch (c) {
			case 'W' -> 0xFFF2F2F2;
			case 'D' -> 0xFF1A1A1A;
			case 'G' -> 0xFF9A9A9A;
			default -> color;
		};
	}

	private StructureIcons() {
	}
}
