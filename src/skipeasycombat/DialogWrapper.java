package skipeasycombat;

import java.util.Map;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.RuleBasedDialog;
import com.fs.starfarer.api.campaign.events.CampaignEventPlugin;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;

/**
 * The game sends clicks to the dialog's plugin, and the fleet dialog answers only its own options. So while the skip
 * option is on the screen, this stands in for the fleet dialog and passes everything on. A click on any other option
 * puts the fleet dialog back first. Never saved.
 */
final class DialogWrapper implements InteractionDialogPlugin, RuleBasedDialog {

    final InteractionDialogAPI dialog;
    final FleetInteractionDialogPluginImpl inner;

    DialogWrapper(InteractionDialogAPI dialog, FleetInteractionDialogPluginImpl inner) {
        this.dialog = dialog;
        this.inner = inner;
    }

    void restore() {
        if (dialog.getPlugin() == this) dialog.setPlugin(inner);
    }

    @Override
    public void optionSelected(String optionText, Object optionData) {
        if (optionData == SkipOption.OPTION) {
            SkipOption.click(this);
            return;
        }
        restore();
        inner.optionSelected(optionText, optionData);
    }

    @Override
    public void optionMousedOver(String optionText, Object optionData) {
        inner.optionMousedOver(optionText, optionData);
    }

    @Override
    public void init(InteractionDialogAPI dialog) {
        inner.init(dialog);
    }

    @Override
    public void advance(float amount) {
        inner.advance(amount);
    }

    @Override
    public void backFromEngagement(EngagementResultAPI battleResult) {
        inner.backFromEngagement(battleResult);
    }

    @Override
    public Object getContext() {
        return inner.getContext();
    }

    @Override
    public Map<String, MemoryAPI> getMemoryMap() {
        return inner.getMemoryMap();
    }

    @Override
    public void notifyActivePersonChanged() {
        inner.notifyActivePersonChanged();
    }

    @Override
    public void setActiveMission(CampaignEventPlugin mission) {
        inner.setActiveMission(mission);
    }

    @Override
    public void updateMemory() {
        inner.updateMemory();
    }

    @Override
    public void reinit(boolean withContinueOnRuleFound) {
        inner.reinit(withContinueOnRuleFound);
    }
}
