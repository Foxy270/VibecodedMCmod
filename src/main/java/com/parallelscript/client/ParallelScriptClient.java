package com.parallelscript.client;

import com.parallelscript.ParallelScript;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ParallelScriptClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ParallelScript.PARALLEL, ParallelRenderer::new);
    }
}
