package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.AiaCommand;
import com.artic.aia.AnimationManager;
import com.artic.aia.ChatDetector;
import com.artic.aia.ConfigGui;
import com.artic.aia.CustomSkulls;
import com.artic.aia.DropCatalog;
import com.artic.aia.ItemLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.ICommand;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid="animationinaction", name="Animation in Action", version="1.0.0", clientSideOnly=true, acceptableRemoteVersions="*", acceptedMinecraftVersions="[1.8.9]")
public class AnimationInAction {
    public static final String MODID = "animationinaction";
    public static final String NAME = "Animation in Action";
    public static final String VERSION = "1.0.0";
    public static KeyBinding openKey;
    public static boolean openGuiNextTick;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        AIAConfig.init(e.getModConfigurationDirectory());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ItemLook.provider = new CustomSkulls();
        DropCatalog.init();
        openKey = new KeyBinding("Open Animation in Action", 54, NAME);
        ClientRegistry.registerKeyBinding((KeyBinding)openKey);
        MinecraftForge.EVENT_BUS.register((Object)this);
        MinecraftForge.EVENT_BUS.register((Object)AnimationManager.INSTANCE);
        MinecraftForge.EVENT_BUS.register((Object)new ChatDetector());
        ClientCommandHandler.instance.registerCommand((ICommand)new AiaCommand());
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (openKey != null && openKey.isPressed()) {
            openGuiNextTick = true;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && openGuiNextTick) {
            openGuiNextTick = false;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen == null || !(mc.currentScreen instanceof ConfigGui)) {
                mc.displayGuiScreen((GuiScreen)new ConfigGui());
            }
        }
    }
}

