package andesite.fixes.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEdit;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlan;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlanner;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.ChainInteractionFailedException;
import com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Bits 'n' Bobs: a cogwheel added to a chain at a spot marked red was placed for free.
 * The packet places the block first and forgets to take it back when the planner refuses. Without a plan it does take it back.
 * Bits 'n' Bobs issue 182.
 */
@Pseudo
@Mixin(targets = "com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket", remap = false)
abstract class ChainEditMixin {
    @Shadow private List<PathedCogwheelNode> buildChainGeometry(PlacingCogwheelChain chain) throws ChainInteractionFailedException { throw new AssertionError(); }

    @Redirect(method = "handle", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlanner;plan(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEdit;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlan;"))
    private CogwheelChainPartialEditInsertionPlan andesite_fixes$noPlanNoBlock(CogwheelChain chain, CogwheelChainPartialEdit edit, BlockPos pos, BlockState state) {
        try {
            return CogwheelChainPartialEditInsertionPlanner.plan(chain, edit, pos, state);
        } catch (ChainInteractionFailedException refused) {
            return null;
        }
    }

    @Redirect(method = "handle", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/network/packets/from_client/PartialEditCogwheelChainPacket;buildChainGeometry(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/PlacingCogwheelChain;)Ljava/util/List;"))
    private List<PathedCogwheelNode> andesite_fixes$noPathNoBlock(PartialEditCogwheelChainPacket self, PlacingCogwheelChain chain) {
        try {
            return buildChainGeometry(chain);
        } catch (ChainInteractionFailedException refused) {
            return null;
        }
    }
}
