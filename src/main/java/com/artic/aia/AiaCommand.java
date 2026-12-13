package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.AnimationInAction;
import com.artic.aia.AnimationManager;
import com.artic.aia.DropCatalog;
import com.artic.aia.DropEntry;
import com.artic.aia.Rarity;
import com.artic.aia.SoundPlayer;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

public class AiaCommand
extends CommandBase {
    public String getCommandName() {
        return "aia";
    }

    public List<String> getCommandAliases() {
        return Arrays.asList("animationinaction");
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/aia [test <id> [rarity] | sound | debug]";
    }

    public int getRequiredPermissionLevel() {
        return 0;
    }

    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    private static void say(String s) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage((IChatComponent)new ChatComponentText("\u00a7b[Animation in Action] \u00a7f" + s));
        }
    }

    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            AnimationInAction.openGuiNextTick = true;
            return;
        }
        String sub = args[0].toLowerCase();
        if (sub.equals("test")) {
            Rarity r;
            DropEntry d;
            DropEntry dropEntry = d = args.length > 1 ? DropCatalog.byId(args[1]) : DropCatalog.byId("warden_heart");
            if (d == null) {
                AiaCommand.say("\u00a7cUnknown id. See config/animationinaction/icons/README.txt for all ids.");
                return;
            }
            Rarity rarity = r = d.override != null ? d.override : d.defaultRarity;
            if (args.length > 2) {
                for (Rarity x : Rarity.values()) {
                    if (!x.name().equalsIgnoreCase(args[2])) continue;
                    r = x;
                }
            }
            AnimationManager.INSTANCE.submit(d, d.name, r, true);
        } else if (sub.equals("debug")) {
            AIAConfig.debug = !AIAConfig.debug;
            AIAConfig.save();
            AiaCommand.say("Chat logging is now " + (AIAConfig.debug ? "\u00a7aON" : "\u00a7cOFF") + "\u00a7f -> " + AIAConfig.logFile.getPath());
        } else if (sub.equals("sound")) {
            SoundPlayer.play(Rarity.LEGENDARY);
            AiaCommand.say("Sound requested. Sound enabled: " + AIAConfig.sound + ", volume: " + AIAConfig.volume + " (check your Master/Music volume sliders too)");
            new Thread(new Runnable(){

                @Override
                public void run() {
                    try {
                        Thread.sleep(400L);
                    }
                    catch (InterruptedException interruptedException) {
                        // empty catch block
                    }
                    Minecraft.getMinecraft().addScheduledTask(new Runnable(){

                        @Override
                        public void run() {
                            AiaCommand.say("Result: " + SoundPlayer.lastStatus);
                        }
                    });
                }
            }).start();
        } else {
            AiaCommand.say(this.getCommandUsage(sender));
        }
    }
}

