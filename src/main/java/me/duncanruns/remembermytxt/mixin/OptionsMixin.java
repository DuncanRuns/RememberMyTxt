package me.duncanruns.remembermytxt.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.duncanruns.remembermytxt.RememberMyTxt;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.PrintWriter;
import java.io.Writer;
import java.util.HashMap;
import java.util.Map;

@Mixin(Options.class)
public abstract class OptionsMixin {
    @Unique
    private final Map<String, String> allOriginalValues = new HashMap<>();

    @Unique
    private Map<String, String> unwritten = null;

    @WrapOperation(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;dataFix(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag onReadOptions(Options instance, CompoundTag tag, Operation<CompoundTag> original) {
        tag.forEach((k, v) -> {
            // All values should be StringTag
            if (v instanceof StringTag) {
                allOriginalValues.put(k, v.asString().orElseThrow());
            } else {
                RememberMyTxt.LOGGER.warn("Loaded options contains a non string?");
            }
        });
        return original.call(instance, tag);
    }

    @Redirect(method = "save", at = @At(value = "NEW", target = "(Ljava/io/Writer;)Ljava/io/PrintWriter;"))
    private PrintWriter magicalWriter(Writer out) {
        unwritten = new HashMap<>(allOriginalValues);
        return new PrintWriter(out) {
            private boolean readyForValue = true;

            @Override
            public void println(int x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(char x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(long x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(float x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(char @NotNull [] x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(double x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(Object x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println(String x) {
                if (readyForValue && unwritten != null) {
                    unwritten.remove(x.split(":")[0]);
                } else {
                    readyForValue = true;
                }
                super.println(x);
            }

            @Override
            public void println(boolean x) {
                readyForValue = true;
                super.println(x);
            }

            @Override
            public void println() {
                readyForValue = true;
                super.println();
            }

            @Override
            public void print(String s) {
                if (readyForValue && unwritten != null) {
                    unwritten.remove(s);
                    readyForValue = false;
                }
                super.print(s);
            }
        };
    }

    @Inject(method = "save", at = @At(value = "INVOKE", target = "Ljava/io/PrintWriter;close()V"))
    private void writeUnwritten(CallbackInfo ci, @Local PrintWriter writer) {
        RememberMyTxt.LOGGER.info("Saving unsaved options {}", unwritten.keySet());

        // Yoink the unwritten field so it doesn't get modified by the custom PrintWriter
        Map<String, String> toWrite = unwritten;
        unwritten = null;

        for (Map.Entry<String, String> e : toWrite.entrySet()) {
            writer.print(e.getKey());
            writer.print(':');
            writer.println(e.getValue());
        }
    }
}
