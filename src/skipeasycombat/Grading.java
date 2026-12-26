package skipeasycombat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import com.fs.starfarer.api.impl.campaign.missions.cb.BaseCustomBounty;
import com.fs.starfarer.api.util.Misc;

/**
 * How strong a side is. The unit is the game's own ship strength (Misc.getMemberStrength: fleet points, fitted
 * ordnance points, S-mods and D-mods, hull, officer), scaled so that a clean Hammerhead is 10. A few ships the
 * game gets wrong have a rating in ships.json instead.
 */
final class Grading {

    static final String SHIPS_JSON = "data/config/skipeasycombat/ships.json";
    /** The game's strength of a clean, fully fitted ship is 1.2 x its fleet points. */
    private static final float SCALE = 1.2f;

    private static final Map<String, Float> RATINGS = new HashMap<>();
    private static final Set<String> NEVER_HULLS = new HashSet<>();
    private static final Set<String> NEVER_TAGS = new HashSet<>();
    private static final Set<String> NEVER_MODS = new HashSet<>();

    private Grading() {}

    static void load() throws Exception {
        JSONObject json = Global.getSettings().getMergedJSONForMod(SHIPS_JSON, Settings.MOD_ID);
        RATINGS.clear();
        JSONObject ratings = json.getJSONObject("ratings");
        for (Iterator<?> it = ratings.keys(); it.hasNext(); ) {
            String hull = (String) it.next();
            RATINGS.put(hull, (float) ratings.getDouble(hull));
        }
        fill(NEVER_HULLS, json.getJSONArray("neverSkipHulls"));
        fill(NEVER_TAGS, json.getJSONArray("neverSkipTags"));
        fill(NEVER_MODS, json.getJSONArray("neverSkipHullmods"));
    }

    private static void fill(Set<String> set, JSONArray list) throws Exception {
        set.clear();
        for (int i = 0; i < list.length(); i++) set.add(list.getString(i));
    }

    /** One ship. */
    static float rating(FleetMemberAPI member) {
        float game = Misc.getMemberStrength(member) / SCALE;
        Float byHand = RATINGS.get(member.getHullSpec().getBaseHullId());
        int points = member.getFleetPointCost();
        if (byHand == null || points <= 0) return game;
        return byHand * game / points;
    }

    /**
     * A group of ships. Only half the battle size fits on the field for one side, so the ships fight in waves, the
     * strongest first. Waves come one after another: they add up as squares, so reserves help, but less.
     */
    static float side(List<FleetMemberAPI> members) {
        final Map<FleetMemberAPI, Float> ratings = new HashMap<>();
        for (FleetMemberAPI m : members) ratings.put(m, rating(m));
        List<FleetMemberAPI> sorted = new ArrayList<>(members);
        sorted.sort((a, b) -> Float.compare(ratings.get(b), ratings.get(a)));
        float room = Global.getSettings().getBattleSize() * 0.5f;
        double squares = 0;
        float wave = 0f;
        float points = 0f;
        for (FleetMemberAPI m : sorted) {
            float cost = m.getDeploymentPointsCost();
            if (points > 0f && points + cost > room) {
                squares += (double) wave * wave;
                wave = 0f;
                points = 0f;
            }
            wave += ratings.get(m);
            points += cost;
        }
        squares += (double) wave * wave;
        return (float) Math.sqrt(squares);
    }

    /** Frigate 1 to capital 4. */
    static int size(FleetMemberAPI member) {
        HullSize size = member.getHullSpec().getHullSize();
        if (size == HullSize.CAPITAL_SHIP) return 4;
        if (size == HullSize.CRUISER) return 3;
        if (size == HullSize.DESTROYER) return 2;
        return size == HullSize.FRIGATE ? 1 : 0;
    }

    static int biggest(List<FleetMemberAPI> members) {
        int size = 0;
        for (FleetMemberAPI m : members) if (!m.isCivilian()) size = Math.max(size, size(m));
        return size;
    }

    /** The enemy side of a battle: what your second-in-command would have to beat. */
    static final class Enemy {
        /** Why there is no skip option at all, or null. */
        String never = null;
        /** The strength the ships you send need. */
        float needed = 0f;
        int biggest = 0;

        boolean tooBigFor(List<FleetMemberAPI> sent) {
            return biggest(sent) < biggest - 2;
        }

        boolean beatenBy(List<FleetMemberAPI> sent) {
            return !sent.isEmpty() && !tooBigFor(sent) && side(sent) >= needed;
        }
    }

    static Enemy enemy(BattleAPI battle) {
        Enemy enemy = new Enemy();
        List<FleetMemberAPI> ships = new ArrayList<>();
        boolean bounty = false;
        for (CampaignFleetAPI fleet : battle.getNonPlayerSide()) {
            if (fleet.isStationMode()) enemy.never = "station";
            if (isBounty(fleet)) bounty = true;
            else if (isQuest(fleet)) enemy.never = "quest target";
            for (FleetMemberAPI m : fleet.getFleetData().getMembersListCopy()) {
                if (m.isFighterWing()) continue;
                String never = never(m);
                if (never != null) enemy.never = never;
                ships.add(m);
            }
        }
        if (ships.isEmpty()) enemy.never = "no ships";
        if (enemy.never != null) return enemy;
        enemy.biggest = biggest(ships);
        enemy.needed = side(ships) * Settings.ratio() * (bounty ? Settings.bounty() : 1f);
        return enemy;
    }

    private static String never(FleetMemberAPI m) {
        if (m.isStation()) return "station";
        String hull = m.getHullSpec().getBaseHullId();
        for (String id : NEVER_HULLS) if (hull.contains(id)) return hull;
        for (String tag : NEVER_TAGS) if (m.getHullSpec().hasTag(tag)) return hull;
        for (String mod : NEVER_MODS) if (m.getVariant().hasHullMod(mod)) return hull + " with " + mod;
        return null;
    }

    private static boolean isQuest(CampaignFleetAPI fleet) {
        return fleet.getMemoryWithoutUpdate().getBoolean(MemFlags.ENTITY_MISSION_IMPORTANT);
    }

    /** The game's person bounties and contact bounties, and MagicLib's. */
    static boolean isBounty(CampaignFleetAPI fleet) {
        MemoryAPI memory = fleet.getMemoryWithoutUpdate();
        if (Misc.isImportantForReason(memory, "pbe") || Misc.isImportantForReason(memory, "magicbounty")) return true;
        if (!isQuest(fleet)) return false;
        for (IntelInfoPlugin intel : Global.getSector().getIntelManager().getIntel()) {
            if (intel instanceof BaseCustomBounty
                    && Misc.isImportantForReason(memory, ((BaseCustomBounty) intel).getReason())) return true;
        }
        return false;
    }
}
