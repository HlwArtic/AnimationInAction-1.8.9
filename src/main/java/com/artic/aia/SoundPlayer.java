package com.artic.aia;

import com.artic.aia.AIAConfig;
import com.artic.aia.Rarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;

public final class SoundPlayer {
    private static final ResourceLocation RARE_DROP = new ResourceLocation("animationinaction", "rare_drop");
    private static final ResourceLocation FALLBACK = new ResourceLocation("random.levelup");
    public static volatile String lastStatus = "not played yet";

    private SoundPlayer() {
    }

    public static void play(Rarity rarity) {
        if (!AIAConfig.sound || AIAConfig.volume <= 0.0f) {
            lastStatus = "sound is off in the config (or volume is 0)";
            return;
        }
        final Minecraft mc = Minecraft.getMinecraft();
        final float vol = AIAConfig.volume;
        mc.addScheduledTask(new Runnable(){

            @Override
            public void run() {
                try {
                    SoundHandler handler = mc.getSoundHandler();
                    if (handler.getSound(RARE_DROP) == null) {
                        lastStatus = "animationinaction:rare_drop is NOT registered, played vanilla fallback";
                        AIAConfig.log("sound: " + lastStatus);
                        handler.playSound((ISound)PositionedSoundRecord.create((ResourceLocation)FALLBACK, (float)1.0f));
                        return;
                    }
                    handler.playSound((ISound)new PositionedSound(RARE_DROP){
                        {
                            this.volume = vol;
                            this.pitch = 1.0f;
                            this.repeat = false;
                            this.repeatDelay = 0;
                            this.attenuationType = ISound.AttenuationType.NONE;
                        }
                    });
                    lastStatus = "sent to the sound engine (volume " + vol + ")";
                    AIAConfig.log("sound: " + lastStatus);
                }
                catch (Throwable t) {
                    lastStatus = "FAILED: " + t;
                    AIAConfig.log("sound failed: " + t);
                    try {
                        mc.getSoundHandler().playSound((ISound)PositionedSoundRecord.create((ResourceLocation)FALLBACK, (float)1.0f));
                    }
                    catch (Throwable throwable) {
                        // empty catch block
                    }
                }
            }
        });
    }
}

