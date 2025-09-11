package snw.mods.dftg202510;

import org.jetbrains.annotations.Nullable;
import snw.rfm.api.game.pack.GamePack;
import snw.rfm.api.game.pack.IGamePackMeta;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;

public enum PlaceholderGamePack implements GamePack {
    INSTANCE
    ;

    @Override
    public IGamePackMeta getMeta() {
        throw new UnsupportedOperationException();
    }

    @Override
    public @Nullable URL getResourceURL(String s) {
        throw new UnsupportedOperationException();
    }

    @Override
    public @Nullable InputStream getResource(String s) {
        throw new UnsupportedOperationException();
    }
}
