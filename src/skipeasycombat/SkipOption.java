package skipeasycombat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;
import org.lwjgl.input.Keyboard;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.FleetMemberPickerListener;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.FleetEncounterContext;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl.OptionId;
import com.fs.starfarer.api.util.Misc;

/** The option on the pre-battle screen, and what a click on it does. */
final class SkipOption {

    private static final Logger LOG = Global.getLogger(SkipOption.class);

    /**
     * An option id the fleet dialog never shows nor answers: harmless if it ever reached it. SkipClicks' Auto pursuit
     * uses SELECTOR_CREW, and looks for AUTORESOLVE_PURSUE, so neither may be used here.
     */
    static final OptionId OPTION = OptionId.SELECTOR_MARINES;
    static final String LABEL = "Order your second-in-command to handle it";
    static final String TOO_HARD = "This enemy is too overwhelming for your second-in-command - "
            + "Your tactical genius is needed instead";

    private static final String VANILLA = "com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl";
    /** Fleet dialogs whose pre-battle screen is the game's. Any other subclass is a mod's own screen: left alone. */
    private static final Set<String> DIALOGS = new HashSet<>(Arrays.asList(
            VANILLA,
            "exerelin.campaign.battle.NexFleetInteractionDialogPluginImpl",
            "data.campaign.DANexVirtuousFleetInteractionDialogPluginImpl",
            "data.campaign.DAVirtuousFleetInteractionDialogPluginImpl",
            "org.magiclib.bounty.MagicBountyFleetInteractionDialogPlugin",
            "data.scripts.campaign.SWP_IBBInteractionDialogPlugin",
            // Ruthless Sector puts one of these in place of the dialogs above, for every fleet.
            "ruthless_sector.campaign.FleetInteractionDialogPlugin",
            "ruthless_sector.campaign.NexCompatibleFleetInteractionDialogPlugin",
            "ruthless_sector.campaign.MagicBountyCompatibleInteractionDialogPlugin",
            "ruthless_sector.campaign.SwpCompatibleFleetInteractionDialogPlugin",
            "ruthless_sector.campaign.ThiCompatibleFleetInteractionDialogPlugin",
            "exoticatechnologies.campaign.listeners.ETFleetInteractionDialogPluginImpl",
            "uncappedrecovery.UncappedFleetInteractionDialogPlugin"));
    /** Dialogs of other mods already named in the log. */
    private static final Set<String> UNKNOWN = new HashSet<>();

    private SkipOption() {}

    /** While Nexerelin runs, its BattleForceJoinHelper watches the game's own dialog class: never wrapped then. */
    static boolean isFleetDialog(InteractionDialogPlugin plugin) {
        if (!(plugin instanceof FleetInteractionDialogPluginImpl)) return false;
        String name = plugin.getClass().getName();
        if (!DIALOGS.contains(name)) {
            if (UNKNOWN.add(name)) LOG.info("SkipEasyCombat: no option on this mod's own fleet dialog: " + name);
            return false;
        }
        return !VANILLA.equals(name) || !Global.getSettings().getModManager().isModEnabled("nexerelin");
    }

    /** The screen before a pitched battle: not a pursuit (it has the game's own option), not an escape. */
    static boolean isPitchedBattle(OptionPanelAPI options) {
        return options.hasOption(OptionId.CONTINUE_INTO_BATTLE) && options.hasOption(OptionId.SELECT_FLAGSHIP)
                && !options.hasOption(OptionId.AUTORESOLVE_PURSUE) && !options.hasOption(OptionId.CRASH_MOTHBALL);
    }

    private static BattleAPI battle(FleetInteractionDialogPluginImpl fid) {
        Object context = fid.getContext();
        return context instanceof FleetEncounterContext ? ((FleetEncounterContext) context).getBattle() : null;
    }

    /** The ships the picker lets you click. */
    private static List<FleetMemberAPI> ready(FleetInteractionDialogPluginImpl fid) {
        List<FleetMemberAPI> ready = new ArrayList<>();
        for (FleetMemberAPI m : fid.getPursuitCapablePlayerShips()) if (m.canBeDeployedForCombat()) ready.add(m);
        return ready;
    }

    /** Puts the option on the screen, or refreshes it. False when this fight has none. */
    static boolean offer(InteractionDialogAPI dialog, FleetInteractionDialogPluginImpl fid) {
        BattleAPI battle = battle(fid);
        if (battle == null) return false;
        OptionPanelAPI options = dialog.getOptionPanel();
        boolean shown = options.hasOption(OPTION);
        Grading.Enemy enemy = Grading.enemy(battle);
        if (enemy.never != null) {
            if (shown) options.removeOption(OPTION);
            return false;
        }
        List<FleetMemberAPI> ready = ready(fid);
        boolean easy = enemy.beatenBy(ready);
        if (!shown) {
            putFirst(options);
            LOG.info("SkipEasyCombat: needed " + enemy.needed + ", all ready ships " + Grading.side(ready)
                    + (easy ? ": offered" : ": greyed out"));
        }
        options.setTooltip(OPTION, easy
                ? "Strength needed: " + up(enemy.needed) + ". All your warships: " + down(Grading.side(ready))
                    + ". Only the ships you send count, and only they lose combat readiness."
                : TOO_HARD);
        options.setEnabled(OPTION, easy);
        dialog.setPlugin(new DialogWrapper(dialog, fid));
        return true;
    }

    /** Adds the option above the ones already there, where the game puts it in a pursuit. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void putFirst(OptionPanelAPI options) {
        List before = new ArrayList(options.getSavedOptionList());
        options.addOption(LABEL, OPTION, null);
        List all = new ArrayList(options.getSavedOptionList());
        if (all.size() != before.size() + 1) return;
        all.add(0, all.remove(all.size() - 1));
        options.restoreSavedOptions(all);
        // Rebuilding the list drops shortcuts. Go back is the only option on this screen that has one.
        if (options.hasOption(OptionId.GO_TO_MAIN)) {
            options.setShortcut(OptionId.GO_TO_MAIN, Keyboard.KEY_ESCAPE, false, false, false, true);
        }
    }

    /** A click: the game's ship picker, then the check of the ships picked. */
    static void click(final DialogWrapper wrapper) {
        final InteractionDialogAPI dialog = wrapper.dialog;
        final FleetInteractionDialogPluginImpl fid = wrapper.inner;
        final Grading.Enemy enemy = Grading.enemy(battle(fid));
        if (enemy.never != null) return;
        List<FleetMemberAPI> ready = ready(fid);
        dialog.addOptionSelectedText(OPTION);
        dialog.getTextPanel().addPara("Strength needed: %s. Your ships: " + list(ready) + ".",
                Misc.getHighlightColor(), "" + up(enemy.needed));
        dialog.showFleetMemberPickerDialog("Pick ships, strength needed: " + up(enemy.needed), "Ok", "Cancel",
                4, 8, 58f, false, true, fid.getPursuitCapablePlayerShips(), new FleetMemberPickerListener() {
            @Override
            public void pickedFleetMembers(List<FleetMemberAPI> members) {
                if (members != null && !members.isEmpty()) picked(wrapper, enemy, members);
            }

            @Override
            public void cancelledFleetMemberPicking() {}
        });
    }

    static void picked(DialogWrapper wrapper, Grading.Enemy enemy, List<FleetMemberAPI> sent) {
        InteractionDialogAPI dialog = wrapper.dialog;
        FleetInteractionDialogPluginImpl fid = wrapper.inner;
        float yours = Grading.side(sent);
        if (enemy.tooBigFor(sent)) {
            dialog.getTextPanel().addPara("Frigates alone can't take on a capital ship. Send a destroyer or larger.",
                    Misc.getNegativeHighlightColor());
            return;
        }
        if (!enemy.beatenBy(sent)) {
            dialog.getTextPanel().addPara("Those ships rate " + down(yours) + ", you need " + up(enemy.needed) + ".",
                    Misc.getNegativeHighlightColor());
            return;
        }
        LOG.info("SkipEasyCombat: sent " + sent.size() + " ships, " + yours + " of " + enemy.needed + " needed");
        // From here it is the game's own pursuit, with the fleet dialog back in charge.
        wrapper.restore();
        EngagementResultAPI result = VanillaPursuit.resolve(dialog, fid, sent);
        if (result != null) fid.backFromEngagement(result);
    }

    /** "Onslaught 28, 2x Eagle 14", strongest first. */
    private static String list(List<FleetMemberAPI> ships) {
        List<FleetMemberAPI> sorted = new ArrayList<>(ships);
        sorted.sort((a, b) -> Float.compare(Grading.rating(b), Grading.rating(a)));
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (FleetMemberAPI m : sorted) {
            counts.merge(m.getHullSpec().getHullName() + " " + Math.max(1, Math.round(Grading.rating(m))), 1, Integer::sum);
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            parts.add((e.getValue() > 1 ? e.getValue() + "x " : "") + e.getKey());
        }
        // addPara formats the text: a % in a modded ship's name would break it.
        return String.join(", ", parts).replace("%", "%%");
    }

    /** Rounded so that a side that falls short never reads as enough. */
    private static int up(float value) {
        return (int) Math.ceil(value);
    }

    private static int down(float value) {
        return (int) Math.floor(value);
    }
}
