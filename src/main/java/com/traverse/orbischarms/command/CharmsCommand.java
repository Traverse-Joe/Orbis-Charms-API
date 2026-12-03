package com.traverse.orbischarms.command;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.ui.CharmsPage;

public class CharmsCommand extends AbstractPlayerCommand {

    public CharmsCommand() {
        super("charms", "Open your charm slots");
        addAliases("charm");
        requireNoPermission();
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref,
                           PlayerRef playerRef, World world) {
        if (!CharmsPage.open(store, ref))
            context.sendMessage(Message.raw("Your charm slots aren't available yet."));
    }
}
