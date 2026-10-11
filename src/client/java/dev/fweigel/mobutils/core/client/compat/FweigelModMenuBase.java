package dev.fweigel.mobutils.core.client.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Function;

/**
 * Base class for a mod's ModMenu integration. Subclasses pass their config screen
 * factory and are declared as the mod's {@code "modmenu"} entrypoint. ModMenu is
 * optional (compile-only dependency), so this class loads only when ModMenu is installed.
 */
public abstract class FweigelModMenuBase implements ModMenuApi {

    private final Function<Screen, Screen> screenFactory;

    protected FweigelModMenuBase(Function<Screen, Screen> screenFactory) {
        this.screenFactory = screenFactory;
    }

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screenFactory::apply;
    }
}
