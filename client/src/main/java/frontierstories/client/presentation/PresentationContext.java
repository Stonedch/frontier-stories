package frontierstories.client.presentation;

import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.Objects;

public record PresentationContext(Viewport viewport) {
    public PresentationContext {
        Objects.requireNonNull(viewport, "viewport");
    }
}
