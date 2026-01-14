package xyz.haubaka.plugin;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.SavedMovementStates;
import com.hypixel.hytale.protocol.packets.player.SetMovementStates;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;


public class FlyCommand extends AbstractPlayerCommand {

    private final String pluginName;
    private final String pluginVersion;

    private static final String PERMISSION = "flycommand.toggle";

    private static final Message MESSAGE_FLY_ENABLED = Message.raw("Flight mode enabled!");
    private static final Message MESSAGE_FLY_DISABLED = Message.raw("Flight mode disabled!");
    private static final Message MESSAGE_FLY_NO_PERMISSION = Message.raw("You don't have permission to perform this command!");
    private static final Message MESSAGE_FLY_PLAYER_ONLY = Message.raw("You must be player to perform this command!");

    private static final Set<UUID> flyingPlayers = new HashSet<>();


    public FlyCommand(String pluginName, String pluginVersion) {
        super("fly", "[ " + pluginName + "] Toggle fly mode.\nVersion: " + pluginVersion + "\n\nWarning: Fall damage may occur while you are in Adventure mode!");
        this.pluginName = pluginName;
        this.pluginVersion = pluginVersion;
        this.requirePermission(PERMISSION);
    }

    @Override
    protected void execute(
            @Nonnull CommandContext context,
            @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> ref,
            @Nonnull PlayerRef playerRef,
            @Nonnull World world
    ) {
        if (!context.isPlayer()) {
            context.sendMessage(MESSAGE_FLY_PLAYER_ONLY);
            return;
        }
        CommandSender sender = context.sender();
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(MESSAGE_FLY_NO_PERMISSION);
            return;
        }
        // get player component
        Player playerComponent = store.getComponent(ref, Player.getComponentType());
        if (playerComponent == null) {
            return;
        }

        // get movement manager component
        MovementManager movementManager = store.getComponent(ref, MovementManager.getComponentType());
        if (movementManager == null) {
            return;
        }

        // get uuid component
        UUIDComponent uuidComponent = store.getComponent(ref, UUIDComponent.getComponentType());
        if (uuidComponent == null) {
            return;
        }

        MovementSettings settings = movementManager.getSettings();
        UUID uuid = uuidComponent.getUuid();

        if (flyingPlayers.contains(uuid)) {
            settings.canFly = false;

            movementManager.update(playerRef.getPacketHandler());

            // stop fyling
            MovementStatesComponent movementStatesComponent = store.getComponent(ref, MovementStatesComponent.getComponentType());
            if (movementStatesComponent != null) {
                MovementStates movementStates = movementStatesComponent.getMovementStates();
                movementStates.flying = false;

                SavedMovementStates savedStates = new SavedMovementStates(false);
                SetMovementStates packet = new SetMovementStates(savedStates);
                playerRef.getPacketHandler().writeNoCache(packet);
            }

            flyingPlayers.remove(uuid);
            sender.sendMessage(MESSAGE_FLY_DISABLED);
        } else {
            settings.canFly = true;

            movementManager.update(playerRef.getPacketHandler());
            flyingPlayers.add(uuid);
            sender.sendMessage(MESSAGE_FLY_ENABLED);
        }
    }

    @Override
    protected boolean canGeneratePermission() {
        return false;
    }
}