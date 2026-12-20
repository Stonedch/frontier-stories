package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.client.ui.kit.window.ModalWindow;

import java.util.Locale;

import static frontierstories.client.localization.Localization.text;

abstract class SearchWindow extends ModalWindow {
    protected final Table toolbar;

    protected final TextField search;

    SearchWindow(UiStage stage, String title, String placeholder) {
        this(stage, title, placeholder, new Table());
    }

    private SearchWindow(UiStage stage, String title, String placeholder, Table toolbar) {
        super(stage, 430, text(title), toolbar);
        this.toolbar = toolbar;
        toolbar.defaults().growX().space(6);
        content.top().defaults().growX().space(6);
        search = new TextField("", stage.theme().textField);
        search.setMessageText(text(placeholder));
        search.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                refresh();
            }
        });
    }

    protected final void refresh() {
        content.clearChildren();
        populate(search.getText().strip().toLowerCase(Locale.ROOT));
        if (content.getChildren().size == 0) {
            content.add(new UiLabel(text("developer.empty"), stage.theme().title, Align.center)).height(34);
        }
        content.invalidateHierarchy();
        body.setScrollY(0);
        body.updateVisualScroll();
    }

    protected abstract void populate(String query);
}
