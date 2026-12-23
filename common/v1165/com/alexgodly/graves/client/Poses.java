package com.alexgodly.graves.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;

/** Puts model parts back where they started (ModelPart.resetPose arrived in 1.19). */
final class Poses {
    private static final Map<ModelPart, PartPose> START = new WeakHashMap<>();

    private Poses() {}

    static void reset(ModelPart p) {
        PartPose start = START.computeIfAbsent(p, ModelPart::storePose);
        p.loadPose(start);
    }
}
