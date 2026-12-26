package skipeasycombat;

import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.campaign.EngagementResultForFleetAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.BattleAutoresolverPluginImpl;
import com.fs.starfarer.api.impl.campaign.FleetEncounterContext;
import com.fs.starfarer.api.impl.campaign.FleetInteractionDialogPluginImpl;

/**
 * The game's autoresolved pursuit, copied from the ship picker's callback in FleetInteractionDialogPluginImpl
 * (optionSelected, case AUTORESOLVE_PURSUE; the first line of text and destroyAll are ours), up to its last call, backFromEngagement(result), which the caller makes.
 * The callback sits in an anonymous class, so it can't be called. Nothing here catches anything.
 */
final class VanillaPursuit {

    private VanillaPursuit() {}

    /** The game lets some losers get away from a pursuit. This was a pitched battle that was sure to be won: none do. */
    private static void destroyAll(EngagementResultForFleetAPI loser) {
        for (FleetMemberAPI member : new ArrayList<>(loser.getRetreated())) {
            BattleAutoresolverPluginImpl.applyDamageToFleetMember(member, 1f);
            loser.getRetreated().remove(member);
            loser.getDisabled().add(member);
        }
    }

    static EngagementResultAPI resolve(InteractionDialogAPI dialog, FleetInteractionDialogPluginImpl fid,
                                       List<FleetMemberAPI> members) {
        FleetEncounterContext context = (FleetEncounterContext) fid.getContext();
        BattleAutoresolverPluginImpl resolver = new BattleAutoresolverPluginImpl(context.getBattle());
        resolver.resolvePlayerPursuit(context, members);
        if (resolver.getResult() == null) return null;
        destroyAll(resolver.getResult().getLoserResult());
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
