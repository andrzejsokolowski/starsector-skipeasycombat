package skipeasycombat;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;

public final class SkipEasyCombatModPlugin extends BaseModPlugin {

    @Override
    public void onApplicationLoad() throws Exception {
        Grading.load();
    }

    @Override
    public void onGameLoad(boolean newGame) {
        Global.getSector().addTransientScript(new SkipScript());
    }
}
