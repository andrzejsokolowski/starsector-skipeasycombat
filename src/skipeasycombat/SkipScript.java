package skipeasycombat;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;

/** Watches for the pre-battle screen. Transient: added on every game load, never saved. */
public final class SkipScript implements EveryFrameScript {

    /** A fight with no option is looked at again this often, in frames. */
    private static final int RECHECK = 30;

    private InteractionDialogAPI failed = null;
    private int wait = 0;

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public boolean runWhilePaused() {
        return true;
    }

    @Override
    public void advance(float amount) {
        InteractionDialogAPI dialog = Global.getSector().getCampaignUI().getCurrentInteractionDialog();
        if (dialog == null) {
            failed = null;
            wait = 0;
            return;
        }
        try {
            InteractionDialogPlugin plugin = dialog.getPlugin();
            OptionPanelAPI options = dialog.getOptionPanel();
            if (plugin instanceof DialogWrapper) {
                if (!options.hasOption(SkipOption.OPTION)) ((DialogWrapper) plugin).restore();
                return;
            }
            if (dialog == failed || !SkipOption.isFleetDialog(plugin) || !SkipOption.isPitchedBattle(options)) {
                wait = 0;
                return;
            }
            if (!Settings.enabled()) return;
            if (wait-- > 0) return;
            if (!SkipOption.offer(dialog, (FleetInteractionDialogPluginImpl) plugin)) wait = RECHECK;
        } catch (Throwable t) {
            failed = dialog;
            Global.getLogger(SkipScript.class).error("SkipEasyCombat: no skip option in this dialog", t);
        }
    }
}
