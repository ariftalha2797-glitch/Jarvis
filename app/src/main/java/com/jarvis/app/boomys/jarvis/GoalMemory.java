package com.boomys.jarvis;

import android.content.Context;
import android.content.SharedPreferences;

public class GoalMemory {

    private static final String PREFS = "jarvis_goals";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void saveGoal(Context context, String goal) {
        if (goal == null || goal.trim().isEmpty()) return;

        prefs(context).edit()
                .putString("active_goal", goal.trim())
                .putLong("goal_time", System.currentTimeMillis())
                .putBoolean("goal_completed", false)
                .apply();
    }

    public static String getGoal(Context context) {
        return prefs(context).getString("active_goal", "");
    }

    public static boolean hasGoal(Context context) {
        return !getGoal(context).isEmpty();
    }

    public static void completeGoal(Context context) {
        prefs(context).edit()
                .putBoolean("goal_completed", true)
                .apply();
    }

    public static boolean isCompleted(Context context) {
        return prefs(context).getBoolean("goal_completed", false);
    }

    public static void clearGoal(Context context) {
        prefs(context).edit().clear().apply();
    }
}
