package com.mindcraft.ai;

import com.google.gson.JsonObject;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Maps validated action JSON to real entity behaviour. Callers have already checked permissions. */
public final class ActionExecutor {
    private static int num(JsonObject a, String k, int def, int lo, int hi) {
        try { return Math.max(lo, Math.min(hi, (int) Math.round(a.get(k).getAsDouble()))); } catch (Exception e) { return def; }
    }
    private static String str(JsonObject a, String k) {
        try { return a.get(k).getAsString().toLowerCase().trim(); } catch (Exception e) { return ""; }
    }

    public static void run(AiNpcEntity n, JsonObject a) {
        String type = str(a, "type");
        switch (type) {
            case "follow" -> { n.setSitting(false); n.mode = AiNpcEntity.Mode.FOLLOW; }
            case "stay" -> { n.mode = AiNpcEntity.Mode.STAY; n.getNavigation().stop(); }
            case "come" -> { n.setSitting(false); n.tasks.clear(); n.tasks.add(new Tasks.GoToOwnerTask(false)); }
            case "stop", "cancel" -> { n.tasks.clear(); n.setTarget(null); n.getNavigation().stop(); if (type.equals("stop")) n.mode = AiNpcEntity.Mode.STAY; }
            case "sit" -> n.setSitting(true);
            case "stand" -> n.setSitting(false);
            case "protect" -> { n.setSitting(false); n.canAttack = true; n.protectOwner = true; n.mode = AiNpcEntity.Mode.FOLLOW; }
            case "attack_hostile" -> { n.setSitting(false); n.canAttack = true; n.attackHostile = true; }
            case "passive" -> { n.attackHostile = false; n.protectOwner = false; n.attackPlayers = false; n.setTarget(null); }
            case "attack_players" -> {
                boolean on = !str(a, "value").equals("false");
                n.attackPlayers = on;
                if (on) { n.setSitting(false); n.canAttack = true; }
                else if (n.getTarget() instanceof net.minecraft.world.entity.player.Player) n.setTarget(null);
            }
            case "equip" -> n.equipByName(str(a, "item").isEmpty() ? str(a, "name") : str(a, "item"));
            case "unequip" -> n.unequipHands();
            case "skin" -> {
                Skins.Skin k = Skins.find(str(a, "name"));
                if (k == null) throw new IllegalStateException("unknown skin '" + str(a, "name") + "'");
                n.setSkin(k.id());
            }
            case "guard" -> { n.setSitting(false); n.guardPos = n.blockPosition(); n.mode = AiNpcEntity.Mode.GUARD; n.attackHostile = true; n.canAttack = true; }
            case "explore" -> { n.setSitting(false); n.mode = AiNpcEntity.Mode.EXPLORE; }
            case "give_items" -> { n.setSitting(false); n.tasks.add(new Tasks.GoToOwnerTask(true)); }
            case "heal" -> n.setHealth(n.getMaxHealth());
            case "invulnerable" -> n.canTakeDamage = !(str(a, "value").equals("true"));
            case "set_health" -> n.setHealth(Math.max(1, Math.min(num(a, "value", 20, 1, 1000), n.getMaxHealth())));
            case "set_max_health" -> {
                int v = num(a, "value", 20, 1, AiConfig.HEALTH_CAP.get());
                n.getAttribute(Attributes.MAX_HEALTH).setBaseValue(v);
                if (n.getHealth() > v) n.setHealth(v);
            }
            case "collect" -> {
                String what = str(a, "what").contains("stone") || str(a, "what").contains("cobble") ? "cobblestone" : "log";
                n.setSitting(false);
                n.tasks.addAll(Crafting.plan(n, what, num(a, "count", 8, 1, 256)));
            }
            case "craft" -> {
                String item = str(a, "item");
                if (!Crafting.RECIPES.containsKey(item)) throw new IllegalStateException("cannot craft '" + item + "'");
                n.setSitting(false);
                n.tasks.addAll(Crafting.plan(n, item, num(a, "count", 1, 1, 64)));
            }
            default -> throw new IllegalStateException("unsupported action '" + type + "'");
        }
    }
    private ActionExecutor() {}
}
