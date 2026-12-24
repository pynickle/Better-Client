package com.euphony.better_client.client.events;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

import java.lang.management.ManagementFactory;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemPropertiesEventTest {
    @Test
    void disabledConfigAlwaysReturnsZero() {
        CustomData blueAxolotl = axolotlBucketData(4);

        assertEquals(0.0F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(blueAxolotl, false));
        assertEquals(0.0F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(null, false));
        assertEquals(0.0F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(CustomData.EMPTY, false));
    }

    @Test
    void missingOrEmptyEntityDataReturnsBaseVariantProperty() {
        CompoundTag withoutVariant = new CompoundTag();
        withoutVariant.putFloat("Health", 14.0F);
        withoutVariant.putInt("Age", 0);

        assertEquals(0.0001F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(null, true));
        assertEquals(0.0001F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(CustomData.EMPTY, true));
        assertEquals(0.0001F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(CustomData.of(withoutVariant), true));
    }

    @Test
    void allAxolotlVariantsReturnExpectedModelPropertyValues() {
        assertEquals(0.0001F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(axolotlBucketData(0), true));
        assertEquals(0.0101F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(axolotlBucketData(1), true));
        assertEquals(0.0201F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(axolotlBucketData(2), true));
        assertEquals(0.0301F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(axolotlBucketData(3), true));
        assertEquals(0.0401F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(axolotlBucketData(4), true));
    }

    @Test
    void nonNumericVariantTagFallsBackToBaseVariantWithoutMutatingData() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Variant", "blue");
        tag.putFloat("Health", 14.0F);
        CustomData customData = CustomData.of(tag);
        CustomData snapshot = CustomData.of(tag);

        assertEquals(0.0001F, ItemPropertiesEvent.getAxolotlBucketVariantProperty(customData, true));
        assertEquals(snapshot, customData);
    }

    @Test
    void readingVariantDoesNotMutateOrAllocateEntityData(TestReporter reporter) {
        CustomData customData = populatedAxolotlBucketData(4);
        CustomData snapshot = populatedAxolotlBucketData(4);

        final int warmupIterations = 50_000;
        double sink = 0.0;
        for (int i = 0; i < warmupIterations; i++) {
            sink += legacyCopyTagProperty(customData);
            sink += ItemPropertiesEvent.getAxolotlBucketVariantProperty(customData, true);
        }
        assertTrue(sink > 0.0);
        assertEquals(snapshot, customData);

        if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean threadMxBean
                && threadMxBean.isThreadAllocatedMemorySupported()
                && threadMxBean.isThreadAllocatedMemoryEnabled()) {
            final int allocIterations = 10_000;
            long legacyAllocatedBytes = measureAllocatedBytes(threadMxBean, () -> runLegacyLookups(customData, allocIterations));
            long optimizedAllocatedBytes = measureAllocatedBytes(threadMxBean, () -> runOptimizedLookups(customData, allocIterations));

            reporter.publishEntry(
                    "axolotlVariantAlloc",
                    String.format(
                            "legacy=%dB optimized=%dB (%d calls)",
                            legacyAllocatedBytes,
                            optimizedAllocatedBytes,
                            allocIterations));
            assertTrue(legacyAllocatedBytes > 0L, "Expected legacy copyTag() baseline to allocate heap memory");
            assertEquals(
                    0L,
                    optimizedAllocatedBytes,
                    "Expected zero heap allocations for non-copying variant read, got " + optimizedAllocatedBytes + " bytes");
        }
        assertEquals(snapshot, customData);
    }

    @Test
    void readingVariantOutperformsCopyTagByAtLeastTenPercent(TestReporter reporter) {
        CustomData customData = populatedAxolotlBucketData(4);

        final int warmupIterations = 100_000;
        final int measuredIterations = 300_000;
        final int rounds = 5;

        double warmupSink = runLegacyLookups(customData, warmupIterations)
                + runOptimizedLookups(customData, warmupIterations);
        assertTrue(warmupSink > 0.0);

        long legacyTotalNanos = 0L;
        long optimizedTotalNanos = 0L;
        double legacySink = 0.0;
        double optimizedSink = 0.0;

        for (int round = 0; round < rounds; round++) {
            boolean legacyFirst = (round & 1) == 0;
            if (legacyFirst) {
                TimedResult legacy = measure(() -> runLegacyLookups(customData, measuredIterations));
                TimedResult optimized = measure(() -> runOptimizedLookups(customData, measuredIterations));
                legacyTotalNanos += legacy.nanos();
                legacySink += legacy.sink();
                optimizedTotalNanos += optimized.nanos();
                optimizedSink += optimized.sink();
            } else {
                TimedResult optimized = measure(() -> runOptimizedLookups(customData, measuredIterations));
                TimedResult legacy = measure(() -> runLegacyLookups(customData, measuredIterations));
                optimizedTotalNanos += optimized.nanos();
                optimizedSink += optimized.sink();
                legacyTotalNanos += legacy.nanos();
                legacySink += legacy.sink();
            }
        }

        assertEquals(legacySink, optimizedSink, 1e-3);

        double speedupRatio = (double) legacyTotalNanos / Math.max(1L, optimizedTotalNanos);
        reporter.publishEntry(
                "axolotlVariantPerf",
                String.format(
                        "legacy=%dns optimized=%dns speedup=%.2fx (%d calls)",
                        legacyTotalNanos,
                        optimizedTotalNanos,
                        speedupRatio,
                        measuredIterations * rounds));
        assertTrue(
                optimizedTotalNanos <= legacyTotalNanos * 0.90,
                String.format(
                        "Expected >=10%% speedup over copyTag(), but optimized=%dns vs legacy=%dns (%.2fx)",
                        optimizedTotalNanos,
                        legacyTotalNanos,
                        speedupRatio));
    }

    private static double runLegacyLookups(CustomData customData, int iterations) {
        double sink = 0.0;
        for (int i = 0; i < iterations; i++) {
            sink += legacyCopyTagProperty(customData);
        }
        return sink;
    }

    private static double runOptimizedLookups(CustomData customData, int iterations) {
        double sink = 0.0;
        for (int i = 0; i < iterations; i++) {
            sink += ItemPropertiesEvent.getAxolotlBucketVariantProperty(customData, true);
        }
        return sink;
    }

    private static TimedResult measure(DoubleSupplier work) {
        long start = System.nanoTime();
        double sink = work.getAsDouble();
        return new TimedResult(System.nanoTime() - start, sink);
    }

    private static long measureAllocatedBytes(com.sun.management.ThreadMXBean threadMxBean, DoubleSupplier work) {
        long threadId = Thread.currentThread().threadId();
        long before = threadMxBean.getThreadAllocatedBytes(threadId);
        double sink = work.getAsDouble();
        long delta = threadMxBean.getThreadAllocatedBytes(threadId) - before;
        assertTrue(sink > 0.0);
        return delta;
    }

    private record TimedResult(long nanos, double sink) {
    }

    private static float legacyCopyTagProperty(CustomData customData) {
        int axolotlType = customData != null ? customData.copyTag().getInt("Variant") : 0;
        return axolotlType * 0.01F + 0.0001F;
    }

    private static CustomData populatedAxolotlBucketData(int variant) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Health", 14.0F);
        tag.putInt("Variant", variant);
        tag.putInt("Age", -12000);
        tag.putLong("HuntingCooldown", 2400L);
        tag.putBoolean("Silent", true);
        tag.putBoolean("Glowing", false);
        return CustomData.of(tag);
    }

    private static CustomData axolotlBucketData(int variant) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Health", 14.0F);
        tag.putInt("Variant", variant);
        tag.putInt("Age", 0);
        return CustomData.of(tag);
    }
}
