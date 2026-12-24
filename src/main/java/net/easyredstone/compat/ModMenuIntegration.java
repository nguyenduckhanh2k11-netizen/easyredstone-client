package net.easyredstone.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.easyredstone.gui.ClientControlScreen;

/**
 * Optional ModMenu entrypoint. Only loaded by Fabric when ModMenu is installed.
 */
public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ClientControlScreen::new;
    }
}
