package andesite.veins.client;

import andesite.veins.Config;
import andesite.veins.MarksPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Client part: pick tooltips, and the marks of the last reading drawn through walls as small ore textures. */
public final class ClientSide {
    private static final int FADE_TICKS = 20;
    /** Smallest size of a vein's middle mark on screen, as a share of the screen height. */
    private static final float MIDDLE_MARK = 0.05f;

    private static MarksPayload marks;
    private static Level markedLevel;
    private static long until;

    private ClientSide() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientSide::tooltip);
        NeoForge.EVENT_BUS.addListener(ClientSide::render);
    }

    public static void show(MarksPayload payload) {
        markedLevel = Minecraft.getInstance().level;
        marks = payload;
        until = markedLevel == null ? 0 : markedLevel.getGameTime() + payload.ticks();
    }

    private static void tooltip(ItemTooltipEvent event) {
        Config.Tier tier = Config.tier(event.getItemStack().getItem());
        if (tier == null) return;
        List<Component> tip = event.getToolTip();
        tip.add(Component.translatable("andesite_veins.pick.area", tier.length(), tier.width()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("andesite_veins.pick." + tier.detail().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("andesite_veins.pick.only_veins").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("andesite_veins.pick.cost", Config.cost(event.getItemStack().getMaxDamage())).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** AFTER_LEVEL runs once the world (and a shader pack) is finished, so the marks lie over everything but the hand and the HUD. */
    private static void render(RenderLevelStageEvent event) {
        if (marks == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        float left = mc.level == null ? 0 : until - mc.level.getGameTime() - event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (mc.level != markedLevel || left <= 0) {
            marks = null;
            markedLevel = null;
            return;
        }
        int alpha = (int) (220 * Math.min(1f, left / FADE_TICKS));
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f view = event.getModelViewMatrix();
        float smallest = MIDDLE_MARK / event.getProjectionMatrix().m11();   // half width per block of distance, at any field of view
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Vector3f v = new Vector3f();
        for (MarksPayload.Group group : marks.groups()) {
            TextureAtlasSprite icon = mc.getBlockRenderer().getBlockModelShaper().getParticleIcon(group.icon());
            boolean middle = group.size() > 1;
            float u0 = icon.getU0(), u1 = icon.getU1(), v0 = icon.getV0(), v1 = icon.getV1();
            for (long p : group.positions()) {
                v.set((float) (BlockPos.getX(p) + 0.5 - camera.x), (float) (BlockPos.getY(p) + 0.5 - camera.y), (float) (BlockPos.getZ(p) + 0.5 - camera.z));
                view.transformPosition(v);
                if (v.z > 0) continue;      // behind the camera
                float h = middle ? Math.max(group.size() / 2, -v.z * smallest) : group.size() / 2;
                buffer.addVertex(v.x - h, v.y - h, v.z).setUv(u0, v1).setColor(255, 255, 255, alpha);
                buffer.addVertex(v.x + h, v.y - h, v.z).setUv(u1, v1).setColor(255, 255, 255, alpha);
                buffer.addVertex(v.x + h, v.y + h, v.z).setUv(u1, v0).setColor(255, 255, 255, alpha);
                buffer.addVertex(v.x - h, v.y + h, v.z).setUv(u0, v0).setColor(255, 255, 255, alpha);
            }
        }
        MeshData mesh = buffer.build();
        if (mesh == null) return;
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }
}
