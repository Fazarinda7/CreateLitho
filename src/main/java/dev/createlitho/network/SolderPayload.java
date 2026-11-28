package dev.createlitho.network;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.solder.SolderingStationMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: all joints of the current soldering job are done, {@code burnt} of them were overheated. */
public record SolderPayload(int containerId, ResourceLocation recipe, int burnt) implements CustomPacketPayload {
    public static final Type<SolderPayload> TYPE = new Type<>(CreateLitho.id("solder"));
    public static final StreamCodec<FriendlyByteBuf, SolderPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SolderPayload::containerId,
            ResourceLocation.STREAM_CODEC, SolderPayload::recipe,
            ByteBufCodecs.VAR_INT, SolderPayload::burnt,
            SolderPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, SolderPayload::handle);
    }

    private static void handle(SolderPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player().containerMenu instanceof SolderingStationMenu menu && menu.containerId == p.containerId())
                menu.be.finishSoldering(ctx.player(), p.recipe(), p.burnt());
        });
    }
}
