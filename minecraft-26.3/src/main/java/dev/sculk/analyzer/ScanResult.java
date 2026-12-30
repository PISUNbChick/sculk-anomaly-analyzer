package dev.sculk.analyzer;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** One server sample. The UI and journal derive their summaries from the same hits. */
final class ScanResult {
    static final int TYPES = 6;
    static final int MAX_BYTES = 11 + 2 * 4168;
    private static final int[] WEIGHTS = {1, 1, 3, 4, 5, 8};
    final BlockPos station;
    final int radius;
    private final int[] counts = new int[TYPES];
    private final List<Hit> hits = new ArrayList<>();
    private int score;
    private Hit nearest;

    record Hit(int dx, int dy, int dz, int type) {
        int squared() { return dx * dx + dy * dy + dz * dz; }
        int cell() { return ((dx + 10) * 21 + dy + 10) * 21 + dz + 10; }
        int packed() { return cell() * TYPES + type; }
        static Hit unpack(int packed) {
            int n = packed / TYPES;
            return new Hit(n / 441 - 10, n / 21 % 21 - 10, n % 21 - 10, packed % TYPES);
        }
    }

    ScanResult(BlockPos station, int radius) {
        if (radius != 5 && radius != 10) throw new IllegalArgumentException("Invalid scan radius");
        this.station = station.immutable();
        this.radius = radius;
    }

    // The integer balls of radii 5 and 10 contain 515 and 4169 cells including the PC.
    private int limit() { return radius == 5 ? 514 : 4168; }
    List<Hit> hits() { return java.util.Collections.unmodifiableList(hits); }
    int count(int type) { return counts[type]; }
    int total() { return hits.size(); }
    int score() { return score; }
    Hit nearest() { return nearest; }

    void add(Hit hit) {
        if (total() >= limit() || hit.squared() == 0 || hit.squared() > radius * radius || hit.type() < 0 || hit.type() >= TYPES)
            throw new IllegalArgumentException("Invalid scan hit");
        hits.add(hit);
        counts[hit.type()]++;
        score += WEIGHTS[hit.type()];
        if (nearest == null || hit.squared() < nearest.squared()) nearest = hit;
    }

    void write(FriendlyByteBuf out) {
        out.writeByte(radius);
        out.writeBlockPos(station);
        out.writeShort(total());
        for (Hit hit : hits) out.writeShort(hit.packed());
    }

    static ScanResult read(FriendlyByteBuf in) {
        if (in.readableBytes() < 11 || in.readableBytes() > MAX_BYTES) return null;
        int radius = in.readUnsignedByte();
        if (radius != 5 && radius != 10) return null;
        ScanResult result = new ScanResult(in.readBlockPos(), radius);
        int count = in.readUnsignedShort();
        if (count > result.limit() || in.readableBytes() != count * 2) return null;
        BitSet seen = new BitSet(21 * 21 * 21);
        for (int i = 0; i < count; i++) {
            Hit hit = Hit.unpack(in.readUnsignedShort());
            if (hit.squared() == 0 || hit.squared() > radius * radius || seen.get(hit.cell())) return null;
            seen.set(hit.cell());
            result.add(hit);
        }
        return result;
    }

    Component summary() {
        String level = score == 0 ? "quiet" : score < 10 ? "weak" : score < 30 ? "active" : "critical";
        return Component.translatable("scan.sculk_analyzer.result", Component.translatable("scan.sculk_analyzer." + level), score);
    }

    Component composition() {
        if (hits.isEmpty()) return Component.translatable("scan.sculk_analyzer.none");
        var text = Component.empty();
        for (int i = 0; i < TYPES; i++) {
            if (counts[i] == 0) continue;
            if (!text.getSiblings().isEmpty()) text.append(", ");
            text.append(Component.translatable("journal.sculk_analyzer.type." + i)).append(" ×" + counts[i]);
        }
        return text;
    }

    Component distance() {
        if (nearest == null) return Component.translatable("pc.sculk_analyzer.no_target");
        return Component.translatable("scan.sculk_analyzer.nearest",
                String.format(Locale.ROOT, "%.1f", Math.sqrt(nearest.squared())),
                signed(nearest.dx()), signed(nearest.dy()), signed(nearest.dz()));
    }

    static String signed(int value) { return value > 0 ? "+" + value : Integer.toString(value); }
}
