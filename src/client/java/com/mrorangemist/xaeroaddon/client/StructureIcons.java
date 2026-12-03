package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

public final class StructureIcons {

	private static final String[] VILLAGE = {
			".....R.....",
			"....RRR....",
			"...RRRRR...",
			"..RRRRRRR..",
			".RRRRRRRRR.",
			".DGGGGGGGD.",
			".DGGGGGGGD.",
			".DGWDDDWGD.",
			".DGGDOOGGD.",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] PYRAMID = {
			".....Y.....",
			"....YYY....",
			"...YYSYY...",
			"...YYYYY...",
			"..YYSYSYY..",
			"..YYYYYYY..",
			".YYSYYYYSY.",
			".YYYYYYYYY.",
			".YYYYKYYYY.",
			".YYYYKKYYY.",
			"YYYYYYYYYYY"
	};

	private static final String[] OUTPOST = {
			".....D.....",
			"....KKK....",
			"....KSK....",
			".D..KSK..D.",
			".D..KSK..D.",
			".DDDKSKDDD.",
			"..DKKKKKD..",
			"....KSK....",
			"....KSK....",
			"....DDD....",
			"..........."
	};

	private static final String[] TEMPLE = {
			"...........",
			"....GGG....",
			"....GKG....",
			"...GGGGG...",
			"...GKGKG...",
			"..GGGGGGG..",
			".GGKGGGKGG.",
			".GGGGGGGGG.",
			".GKGGGGGKG.",
			".GGGGGGGGG.",
			"..........."
	};

	private static final String[] HUT = {
			"...........",
			"..DDDDDDD..",
			".DPPPPPPPD.",
			".DPWPPPWPD.",
			".DPPPPPPPD.",
			".DDDDDDDDD.",
			"...D...D...",
			"...D...D...",
			"..DD...DD..",
			"...........",
			"..........."
	};

	private static final String[] IGLOO = {
			"...........",
			"....WWW....",
			"...WWWWW...",
			"..WWWWWWW..",
			".WWWWWWWWW.",
			".WWWDDDWWW.",
			".WWDWWWDWW.",
			".WWDWWWDWW.",
			"..DDWWWWW..",
			"...DDDDD...",
			"..........."
	};

	private static final String[] RUIN_ARCH = {
			"...........",
			"....CCC....",
			"...CCCCC...",
			"..CC.C.CC..",
			"..CC...CC..",
			".CC.....CC.",
			".CC.....CC.",
			".CC.....CC.",
			".CC.....CC.",
			"...........",
			"..........."
	};

	private static final String[] SHIP = {
			".....W.....",
			".....K.....",
			"....KK.....",
			"....K......",
			"..D.K...D..",
			"..DDK..DD..",
			"..DDKKKDD..",
			".DOOOOOOOD.",
			".DOOOOOOOD.",
			"..DDDDDDD..",
			"..........."
	};

	private static final String[] MANSION = {
			"..RRRRRRR..",
			".RRRRRRRRR.",
			".DOOOOOOOD.",
			".DOWOOOWOD.",
			".DOOOOOOOD.",
			".DDDDDDDDD.",
			".DOOOOOOOD.",
			".DOWOOOWOD.",
			".DOOOOOOOD.",
			".DDDDDDDDD.",
			"..........."
	};

	private static final String[] MONUMENT = {
			".PP.....PP.",
			".PPP...PPP.",
			".PPPPPPPPP.",
			".PPPPPPPPP.",
			"..PPPPPPP..",
			"..PPPPPPP..",
			"..PWWWWWP..",
			"..PWKWWKWP.",
			"..PPPPPPP..",
			"..DDDDDDD..",
			"..........."
	};

	private static final String[] CHEST = {
			"...........",
			"...........",
			"..DDDDDDD..",
			".DOOOOOOOD.",
			".DOOOOOOOD.",
			".DDDDDDDDD.",
			".DOOOYOOOD.",
			".DOOOYOOOD.",
			"..DDDDDDD..",
			"...........",
			"..........."
	};

	private static final String[] RAILS = {
			".D.......D.",
			".DOOOOOOOD.",
			".D.......D.",
			".DOOOOOOOD.",
			".D.......D.",
			".DOOOOOOOD.",
			".D.......D.",
			".DOOOOOOOD.",
			".D.......D.",
			".D.......D.",
			"..........."
	};

	private static final String[] PORTAL = {
			"...........",
			"..SSSSSSS..",
			"..SPPPPPS..",
			"..SPPPPPS..",
			"..SPPPPPS..",
			"..SPPPPPS..",
			"..SPPPPPS..",
			"..SSSSSSS..",
			"..SS...SS..",
			"...........",
			"..........."
	};

	private static final String[] TRAIL = {
			"...........",
			".....YY....",
			"....YOOY...",
			"...YOOOY...",
			"...YOOOYY..",
			"...YOOOOY..",
			"....YOOY...",
			"....DOOY...",
			".....DOY...",
			"......DD...",
			"..........."
	};

	private static final String[] CHAMBER = {
			"...........",
			"....DDD....",
			"...DCCCD...",
			"..DCWCCCD..",
			"..DCCCCCD..",
			"...DCCCD...",
			"....DDD....",
			".....D.....",
			".....D.....",
			".....DD....",
			"..........."
	};

	private static final String[] ANCIENT_CITY = {
			"...........",
			"...DDDDD...",
			"..DCCCCCD..",
			".DCCCCCCCD.",
			".DCWCCCWCD.",
			".DCCCCCCCD.",
			".DCWWWWWCD.",
			".DCCCCCCCD.",
			"..DCCCCCD..",
			"...DDDDD...",
			"..........."
	};

	private static final String[] CAMP = {
			"...........",
			"...........",
			"....OOO....",
			"...OOOOO...",
			"..OOOOOOO..",
			".OOOOOOOOO.",
			"...........",
			".....Y.....",
			"....YYY....",
			".....Y.....",
			"..........."
	};

	private static final String[] STRONGHOLD = {
			"...........",
			"..SSSSSSS..",
			".S.......S.",
			".S..WWW..S.",
			".S..WWW..S.",
			".S.......S.",
			".S.......S.",
			".SSSSSSSSS.",
			"..SSSSSSS..",
			"...........",
			"..........."
	};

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

	private static final String[] FOSSIL = {
			"...........",
			".SS.....SS.",
			".SSS...SSS.",
			".SS.....SS.",
			"..SS...SS..",
			"...SS.SS...",
			"....SSS....",
			"...SS.SS...",
			"..SS...SS..",
			".SS.....SS.",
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
			Map.entry("ancient_cities", ANCIENT_CITY),
			Map.entry("abandoned_camp", CAMP),
			Map.entry("strongholds", STRONGHOLD),
			Map.entry("bastion_remnant", BASTION),
			Map.entry("fortress", FORTRESS),
			Map.entry("nether_fossils", FOSSIL),
			Map.entry("end_cities", END_CITY));

	public static void render(GuiGraphicsExtractor extractor, String icon, int color, int x, int y) {
		String[] rows = ICONS.getOrDefault(icon, DEFAULT);
		for (int row = 0; row < rows.length; row++) {
			String line = rows[row];
			for (int col = 0; col < line.length(); ) {
				char c = line.charAt(col);
				int run = 1;
				while (col + run < line.length() && line.charAt(col + run) == c) {
					run++;
				}
				if (c != '.') {
					extractor.fill(x + col, y + row, x + col + run, y + row + 1, colorFor(c));
				}
				col += run;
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
