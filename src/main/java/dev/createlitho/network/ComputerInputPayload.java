package dev.createlitho.network;

import dev.createlitho.CreateLitho;
import dev.createlitho.computer.peripheral.KeyboardMenu;
import dev.createlitho.computer.peripheral.MouseMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: input events from the wired peripherals (keyboard text, mouse movement). */
public record ComputerInputPayload(int containerId, int kind, String text, int dx, int dy) implements CustomPacketPayload {
    public static final int KIND_KEYBOARD = 0;
    public static final int KIND_MOUSE = 1;

    public static final Type<ComputerInputPayload> TYPE = new Type<>(CreateLitho.id("computer_input"));
    public static final StreamCodec<FriendlyByteBuf, ComputerInputPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComputerInputPayload::containerId,
            ByteBufCodecs.VAR_INT, ComputerInputPayload::kind,
            net.minecraft.network.codec.StreamCodecs.STRING, ComputerInputPayload::text,
            ByteBufCodecs.VAR_INT, ComputerInputPayload::dx,
            ByteBufCodecs.VAR_INT, ComputerInputPayload::dy,
            ComputerInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, ComputerInputPayload::handle);
    }

    private static void handle(ComputerInputPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (p.kind() == KIND_KEYBOARD && ctx.player().containerMenu instanceof KeyboardMenu menu
                    && menu.containerId() == p.containerId()) {
                menu.setText(p.text());
                menu.send();
            }
            if (p.kind() == KIND_MOUSE && ctx.player().containerMenu instanceof MouseMenu menu
                    && menu.containerId() == p.containerId())
                menu.move(p.dx(), p.dy());
        });
    }
}
