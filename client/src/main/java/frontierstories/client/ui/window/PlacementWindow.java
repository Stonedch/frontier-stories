package frontierstories.client.ui.window;

import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.common.Identifier;
import frontierstories.common.simulation.TileMap.Cell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static frontierstories.client.localization.Localization.text;

public final class PlacementWindow extends SearchWindow {
    private final DeveloperInput tools;

    private final Map<Identifier, UiButton> prototypes = new LinkedHashMap<>();

    private final Map<Identifier, UiButton> tiles = new LinkedHashMap<>();

    private final UiButton prototypeTab;

    private final UiButton tileTab;

    private final UiButton erase;

    private final Table actions = new Table();

    private final Set<String> expanded = new HashSet<>();

    private final Set<String> collapsedMatches = new HashSet<>();

    private String lastQuery = "";

    private String prototypeQuery = "";

    private String tileQuery = "";

    private boolean showingTiles;

    public PlacementWindow(UiStage stage, DeveloperInput tools) {
        super(stage, "developer.placement", "developer.search");
        this.tools = tools;
        var theme = stage.theme();
        prototypeTab = new UiButton(text("developer.prototypes"), theme.accent, () -> select(false));
        tileTab = new UiButton(text("developer.tiles"), theme.accent, () -> select(true));
        var tabs = new ButtonGroup<UiButton>();
        tabs.add(prototypeTab);
        tabs.add(tileTab);
        var navigation = new Table();
        navigation.defaults().growX().uniformX().height(34).space(6);
        navigation.add(prototypeTab);
        navigation.add(tileTab);
        toolbar.add(navigation).row();
        toolbar.add(search).height(34).row();
        toolbar.add(actions).row();
        erase = new UiButton(text("developer.erase"), theme.warning, tools::toggleErase);
        erase.setProgrammaticChangeEvents(false);
        for (var id : tools.prototypes()) {
            expanded.add(id.namespace() + ":");
            var label = id.path().substring(id.path().lastIndexOf('/') + 1);
            var button = new UiButton(label, theme.accent, () -> tools.toggleSpawn(id));
            button.clearChildren();
            button.add(tools.preview(id)).size(32).padRight(6);
            button.getLabel().setEllipsis(true);
            button.add(button.getLabel()).minWidth(0).growX();
            button.setProgrammaticChangeEvents(false);
            prototypes.put(id, button);
        }
        for (var tile : tools.tiles()) {
            var id = tile.id();
            var button = new UiButton(id.path(), theme.accent, () -> tools.toggleTile(id));
            button.setProgrammaticChangeEvents(false);
            button.clearChildren();
            button.add(new Image(tools.preview(id, new Cell(0, 0)))).size(32).padRight(6);
            button.getLabel().setEllipsis(true);
            button.add(button.getLabel()).minWidth(0).growX();
            tiles.put(id, button);
        }
        refresh();
    }

    @Override
    public float getPrefHeight() {
        return getMaxHeight();
    }

    private void addBranches(List<Identifier> ids, String prefix, int depth, boolean searching) {
        var branches = new TreeMap<String, List<Identifier>>();
        char separator = depth == 0 ? ':' : '/';
        for (var id : ids) {
            var name = id.toString();
            int end = name.indexOf(separator, prefix.length());
            var label = name.substring(prefix.length(), end < 0 ? name.length() : end);
            branches.computeIfAbsent(label, key -> new ArrayList<>()).add(id);
        }
        for (var entry : branches.entrySet()) {
            var label = entry.getKey();
            var children = entry.getValue();
            var path = prefix + label;
            var first = children.getFirst();
            var prototype = first.toString().equals(path) ? prototypes.get(first) : null;
            int height = prototype == null ? 34 : 40;
            if (prototype != null) children.removeFirst();
            var row = new Table();
            var branch = path + separator;
            boolean open = searching ? !collapsedMatches.contains(branch) : expanded.contains(branch);
            if (!children.isEmpty()) {
                Runnable toggle = () -> {
                    var state = searching ? collapsedMatches : expanded;
                    if (!state.remove(branch)) state.add(branch);
                    float scroll = body.getScrollY();
                    refresh();
                    body.setScrollY(scroll);
                    body.updateVisualScroll();
                };
                row.add(new UiButton(open ? "-" : "+", stage.theme().primary, toggle)).size(32, 34).padRight(4);
                if (prototype == null) {
                    prototype = new UiButton(label, stage.theme().primary, toggle);
                }
            } else {
                row.add().width(36);
            }
            row.add(prototype).minWidth(0).growX().height(height);
            content.add(row).padLeft(depth * 18).row();
            if (open && !children.isEmpty()) {
                addBranches(children, branch, depth + 1, searching);
            }
        }
    }

    public void openPrototypes() {
        select(false);
        open();
    }

    public void openTiles() {
        select(true);
        open();
    }

    private void select(boolean showTiles) {
        if (showTiles ? !tools.tiling() : tools.prototype() == null) tools.cancel();
        if (showTiles == showingTiles) return;
        if (showingTiles) tileQuery = search.getText();
        else prototypeQuery = search.getText();
        showingTiles = showTiles;
        (showTiles ? tileTab : prototypeTab).setChecked(true);
        search.setMessageText(text(showTiles ? "developer.tileSearch" : "developer.search"));
        search.setText(showTiles ? tileQuery : prototypeQuery);
        actions.clearChildren();
        if (showTiles) actions.add(erase).growX().height(34);
        refresh();
    }

    @Override
    protected void populate(String query) {
        if (showingTiles) {
            tiles.forEach((id, button) -> {
                if (id.toString().toLowerCase(Locale.ROOT).contains(query)) {
                    content.add(button).minWidth(0).height(40).row();
                }
            });
            return;
        }
        if (!query.equals(lastQuery)) collapsedMatches.clear();
        lastQuery = query;
        var matches = prototypes.keySet().stream()
            .filter(id -> id.toString().toLowerCase(Locale.ROOT).contains(query)).toList();
        addBranches(matches, "", 0, !query.isEmpty());
    }

    @Override
    public void act(float delta) {
        var selected = showingTiles ? tools.tile() : tools.prototype();
        (showingTiles ? tiles : prototypes).forEach((id, button) -> button.setChecked(id.equals(selected)));
        erase.setChecked(tools.erasing());
        super.act(delta);
    }

    @Override
    public void requestClose() {
        if (tools.tiling() || tools.prototype() != null) tools.cancel();
        super.requestClose();
    }
}
