package skipeasycombat;

import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.BattleAutoresolverPluginImpl;
import com.fs.starfarer.api.impl.campaign.FleetEncounterContext;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;

/**
 * The game's autoresolved pursuit, copied from the ship picker's callback in FleetInteractionDialogPluginImpl
 * (optionSelected, case AUTORESOLVE_PURSUE; only its first line of text is ours), up to its last call, backFromEngagement(result), which the caller makes.
 * The callback sits in an anonymous class, so it can't be called. Nothing here catches anything.
 */
final class VanillaPursuit {

    private VanillaPursuit() {}

    static EngagementResultAPI resolve(InteractionDialogAPI dialog, FleetInteractionDialogPluginImpl fid,
                                       List<FleetMemberAPI> members) {
        FleetEncounterContext context = (FleetEncounterContext) fid.getContext();
        BattleAutoresolverPluginImpl resolver = new BattleAutoresolverPluginImpl(context.getBattle());
        resolver.resolvePlayerPursuit(context, members);
        if (resolver.getResult() == null) return null;
        dialog.getTextPanel().addParagraph("Your second-in-command leads the attack.");
        if (context.getBattle() != null) {
            CampaignFleetAPI player = Global.getSector().getPlayerFleet(); // unused, as in vanilla
            CampaignFleetAPI ally = null;
            float alliedFP = 0;
            for (CampaignFleetAPI curr : context.getBattle().getPlayerSide()) {
                if (!curr.isPlayerFleet() && !curr.getFleetData().getMembersListCopy().isEmpty() &&
                        !curr.isStationMode()) {
                    if (ally == null) ally = curr;
                    alliedFP += ally.getFleetPoints();
                }
            }
            float playerFP = 0f;
            for (FleetMemberAPI member : members) {
                playerFP += member.getFleetPointCost();
            }
            float damage = 0f;
            for (FleetMemberAPI member : resolver.getResult().getLoserResult().getDisabled()) {
                damage += member.getFleetPointCost();
            }
            for (FleetMemberAPI member : resolver.getResult().getLoserResult().getDestroyed()) {
                damage += member.getFleetPointCost();
            }
            float total = playerFP + alliedFP;
            if (total < 1) total = 1;
            context.setPlayerFPHullDamageToEnemies(context.getPlayerFPHullDamageToEnemies() + damage * playerFP / total);
            if (ally != null && alliedFP > 0) {
                context.setAllyFPHullDamageToEnemies(context.getAllyFPHullDamageToEnemies() + damage * alliedFP / total);
            }
        }
        return resolver.getResult();
    }
}
