package skipeasycombat;

import lunalib.lunaSettings.LunaSettings;

/** LunaLib values, read live. The fallbacks match LunaSettings.csv. */
final class Settings {

    static final String MOD_ID = "skipeasycombat";

    private Settings() {}

    static boolean enabled() {
        try {
            Boolean value = LunaSettings.getBoolean(MOD_ID, "sec_enabled");
            return value == null || value;
        } catch (Throwable t) {
            return true;
        }
    }

    static float ratio() {
        return number("sec_ratio", 3f, 1f, 10f);
    }

    static float bounty() {
        return number("sec_bounty", 1.5f, 1f, 5f);
    }

    private static float number(String key, float fallback, float min, float max) {
        try {
            Double value = LunaSettings.getDouble(MOD_ID, key);
            if (value == null || value.isNaN()) return fallback;
            return (float) Math.max(min, Math.min(max, value));
        } catch (Throwable t) {
            return fallback;
        }
    }
}
