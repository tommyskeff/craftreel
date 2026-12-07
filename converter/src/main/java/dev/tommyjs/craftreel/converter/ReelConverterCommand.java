package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class ReelConverterCommand {

    private static final int USAGE = 2;
    private static final int FAILURE = 1;
    private static final String HELP = """
        usage:
          reel-convert info <file.reel>
          reel-convert convert <input.reel> <output.reel> --to 1.8|26.3""";

    private ReelConverterCommand() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length < 2) {
            err.println(HELP);
            return USAGE;
        }
        try {
            return switch (args[0]) {
                case "info" -> args.length == 2 ? info(Path.of(args[1]), out) : usage(err);
                case "convert" -> convert(args, out, err);
                default -> usage(err);
            };
        } catch (IOException exception) {
            err.println("error: " + exception.getMessage());
            return FAILURE;
        } catch (UncheckedIOException exception) {
            err.println("error: " + exception.getCause().getMessage());
            return FAILURE;
        } catch (RuntimeException exception) {
            err.println("error: " + exception);
            return FAILURE;
        }
    }

    private static int usage(PrintStream err) {
        err.println(HELP);
        return USAGE;
    }

    private static int info(Path file, PrintStream out) throws IOException {
        requireFile(file);
        ReelInfo info = ReelInfo.read(file);
        SourceReel source = info.source();
        out.println("format: " + source.formatName());
        out.println("protocol: " + source.meta().protocolVersion() + " (Minecraft " + source.meta().minecraftVersion()
            + ")");
        out.println("frames: " + source.totalFrames() + " (" + info.duration() + " at 20 per second)");
        printCounts(out, "entities:", info.entityTypes());
        printCounts(out, "minecraft entities:", info.minecraftEntityTypes());
        return 0;
    }

    private static int convert(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length != 5 || !args[3].equals("--to")) {
            return usage(err);
        }
        MinecraftVersion target = MinecraftVersion.byName(args[4]);
        if (target == null) {
            err.println("error: the converter writes 1.8 and 26.3 reels, not " + args[4]);
            return USAGE;
        }
        Path input = Path.of(args[1]);
        Path output = Path.of(args[2]);
        requireFile(input);
        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())) {
            err.println("error: write the converted reel to a different file than " + input);
            return USAGE;
        }
        ConversionReport report = new ConversionReport();
        long started = System.nanoTime();
        SourceReel source = new ReelConverter(target, report).convert(input, output);
        long millis = (System.nanoTime() - started) / 1_000_000;
        out.println("converted " + input + " (" + source.formatName() + ", Minecraft "
            + source.meta().minecraftVersion() + ") to " + output + " (Minecraft " + target.minecraftVersion()
            + ") in " + millis + " ms, " + source.totalFrames() + " frames");
        printReport(out, report);
        return 0;
    }

    private static void requireFile(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException(file + " is not a file");
        }
    }

    private static void printCounts(PrintStream out, String title, Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return;
        }
        out.println(title);
        int width = counts.keySet().stream().mapToInt(String::length).max().orElse(0);
        counts.forEach((name, count) -> out.println("  " + name + " ".repeat(width - name.length() + 2) + count));
    }

    private static void printReport(PrintStream out, ConversionReport report) {
        List<String> warnings = report.warnings();
        if (warnings.isEmpty()) {
            out.println("nothing was approximated or dropped");
            return;
        }
        out.println("approximated or dropped:");
        for (String warning : warnings) {
            out.println("  " + warning);
        }
    }

}
