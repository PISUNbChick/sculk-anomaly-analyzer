package dev.sculk.analyzer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Expected growth attempts per tick, independent of server uptime and tick rate. */
record SpreadRules(boolean enabled, int startDay, double dailyGrowth, int intervalTicks,
                   double maxMultiplier, int checksPerTick) {
    static final SpreadRules DEFAULT = new SpreadRules(true, 10, .06, 100, 8, 4);

    private static final String STOCK_CONFIG = """
        # Overworld only. Restart the server after editing.
        enabled=true
        startDay=10
        dailyGrowth=0.06
        intervalTicks=100
        maxMultiplier=8
        checksPerTick=4
        """;

    double rate(long dayTime) {
        long elapsed = Math.floorDiv(dayTime, 24000L) - startDay;
        if (!enabled || elapsed < 0) return 0;
        return Math.min(maxMultiplier, Math.pow(1 + dailyGrowth, elapsed)) / intervalTicks;
    }

    static SpreadRules read(Path file) {
        var p = new Properties();
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, STOCK_CONFIG);
            }
            String contents=Files.readString(file);
            // Upgrade only the exact old generated configuration; never override a custom rate.
            if(contents.replace("\r\n","\n").equals(STOCK_CONFIG.replace("0.06","0.04"))) {
                try {
                    Path backup=file.resolveSibling(file.getFileName()+".pre-2.3.0");
                    if(Files.notExists(backup))Files.copy(file,backup);
                    Path temp=Files.createTempFile(file.getParent(),"sculk-growth-",".tmp");
                    try {
                        Files.writeString(temp, STOCK_CONFIG);
                        Files.move(temp,file,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    } finally {Files.deleteIfExists(temp);}
                } catch(IOException ex) {
                    System.getLogger("sculk_analyzer").log(System.Logger.Level.WARNING,"Could not persist migration; using 6% this session",ex);
                }
                contents=STOCK_CONFIG;
            }
            p.load(new java.io.StringReader(contents));
            String enabled = p.getProperty("enabled", "true").strip();
            if (!enabled.equalsIgnoreCase("true") && !enabled.equalsIgnoreCase("false"))
                throw new IllegalArgumentException("Invalid enabled value");
            return new SpreadRules(Boolean.parseBoolean(enabled),
                    (int) number(p, "startDay", DEFAULT.startDay, 0, 1000000),
                    number(p, "dailyGrowth", DEFAULT.dailyGrowth, 0, 1),
                    (int) number(p, "intervalTicks", DEFAULT.intervalTicks, 20, 72000),
                    number(p, "maxMultiplier", DEFAULT.maxMultiplier, 1, 20),
                    (int) number(p, "checksPerTick", DEFAULT.checksPerTick, 1, 16));
        } catch (IOException | IllegalArgumentException ex) {
            System.getLogger("sculk_analyzer").log(System.Logger.Level.WARNING,
                    "Custom growth disabled. Check " + file, ex);
            return new SpreadRules(false, 10, .06, 100, 8, 4);
        }
    }

    private static double number(Properties p, String key, double fallback, double min, double max) {
        double n = Double.parseDouble(p.getProperty(key, Double.toString(fallback)).strip());
        if (!Double.isFinite(n)) throw new IllegalArgumentException(key);
        return Math.max(min, Math.min(n, max));
    }
}
