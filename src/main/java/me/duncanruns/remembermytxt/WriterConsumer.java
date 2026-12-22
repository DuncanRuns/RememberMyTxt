package me.duncanruns.remembermytxt;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.Writer;
import java.util.function.Consumer;

/**
 * Wraps a writer to allow consuming lines written. Useful when the writer is passed to other parts of the code, such
 * as options.txt writing.
 */
public class WriterConsumer extends Writer {
    private final Writer inner;

    private final StringBuilder builder = new StringBuilder();

    private final Consumer<String> lineConsumer;
    private boolean consuming = true;

    public WriterConsumer(Writer inner, Consumer<String> lineConsumer) {
        this.inner = inner;
        this.lineConsumer = lineConsumer;
    }

    public void disableConsuming() {
        consuming = false;
    }

    @Override
    public void write(char @NotNull [] cbuf, int off, int len) throws IOException {
        inner.write(cbuf, off, len);

        if (!consuming) return;

        builder.append(cbuf, off, len);
        String string;
        while ((string = builder.toString()).contains("\n")) {
            int newLineInd = string.indexOf('\n');
            builder.setLength(0);
            builder.append(string.substring(newLineInd + 1));
            lineConsumer.accept(string.substring(0, newLineInd));
        }
    }

    @Override
    public void write(int c) throws IOException {
        write(new char[]{(char) c}, 0, 1);
    }

    @Override
    public void flush() throws IOException {
        inner.flush();
    }

    @Override
    public void close() throws IOException {
        inner.close();
        if (consuming && !builder.isEmpty()) {
            String line = builder.toString();
            builder.setLength(0);
            lineConsumer.accept(line);
        }
    }
}
