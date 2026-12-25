package skipeasycombat;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;

/** Entry point. The skip option is not built yet: its rule is still being designed. */
public final class SkipEasyCombatModPlugin extends BaseModPlugin {

    @Override
    public void onApplicationLoad() {
        Global.getLogger(SkipEasyCombatModPlugin.class).info("SkipEasyCombat: loaded");
    }
}
