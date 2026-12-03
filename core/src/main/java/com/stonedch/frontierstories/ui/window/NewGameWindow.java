package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.data.prototype.NewGameOption;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.data.prototype.ScenarioPrototype;
import com.stonedch.frontierstories.data.prototype.SexPrototype;
import com.stonedch.frontierstories.data.prototype.StorytellerPrototype;
import com.stonedch.frontierstories.gameplay.NewGameSetup;
import com.stonedch.frontierstories.gameplay.SquadDraft;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.unit.UnitPortrait;
import com.stonedch.frontierstories.runtime.SessionRules;
import com.stonedch.frontierstories.ui.kit.UiStyle;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.button.UiSelectBox;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.text.UiTextField;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.kit.window.RgbColorEditor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class NewGameWindow extends FloatingWindow {
    private final UnitStatsSettings unitStats;
    private final Page storytellerPage;
    private final Page scenarioPage;
    private final Cell<Actor> optionsCell;
    private final UiButton back;
    private final UiButton next;
    private Page currentPage;
    private Page squadPage;
    private SquadEditor squadEditor;
    private ScenarioPrototype editedScenario;
    private float previousWidth;
    private float previousHeight;

    public NewGameWindow(UiStyle ui, Localization translations, List<StorytellerPrototype> storytellers,
                         List<ScenarioPrototype> scenarios, Consumer<NewGameSetup> startGame, UnitStatsSettings unitStats) {
        super(ui, translations, "");
        this.unitStats = unitStats;
        setModal(true);

        storytellerPage = createPage("storyteller.choose", storytellers);
        scenarioPage = createPage("scenario.choose", scenarios);
        currentPage = storytellerPage;
        optionsCell = getContentTable().add(storytellerPage.content()).grow().minSize(320f, 410f).prefWidth(560f);
        getContentTable().row();

        back = new UiButton(ui, "");
        back.padRight(16f);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (currentPage == storytellerPage) {
                    requestClose();
                } else {
                    showPage(currentPage == squadPage ? scenarioPage : storytellerPage);
                }
            }
        });
        next = new PrimaryButton(ui, "");
        next.padRight(16f);
        next.setDisabled(storytellerPage.group().getChecked() == null);
        next.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (currentPage == storytellerPage) {
                    showPage(scenarioPage);
                } else if (currentPage == scenarioPage) {
                    editSquad();
                } else if (currentPage == squadPage) {
                    var selected = storytellerPage.group().getChecked();
                    for (var option : storytellerPage.options()) {
                        if (option.name() == selected && option.prototype() instanceof StorytellerPrototype storyteller) {
                            startGame.accept(new NewGameSetup(new SessionRules(storyteller, editedScenario),
                                squadEditor.draft.snapshot()));
                            return;
                        }
                    }
                }
            }
        });
        var actions = new Table();
        actions.add(back).height(36f);
        actions.add(next).height(36f).spaceLeft(8f);
        getContentTable().add(actions).right().padTop(10f);
    }

    private Page createPage(String title, List<? extends NewGameOption> prototypes) {
        var palette = ui.palette();
        var font = ui.fonts().primary();
        var options = new ArrayList<Option>();
        var rows = new Table();
        rows.top();
        var group = new ButtonGroup<UiButton>();
        for (var prototype : prototypes) {
            var name = new UiButton(ui, "");
            var style = name.getStyle();
            style.checked = style.down;
            style.checkedFontColor = style.downFontColor;
            name.setDisabled(!prototype.enabled());
            if (prototype.enabled()) {
                group.add(name);
                if (prototype.defaultSelection()) {
                    name.setChecked(true);
                }
            }
            rows.add(name).growX().height(36f).row();

            var description = new UiLabel("", font, palette.mutedText);
            description.setWrap(true);
            rows.add(description).growX().pad(4f, 16f, 12f, 16f).row();
            options.add(new Option(prototype, name, description));
        }

        var pane = verticalScrollPane(rows);
        return new Page(title, pane, pane, group, options);
    }

    @Override
    public void open(Stage stage) {
        if (getStage() == null) {
            squadPage = null;
            squadEditor = null;
            editedScenario = null;
            showPage(storytellerPage);
        }
        super.open(stage);
        stage.setScrollFocus(currentPage.scrollFocus());
    }

    private void editSquad() {
        var selected = scenarioPage.group().getChecked();
        for (var option : scenarioPage.options()) {
            if (option.name() == selected && option.prototype() instanceof ScenarioPrototype scenario) {
                if (!scenario.equals(editedScenario)) {
                    squadEditor = new SquadEditor(new SquadDraft(scenario.squadSize(), RacePrototype.loadAll(),
                        SexPrototype.loadAll(), translations::get, unitStats), this::verticalScrollPane);
                    squadPage = new Page("squad.edit", squadEditor, squadEditor.detailsPane(), null, List.of());
                    editedScenario = scenario;
                }
                showPage(squadPage);
                return;
            }
        }
    }

    private void showPage(Page page) {
        boolean leavingSquad = currentPage != null && currentPage == squadPage && page != squadPage;
        boolean enteringSquad = page == squadPage && currentPage != squadPage;
        currentPage = page;
        optionsCell.setActor(page.content());
        optionsCell.minWidth(page == squadPage ? 660f : 320f);
        next.setDisabled(page != squadPage && page.group().getChecked() == null);
        updateLanguage();
        if (getStage() != null) {
            getStage().setKeyboardFocus(this);
            getStage().setScrollFocus(page.scrollFocus());
            if (enteringSquad) {
                previousWidth = getWidth();
                previousHeight = getHeight();
                resizeCentered(Math.max(previousWidth, 900f), Math.max(previousHeight, 640f));
            } else if (leavingSquad) {
                resizeCentered(previousWidth, previousHeight);
            }
        }
    }

    private void resizeCentered(float width, float height) {
        var stage = getStage();
        width = Math.min(width, stage.getWidth());
        height = Math.min(height, stage.getHeight());
        float x = MathUtils.clamp(getX() + (getWidth() - width) / 2f, 0f, stage.getWidth() - width);
        float y = MathUtils.clamp(getY() + (getHeight() - height) / 2f, 0f, stage.getHeight() - height);
        setBounds(x, y, width, height);
    }

    @Override
    protected void updateLanguage() {
        var localization = translations;
        getTitleLabel().setText(localization.get(currentPage.title()));
        for (var option : currentPage.options()) {
            option.name().setText(localization.get(option.prototype().name()));
            option.description().setText(localization.get(option.prototype().description()));
        }
        if (currentPage == squadPage) {
            squadEditor.refreshLanguage();
        }
        back.setText(localization.get(currentPage == storytellerPage ? "ui.cancel" : "ui.back"));
        next.setText(localization.get(currentPage == squadPage ? "ui.start" : "ui.next"));
    }

    private record Page(String title, Actor content, ScrollPane scrollFocus, ButtonGroup<UiButton> group,
                        List<Option> options) {}

    private record Option(NewGameOption prototype, UiButton name, UiLabel description) {}

    private final class SquadEditor extends Table {
        private final SquadDraft draft;
        private final List<Runnable> translationBindings = new ArrayList<>();
        private final List<Runnable> memberBindings = new ArrayList<>();
        private final List<Card> cards = new ArrayList<>();
        private final ButtonGroup<UiButton> rosterGroup = new ButtonGroup<>();
        private final DragAndDrop dragAndDrop = new DragAndDrop();
        private final Map<RacePrototype, List<UnitPortrait.Pixel>> portraits;
        private final ScrollPane detailsPane;
        private Slot selected = new Slot(false, 0);

        private SquadEditor(SquadDraft draft, Function<Actor, ScrollPane> scrollPane) {
            this.draft = draft;
            portraits = draft.races().stream().collect(Collectors.toUnmodifiableMap(Function.identity(),
                UnitPortrait::loadPixels));
            top().left();
            var roster = new Table();
            roster.top().left().defaults().minWidth(0f).growX().spaceBottom(6f);
            roster.add(label("squad.active")).row();
            for (int index = 0; index < draft.members().size(); index++) {
                addCard(roster, new Slot(false, index));
            }
            roster.add(label("squad.reserves")).padTop(12f).row();
            for (int index = 0; index < draft.reserves().size(); index++) {
                addCard(roster, new Slot(true, index));
            }

            var details = new Table();
            details.top().defaults().growX().spaceBottom(8f);
            details.add(button("squad.randomize", () -> {
                draft.reroll(member());
                refreshMember();
            })).height(34f).row();
            var preview = new SquadPortrait(portraits, this::member);
            preview.setName("squad.preview");
            details.add(preview).size(144f).center().row();

            var identity = fields();
            field(identity, "squad.species", raceInput());
            field(identity, "squad.sex", sexInput());
            field(identity, "squad.first_name", withRandom(input(member -> member.firstName(),
                value -> draft.setFirstName(member(), value)), () -> draft.rerollName(member(), true)));
            field(identity, "squad.last_name", withRandom(input(member -> member.lastName(),
                value -> draft.setLastName(member(), value)), () -> draft.rerollName(member(), false)));
            field(identity, "squad.nickname", input(member -> member.nickname(), value -> draft.setNickname(member(), value)));
            details.add(label("squad.identity")).row();
            details.add(identity).row();

            var appearance = fields();
            colorField(appearance, "squad.skin_color", member -> member.skin(), value -> draft.setSkin(member(), value),
                RacePrototype::skinColors);
            colorField(appearance, "squad.eye_color", member -> member.eyes(), value -> draft.setEyes(member(), value),
                RacePrototype::eyeColors);
            field(appearance, "squad.height", sizeInput(() -> member().height(), value -> draft.setHeight(member(), value)));
            field(appearance, "squad.width", sizeInput(() -> member().width(), value -> draft.setWidth(member(), value)));
            details.add(label("squad.appearance")).row();
            details.add(appearance).row();

            details.add(label("perks.title")).row();
            details.add(label("perks.name.eva")).row();
            details.add(spacewalkingInput()).row();

            var rosterPane = scrollPane.apply(roster);
            detailsPane = scrollPane.apply(details);
            focusOnHover(rosterPane);
            focusOnHover(detailsPane);
            add(rosterPane).width(212f).minHeight(0f).growY().padRight(16f);
            add(detailsPane).minSize(0f).grow();
            refreshLanguage();
            refreshMember();
        }

        private ScrollPane detailsPane() {
            return detailsPane;
        }

        private static void focusOnHover(ScrollPane pane) {
            pane.addListener(new InputListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    if (pointer == -1) {
                        event.getStage().setScrollFocus(pane);
                    }
                }
            });
        }

        private void refreshLanguage() {
            translationBindings.forEach(Runnable::run);
            refreshCards();
        }

        private <T> UiSelectBox<T> selectBox() {
            var palette = ui.palette();
            return new UiSelectBox<>(ui.fonts().primary(), palette, ui.drawables());
        }

        private UiSelectBox<Choice<RacePrototype>> raceInput() {
            UiSelectBox<Choice<RacePrototype>> races = selectBox();
            Runnable selectMemberRace = () -> races.setSelectedIndex(draft.races().indexOf(member().race()));
            translationBindings.add(() -> {
                var choices = new Array<Choice<RacePrototype>>();
                for (var race : draft.races()) {
                    choices.add(new Choice<>(race, text(race.name())));
                }
                races.setItems(choices);
                selectMemberRace.run();
            });
            memberBindings.add(selectMemberRace);
            onChange(races, () -> {
                draft.changeRace(member(), races.getSelected().prototype());
                refreshMember();
            });
            return races;
        }

        private UiSelectBox<Choice<SexPrototype>> sexInput() {
            UiSelectBox<Choice<SexPrototype>> sex = selectBox();
            Runnable updateChoices = () -> {
                var member = member();
                var compatible = draft.sexes(member.race());
                var choices = new Array<Choice<SexPrototype>>();
                for (var prototype : compatible) {
                    choices.add(new Choice<>(prototype, text(prototype.name())));
                }
                sex.setItems(choices);
                sex.setSelectedIndex(compatible.indexOf(member.sex()));
            };
            translationBindings.add(updateChoices);
            memberBindings.add(updateChoices);
            onChange(sex, () -> draft.changeSex(member(), sex.getSelected().prototype()));
            return sex;
        }

        private UiButton createCard(Slot slot) {
            var card = new UiButton(ui, member(slot).displayName());
            var style = card.getStyle();
            style.checked = style.down;
            style.checkedFontColor = style.downFontColor;
            card.getLabel().setEllipsis(true);
            card.getLabel().setAlignment(Align.left);
            card.getLabelCell().minWidth(0f).growX();
            card.pad(0f, 8f, 0f, 8f);
            card.add(new SquadPortrait(portraits, () -> member(slot))).size(40f);
            return card;
        }

        private void addCard(Table roster, Slot slot) {
            var card = createCard(slot);
            rosterGroup.add(card);
            onChange(card, () -> {
                if (card.isChecked()) {
                    select(slot);
                }
            });
            cards.add(new Card(slot, card));
            roster.add(card).height(44f).row();
            addDragAndDrop(card, slot);
        }

        private void addDragAndDrop(UiButton card, Slot slot) {
            dragAndDrop.addSource(new DragAndDrop.Source(card) {
                @Override
                public DragAndDrop.Payload dragStart(InputEvent event, float x, float y, int pointer) {
                    var payload = new DragAndDrop.Payload();
                    payload.setObject(slot);
                    var preview = createCard(slot);
                    preview.setChecked(card.isChecked());
                    preview.setSize(card.getWidth(), card.getHeight());
                    payload.setDragActor(preview);
                    return payload;
                }
            });
            dragAndDrop.addTarget(new DragAndDrop.Target(card) {
                @Override
                public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                    var from = (Slot) payload.getObject();
                    return !from.equals(slot) && (from.reserve() || slot.reserve());
                }

                @Override
                public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                    var from = (Slot) payload.getObject();
                    if (from.reserve() && slot.reserve()) {
                        draft.moveReserve(from.index(), slot.index());
                        selectCard(slot);
                    } else {
                        swap(from, slot);
                    }
                }
            });
        }

        private void swap(Slot from, Slot to) {
            Slot active = from.reserve() ? to : from;
            Slot reserve = from.reserve() ? from : to;
            draft.swap(active.index(), reserve.index());
            selectCard(active);
        }

        private void selectCard(Slot slot) {
            for (var card : cards) {
                if (card.slot().equals(slot)) {
                    card.button().setProgrammaticChangeEvents(false);
                    card.button().setChecked(true);
                    card.button().setProgrammaticChangeEvents(true);
                    break;
                }
            }
            select(slot);
        }

        private void select(Slot slot) {
            selected = slot;
            refreshMember();
        }

        private void refreshMember() {
            memberBindings.forEach(Runnable::run);
            refreshCards();
        }

        private void refreshCards() {
            for (var card : cards) {
                String name = member(card.slot()).displayName();
                card.button().setText(name.isEmpty() ? text("squad.member").formatted(card.slot().index() + 1) : name);
            }
        }

        SquadDraft.Member member() {
            return member(selected);
        }

        private SquadDraft.Member member(Slot slot) {
            return slot.reserve() ? draft.reserve(slot.index()) : draft.member(slot.index());
        }

        private Table fields() {
            var table = new Table();
            table.top().left().defaults().spaceBottom(5f);
            return table;
        }

        private void field(Table fields, String title, Actor input) {
            fields.add(label(title)).left().padRight(8f);
            fields.add(input).minWidth(0f).growX().height(34f).row();
        }

        private Table withRandom(Actor field, Runnable randomize) {
            var row = new Table();
            row.left();
            row.add(field).minWidth(0f).grow();
            row.add(button("squad.roll", () -> {
                randomize.run();
                memberBindings.forEach(Runnable::run);
                refreshCards();
            })).height(34f).padLeft(6f);
            return row;
        }

        private void colorField(Table fields, String title, Function<SquadDraft.Member, String> value, Consumer<String> setter,
                                Function<RacePrototype, List<String>> colors) {
            var currentColor = new Color();
            var swatch = button("", () -> {
                var editor = new RgbColorEditor(ui, translations, title, value.apply(member()), hex -> {
                    setter.accept(hex);
                    currentColor.set(Color.valueOf(hex));
                });
                editor.open(getStage());
            });
            swatch.setName(title);
            swatch.clearChildren();
            swatch.pad(4f);
            swatch.add(RgbColorEditor.swatch(ui, currentColor)).grow();
            memberBindings.add(() -> currentColor.set(Color.valueOf(value.apply(member()))));
            var row = withRandom(swatch, () -> {
                var alternatives = colors.apply(member().race()).stream()
                    .filter(color -> !color.equalsIgnoreCase(value.apply(member()))).toList();
                if (!alternatives.isEmpty()) {
                    setter.accept(alternatives.get(MathUtils.random(alternatives.size() - 1)));
                }
            });
            field(fields, title, row);
        }

        private Table sizeInput(IntSupplier get, IntConsumer set) {
            var row = new Table();
            var value = label("");
            var decrease = button("-", () -> setSize(get, set, -SquadDraft.SIZE_STEP));
            var increase = button("+", () -> setSize(get, set, SquadDraft.SIZE_STEP));
            memberBindings.add(() -> {
                int size = get.getAsInt();
                value.setText(size + "%");
                decrease.setDisabled(size <= SquadDraft.MIN_SIZE);
                increase.setDisabled(size >= SquadDraft.MAX_SIZE);
            });
            row.add(decrease).size(40f, 34f);
            row.add(value).minWidth(62f).padLeft(8f);
            row.add(increase).size(40f, 34f);
            row.left();
            return row;
        }

        private Table spacewalkingInput() {
            var row = new Table();
            row.left();
            var level = label("");
            var points = label("");
            var decrease = button("-", () -> changeSpacewalkingLevel(-1));
            var increase = button("+", () -> changeSpacewalkingLevel(1));
            Runnable refresh = () -> {
                int current = member().spacewalkingLevel();
                var stats = unitStats;
                int budget = stats.startingPoints;
                int remaining = budget - current;
                level.setText(Integer.toString(current));
                points.setText(text("perks.points_remaining").formatted(remaining, budget));
                decrease.setDisabled(current == 0);
                increase.setDisabled(current >= stats.startingLevelLimit());
            };
            memberBindings.add(refresh);
            translationBindings.add(refresh);
            row.add(decrease).size(34f, 28f);
            row.add(level).minWidth(34f).center();
            row.add(increase).size(34f, 28f).row();
            row.add(points).colspan(3).left().padTop(6f);
            return row;
        }

        private void changeSpacewalkingLevel(int delta) {
            draft.changeSpacewalkingLevel(member(), delta);
            memberBindings.forEach(Runnable::run);
        }

        private void setSize(IntSupplier get, IntConsumer set, int delta) {
            set.accept(get.getAsInt() + delta);
            memberBindings.forEach(Runnable::run);
        }

        private TextField input(Function<SquadDraft.Member, String> get, Consumer<String> set) {
            var field = new UiTextField(ui);
            field.setAlignment(Align.left);
            memberBindings.add(() -> field.setText(get.apply(member())));
            field.addListener(new FocusListener() {
                @Override
                public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                    if (!focused) {
                        field.setCursorPosition(0);
                    }
                }
            });
            onChange(field, () -> {
                set.accept(field.getText());
                refreshCards();
            });
            return field;
        }

        UiLabel label(String key) {
            var palette = ui.palette();
            var label = new UiLabel("", ui.fonts().primary(), palette.text);
            if (!key.isEmpty()) {
                translationBindings.add(() -> label.setText(text(key)));
            }
            return label;
        }

        UiButton button(String key, Runnable action) {
            var button = new UiButton(ui, "");
            button.padRight(12f);
            if (!key.isEmpty()) {
                translationBindings.add(() -> button.setText(text(key)));
            }
            onChange(button, action);
            return button;
        }

        String text(String key) {
            return translations.get(key);
        }

        private static void onChange(Actor actor, Runnable action) {
            actor.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor target) {
                    if (target == actor) {
                        action.run();
                    }
                }
            });
        }

        private record Slot(boolean reserve, int index) {}

        private record Card(Slot slot, UiButton button) {}

        private record Choice<T>(T prototype, String name) {
            @Override
            public String toString() {
                return name;
            }
        }

        private final class SquadPortrait extends Actor {
            private final Map<RacePrototype, List<UnitPortrait.Pixel>> portraits;
            private final Supplier<SquadDraft.Member> member;
            private final UnitPortrait portrait = new UnitPortrait(ui.drawables());

            SquadPortrait(Map<RacePrototype, List<UnitPortrait.Pixel>> portraits, Supplier<SquadDraft.Member> member) {
                this.portraits = portraits;
                this.member = member;
            }

            @Override
            public void draw(Batch batch, float parentAlpha) {
                var draft = member.get();
                portrait.draw(batch, portraits.get(draft.race()), draft.race(), draft.skin(), draft.eyes(),
                    draft.width(), draft.height(), getX(), getY(), getWidth(), getHeight(), parentAlpha);
            }
        }
    }
}
