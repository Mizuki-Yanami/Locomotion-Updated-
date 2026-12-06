package com.trainguy9512.locomotion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class FirstPersonBlockItemRenderer {

    private static List<BlockRenderConfiguration> BLOCK_RENDER_CONFIGURATIONS = new ArrayList<>();

    public static void register(BlockRenderConfiguration blockRenderConfiguration) {
        BLOCK_RENDER_CONFIGURATIONS.add(blockRenderConfiguration);
        BLOCK_RENDER_CONFIGURATIONS = new ArrayList<>(BLOCK_RENDER_CONFIGURATIONS.stream()
                .sorted(Comparator.comparingInt(BlockRenderConfiguration::evaluationPriority).reversed())
                .toList());
    }


    static {
        register(BlockRenderConfiguration.of(
                FirstPersonBlockItemRenderer::renderSingleBlock,
                block -> true,
                0
        ));
        register(BlockRenderConfiguration.of(
                FirstPersonBlockItemRenderer::renderDoorBlock,
                block -> block instanceof DoorBlock,
                10
        ));         register(BlockRenderConfiguration.of(
                FirstPersonBlockItemRenderer::renderButtonBlock,
                block -> block instanceof ButtonBlock,
                10
        ));
        register(BlockRenderConfiguration.of(
                FirstPersonBlockItemRenderer::renderBedBlock,
                block -> block instanceof BedBlock,
                10
        ));
        register(BlockRenderConfiguration.of(
                FirstPersonBlockItemRenderer::renderTurnedAroundBlock,
                block -> block instanceof AbstractChestBlock || block instanceof AbstractSkullBlock || block instanceof AbstractBannerBlock,
                10
        ));
    }


    public static void renderSingleBlock(BlockSubmitContext context) {
        submitSingleBlock(context.nodeCollector(), context.poseStack(), context.blockState(), context.combinedLight());
    }

    public static void renderDoorBlock(BlockSubmitContext context) {
        submitSingleBlock(context.nodeCollector(), context.poseStack(), context.blockState(), context.combinedLight());
        renderUpperHalfBlock(context);
    }

    private static void renderUpperHalfBlock(BlockSubmitContext context) {
        context.poseStack().translate(0, 1, 0);
        BlockState upperHalfBlockstate = context.blockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        submitSingleBlock(context.nodeCollector(), context.poseStack(), upperHalfBlockstate, context.combinedLight());
    }
    // Ajuste fino dos botões, em pixels do bloco. Cada 1f / 16f é um pixel.
    private static final float BUTTON_Y_OFFSET = -3f / 16f;

    private static void renderButtonBlock(BlockSubmitContext context) {
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(0f, BUTTON_Y_OFFSET, 0f);
        submitSingleBlock(context.nodeCollector(), poseStack, context.blockState(), context.combinedLight());
        poseStack.popPose();
    }

    private static void renderBedBlock(BlockSubmitContext context) {
        submitSingleBlock(context.nodeCollector(), context.poseStack(), context.blockState(), context.combinedLight());
        Direction facing = context.blockState().getValue(BedBlock.FACING);
        BlockState headBlockState = context.blockState().setValue(BedBlock.PART, BedPart.HEAD);
        context.poseStack().translate(facing.getStepX(), 0, facing.getStepZ());
        submitSingleBlock(context.nodeCollector(), context.poseStack(), headBlockState, context.combinedLight());
    }

    private static void renderTurnedAroundBlock(BlockSubmitContext context) {
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(0.5f, 0f, 0.5f);
        poseStack.mulPose(new org.joml.Matrix4f().rotateY((float) Math.PI));
        poseStack.translate(-0.5f, 0f, -0.5f);
        submitSingleBlock(context.nodeCollector(), poseStack, context.blockState(), context.combinedLight());
        poseStack.popPose();
    }


    public record BlockRenderConfiguration(
            Consumer<BlockSubmitContext> renderer,
            Predicate<Block> shouldChoose,
            int evaluationPriority
    ) {
        public static BlockRenderConfiguration of(
                Consumer<BlockSubmitContext> renderer,
                Predicate<Block> shouldChoose,
                int evaluationPriority
        ) {
            return new BlockRenderConfiguration(
                    renderer,
                    shouldChoose,
                    evaluationPriority
            );
        }
    }

    public record BlockSubmitContext(
            BlockState blockState,
            PoseStack poseStack,
            SubmitNodeCollector nodeCollector,
            int combinedLight,
            HumanoidArm side
    ) {

    }

    public static void submit(
            ItemStack itemStack,
            PoseStack poseStack,
            SubmitNodeCollector nodeCollector,
            int combinedLight,
            HumanoidArm side
    ) {
        if (!(itemStack.getItem() instanceof BlockItem blockItem)) {
            return;
        }
        if (side == HumanoidArm.LEFT) {
            poseStack.translate(-1, 0, 0);
        }
        Block block = blockItem.getBlock();
        BlockState blockState = block.defaultBlockState();
        for (BlockRenderConfiguration configuration : BLOCK_RENDER_CONFIGURATIONS) {
            if (configuration.shouldChoose().test(block)) {
                configuration.renderer.accept(new BlockSubmitContext(
                        blockState,
                        poseStack,
                        nodeCollector,
                        combinedLight,
                        side
                ));
                return;
            }
        }
    }

    private static BlockModelResolver locomotion$blockModelResolver;

    private static void submitSingleBlock(SubmitNodeCollector nodeCollector, PoseStack poseStack, BlockState blockState, int combinedLight) {
        if (blockState.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }
        if (locomotion$blockModelResolver == null) {
            locomotion$blockModelResolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
        }
        combinedLight = LightCoordsUtil.lightCoordsWithEmission(combinedLight, blockState.getLightEmission());
        BlockModelRenderState renderState = new BlockModelRenderState();
        locomotion$blockModelResolver.update(renderState, blockState, BlockDisplayContext.create());
        renderState.submit(poseStack, nodeCollector, combinedLight, OverlayTexture.NO_OVERLAY, 0);
    }

}
