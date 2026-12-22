package me.duncanruns.remembermytxt.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.duncanruns.remembermytxt.RememberMyTxt;
import me.duncanruns.remembermytxt.WriterConsumer;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.PrintWriter;
import java.io.Writer;
import java.util.HashMap;
import java.util.Map;

@Mixin(value = Options.class, priority = 1000000)
public abstract class OptionsMixin {
    @Unique
    private final Map<String, String> allOriginalValues = new HashMap<>();

    @Unique
    private Map<String, String> unwritten = null;
    @Unique
    private WriterConsumer writerConsumer = null;

    @Inject(method = "dataFix", at = @At("HEAD"))
    private void onDataFix(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        tag.forEach((k, v) -> {
            // All values should be StringTag
            if (v instanceof StringTag) {
                allOriginalValues.put(k, v.asString().orElseThrow());
            } else {
                RememberMyTxt.LOGGER.warn("Loaded options contains a non string?");
            }
        });
    }

    @WrapOperation(method = "save", at = @At(value = "NEW", target = "(Ljava/io/Writer;)Ljava/io/PrintWriter;"))
    private PrintWriter insertWriterConsumer(Writer out, Operation<PrintWriter> original) {
        unwritten = new HashMap<>(allOriginalValues);
        return original.call(writerConsumer = new WriterConsumer(out, s -> {
            String key = s.trim().split(":")[0];
            unwritten.remove(key);
        }));
    }

    @Inject(method = "save", at = @At(value = "INVOKE", target = "Ljava/io/PrintWriter;close()V"))
    private void writeUnwritten(CallbackInfo ci, @Local PrintWriter writer) {
        RememberMyTxt.LOGGER.info("Saving unsaved options {}", unwritten.keySet());

        // Flush PrintWriter to make sure we know everything that was written
        writer.flush();
        // Disable consuming writes to prevent CME
        writerConsumer.disableConsuming();
        for (Map.Entry<String, String> e : unwritten.entrySet()) {
            writer.print(e.getKey());
            writer.print(':');
            writer.println(e.getValue());
        }
        unwritten = null;
        writerConsumer = null;
    }
}
