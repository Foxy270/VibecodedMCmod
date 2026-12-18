package com.parallelscript.client;

import com.parallelscript.ParallelEntity;
import com.parallelscript.ParallelScript;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Рисует PNG как плоский спрайт, всегда повёрнутый к камере (только по горизонтали). */
public class ParallelRenderer extends EntityRenderer<ParallelEntity> {
    /** Высота спрайта в блоках; ширина считается по пропорциям PNG. */
    private static float[] size(String variant) {
        return switch (variant) {
            case "watcher" -> new float[]{3.2f * 0.492f, 3.2f};
            case "stalker" -> new float[]{2.0f * 1.111f, 2.0f};
            case "chaser" -> new float[]{2.8f, 2.8f};
            default -> new float[]{1.2f, 2.4f};
        };
    }

    public ParallelRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public Identifier getTexture(ParallelEntity e) {
        return new Identifier(ParallelScript.MODID, "textures/entity/" + e.getVariant() + ".png");
    }

    @Override
    public void render(ParallelEntity e, float yaw, float td, MatrixStack m, VertexConsumerProvider vp, int light) {
        m.push();
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - this.dispatcher.camera.getYaw()));
        float[] sz = size(e.getVariant());
        float W = sz[0], H = sz[1];
        MatrixStack.Entry en = m.peek();
        VertexConsumer vc = vp.getBuffer(RenderLayer.getEntityCutoutNoCull(getTexture(e)));
        v(vc, en, -W / 2, 0, 0, 1, light);
        v(vc, en, W / 2, 0, 1, 1, light);
        v(vc, en, W / 2, H, 1, 0, light);
        v(vc, en, -W / 2, H, 0, 0, light);
        m.pop();
        super.render(e, yaw, td, m, vp, light);
    }

    private static void v(VertexConsumer vc, MatrixStack.Entry en, float x, float y, float u, float v, int light) {
        vc.vertex(en.getPositionMatrix(), x, y, 0f).color(255, 255, 255, 255).texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(en.getNormalMatrix(), 0f, 1f, 0f).next();
    }
}
