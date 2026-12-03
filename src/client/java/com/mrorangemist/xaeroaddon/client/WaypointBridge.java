package com.mrorangemist.xaeroaddon.client;

import xaero.common.XaeroMinimapSession;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.set.WaypointSet;
import xaero.hud.minimap.world.MinimapWorld;

public final class WaypointBridge {

	public static boolean addWaypoint(int x, int y, int z, String name, String symbol, int color) {
		try {
			XaeroMinimapSession session = XaeroMinimapSession.getCurrentSession();
			if (session == null) {
				return false;
			}
			MinimapSession minimapSession = session.getSession(BuiltInHudModules.MINIMAP);
			if (minimapSession == null) {
				return false;
			}
			MinimapWorld world = minimapSession.getWorldManager().getCurrentWorld();
			if (world == null) {
				return false;
			}
			WaypointSet set = world.getCurrentWaypointSet();
			if (set == null) {
				return false;
			}
			for (Waypoint existing : set.getWaypoints()) {
				if (existing.getX() == x && existing.getZ() == z && existing.getName().equals(name)) {
					return false;
				}
			}
			Waypoint waypoint = new Waypoint(x, y, z, name, symbol, color);
			set.add(waypoint);
			minimapSession.getWorldManagerIO().saveWorld(world);
			return true;
		} catch (Exception e) {
			XaeroAddonClient.LOGGER.warn("Failed to add waypoint", e);
			return false;
		}
	}

	private WaypointBridge() {
	}
}
