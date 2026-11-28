package com.stonedch.frontierstories.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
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
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.data.prototype.NewGameOption;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.data.prototype.ScenarioPrototype;
import com.stonedch.frontierstories.data.prototype.SexPrototype;
import com.stonedch.frontierstories.data.prototype.StorytellerPrototype;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.PrimaryButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.button.UiSelectBox;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;
import com.stonedch.frontierstories.ui.kit.window.FloatingWindow;
import com.stonedch.frontierstories.ui.kit.window.RgbColorEditor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class NewGameWindow extends FloatingWindow {
    private final Page storytellerPage;
    private final Page scenarioPage;
    private final Cell<Actor> optionsCell;
    private final Cell<UiButton> nextCell;
    private final UiButton back;
    private final UiButton next;
    private Page currentPage;
    private Page squadPage;
    private SquadEditor squadEditor;
    private ScenarioPrototype editedScenario;
    private float previousWidth;
    private float previousHeight;

    public NewGameWindow(List<StorytellerPrototype> storytellers, List<ScenarioPrototype> scenarios) {
        super("");
        setModal(true);

        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        storytellerPage = createPage("storyteller.choose", storytellers);
        scenarioPage = createPage("scenario.choose", scenarios);
        currentPage = storytellerPage;
        optionsCell = getContentTable().add(storytellerPage.content()).grow().minSize(320f, 410f).prefWidth(560f);
        getContentTable().row();

        back = new UiButton("", font, palette, drawables);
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
        next = new PrimaryButton("", font, palette, drawables);
        next.padRight(16f);
        next.setDisabled(storytellerPage.group().getChecked() == null);
        next.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (currentPage == storytellerPage) {
                    showPage(scenarioPage);
                } else if (currentPage == scenarioPage) {
                    editSquad();
                }
            }
        });
        var actions = new Table();
        actions.add(back).height(36f);
        nextCell = actions.add(next).height(36f).spaceLeft(8f);
        getContentTable().add(actions).right().padTop(10f);
    }

    private Page createPage(String title, List<? extends NewGameOption> prototypes) {
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var options = new ArrayList<Option>();
        var rows = new Table();
        rows.top();
        var group = new ButtonGroup<UiButton>();
        for (var prototype : prototypes) {
            var name = new UiButton("", font, palette, drawables);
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
                    squadEditor = new SquadEditor(new SquadDraft(scenario.squadSize()), this::verticalScrollPane);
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
        nextCell.setActor(page == squadPage ? null : next);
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
        var localization = Localization.getInstance();
        getTitleLabel().setText(localization.get(currentPage.title()));
        for (var option : currentPage.options()) {
            option.name().setText(localization.get(option.prototype().name()));
            option.description().setText(localization.get(option.prototype().description()));
        }
        if (currentPage == squadPage) {
            squadEditor.refreshLanguage();
        }
        back.setText(localization.get(currentPage == storytellerPage ? "ui.cancel" : "ui.back"));
        next.setText(localization.get("ui.next"));
    }

    private record Page(String title, Actor content, ScrollPane scrollFocus, ButtonGroup<UiButton> group,
                        List<Option> options) {}

    private record Option(NewGameOption prototype, UiButton name, UiLabel description) {}

    private static final class SquadEditor extends Table {
        private final SquadDraft draft;
        private final List<Runnable> translations = new ArrayList<>();
        private final List<Runnable> memberBindings = new ArrayList<>();
        private final List<Card> cards = new ArrayList<>();
        private final ButtonGroup<UiButton> rosterGroup = new ButtonGroup<>();
        private final DragAndDrop dragAndDrop = new DragAndDrop();
        private final Map<RacePrototype, List<SquadPortrait.Pixel>> portraits;
        private final ScrollPane detailsPane;
        private Slot selected = new Slot(false, 0);

        private SquadEditor(SquadDraft draft, Function<Actor, ScrollPane> scrollPane) {
            this.draft = draft;
            portraits = draft.races().stream().collect(Collectors.toUnmodifiableMap(Function.identity(),
                SquadPortrait::loadPixels));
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
            field(identity, "squad.first_name", withRandom(input(member -> member.firstName,
                value -> member().firstName = value), () -> draft.rerollName(member(), true)));
            field(identity, "squad.last_name", withRandom(input(member -> member.lastName,
                value -> member().lastName = value), () -> draft.rerollName(member(), false)));
            field(identity, "squad.nickname", input(member -> member.nickname, value -> member().nickname = value));
            details.add(label("squad.identity")).row();
            details.add(identity).row();

            var appearance = fields();
            colorField(appearance, "squad.skin_color", member -> member.skin, value -> member().skin = value,
                RacePrototype::skinColors);
            colorField(appearance, "squad.eye_color", member -> member.eyes, value -> member().eyes = value,
                RacePrototype::eyeColors);
            field(appearance, "squad.height", sizeInput(() -> member().height, value -> member().height = value));
            field(appearance, "squad.width", sizeInput(() -> member().width, value -> member().width = value));
            details.add(label("squad.appearance")).row();
            details.add(appearance).row();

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
            translations.forEach(Runnable::run);
            refreshCards();
        }

        private <T> UiSelectBox<T> selectBox() {
            var palette = SettingsLoader.getInstance().palette;
            return new UiSelectBox<>(UiFonts.getInstance().primary(), palette, UiDrawables.getInstance());
        }

        private UiSelectBox<Choice<RacePrototype>> raceInput() {
            UiSelectBox<Choice<RacePrototype>> races = selectBox();
            Runnable selectMemberRace = () -> races.setSelectedIndex(draft.races().indexOf(member().race()));
            translations.add(() -> {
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
            translations.add(updateChoices);
            memberBindings.add(updateChoices);
            onChange(sex, () -> draft.changeSex(member(), sex.getSelected().prototype()));
            return sex;
        }

        private UiButton createCard(Slot slot) {
            var palette = SettingsLoader.getInstance().palette;
            var card = new UiButton(member(slot).displayName(), UiFonts.getInstance().primary(), palette,
                UiDrawables.getInstance());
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
                var editor = new RgbColorEditor(title, value.apply(member()), hex -> {
                    setter.accept(hex);
                    currentColor.set(Color.valueOf(hex));
                });
                editor.open(getStage());
            });
            swatch.setName(title);
            swatch.clearChildren();
            swatch.pad(4f);
            swatch.add(RgbColorEditor.swatch(currentColor)).grow();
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

        private void setSize(IntSupplier get, IntConsumer set, int delta) {
            set.accept(MathUtils.clamp(get.getAsInt() + delta, SquadDraft.MIN_SIZE, SquadDraft.MAX_SIZE));
            memberBindings.forEach(Runnable::run);
        }

        private TextField input(Function<SquadDraft.Member, String> get, Consumer<String> set) {
            var palette = SettingsLoader.getInstance().palette;
            var drawables = UiDrawables.getInstance();
            var background = new FramedDrawable(drawables, palette.surface, palette.border);
            background.setLeftWidth(8f);
            background.setRightWidth(8f);
            var cursor = new FramedDrawable(drawables, palette.text, palette.text);
            cursor.setMinWidth(2f);
            var selection = new FramedDrawable(drawables, palette.border, palette.border);
            var style = new TextField.TextFieldStyle(UiFonts.getInstance().primary(), new Color(palette.text), cursor,
                selection, background);
            var field = new TextField("", style);
            field.setAlignment(Align.left);
            field.setMaxLength(48);
            field.setProgrammaticChangeEvents(false);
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
            var palette = SettingsLoader.getInstance().palette;
            var label = new UiLabel("", UiFonts.getInstance().primary(), palette.text);
            if (!key.isEmpty()) {
                translations.add(() -> label.setText(text(key)));
            }
            return label;
        }

        UiButton button(String key, Runnable action) {
            var palette = SettingsLoader.getInstance().palette;
            var button = new UiButton("", UiFonts.getInstance().primary(), palette, UiDrawables.getInstance());
            button.padRight(12f);
            if (!key.isEmpty()) {
                translations.add(() -> button.setText(text(key)));
            }
            onChange(button, action);
            return button;
        }

        String text(String key) {
            return Localization.getInstance().get(key);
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

        private static final class SquadPortrait extends Actor {
            private static final int FRAME_SIZE = 32;
            private final Map<RacePrototype, List<Pixel>> portraits;
            private final Supplier<SquadDraft.Member> member;
            private final UiDrawables drawables = UiDrawables.getInstance();
            private final Color skin = new Color();
            private final Color eyes = new Color();
            private final Color shaded = new Color();
            private String skinHex;
            private String eyeHex;

            SquadPortrait(Map<RacePrototype, List<Pixel>> portraits, Supplier<SquadDraft.Member> member) {
                this.portraits = portraits;
                this.member = member;
            }

            static List<Pixel> loadPixels(RacePrototype race) {
                var sheet = new Pixmap(Gdx.files.classpath(race.portrait()));
                try {
                    var pixels = new ArrayList<Pixel>();
                    var color = new Color();
                    int defaultEyes = Color.rgba8888(Color.valueOf(race.defaultEyes()));
                    float skinLight = luminance(Color.valueOf(race.defaultSkin()));
                    for (int y = 0; y < FRAME_SIZE; y++) {
                        for (int x = 0; x < FRAME_SIZE; x++) {
                            int rgba = sheet.getPixel(x, y);
                            Color.rgba8888ToColor(color, rgba);
                            if (color.a > 0f) {
                                float shade = color.r > color.g && color.g > color.b
                                    ? Math.min(1f, luminance(color) / skinLight) : -1f;
                                pixels.add(new Pixel(x, FRAME_SIZE - 1 - y, color.cpy(), rgba == defaultEyes, shade));
                            }
                        }
                    }
                    return List.copyOf(pixels);
                } finally {
                    sheet.dispose();
                }
            }

            @Override
            public void draw(Batch batch, float parentAlpha) {
                var draft = member.get();
                if (!draft.skin.equals(skinHex)) {
                    skinHex = draft.skin;
                    skin.set(Color.valueOf(skinHex));
                }
                if (!draft.eyes.equals(eyeHex)) {
                    eyeHex = draft.eyes;
                    eyes.set(Color.valueOf(eyeHex));
                }
                boolean tintSkin = !draft.race().defaultSkin().equalsIgnoreCase(skinHex);
                float scale = Math.min(getWidth(), getHeight()) / (FRAME_SIZE * 1.25f);
                float width = scale * draft.width / 100f;
                float height = scale * draft.height / 100f;
                float left = getX() + (getWidth() - FRAME_SIZE * width) / 2f;
                float bottom = getY() + (getHeight() - FRAME_SIZE * height) / 2f;
                for (var pixel : portraits.get(draft.race())) {
                    Color color = pixel.color();
                    if (pixel.eye()) {
                        color = eyes;
                    } else if (tintSkin && pixel.shade() >= 0f) {
                        shaded.set(skin.r * pixel.shade(), skin.g * pixel.shade(), skin.b * pixel.shade(), color.a);
                        color = shaded;
                    }
                    drawables.rectangle(batch, left + pixel.x() * width, bottom + pixel.y() * height,
                        width, height, color, parentAlpha);
                }
            }

            private static float luminance(Color color) {
                return 0.2126f * color.r + 0.7152f * color.g + 0.0722f * color.b;
            }

            record Pixel(int x, int y, Color color, boolean eye, float shade) {}
        }
    }

    private static final class SquadDraft {
        public static final int MIN_SIZE = 75;
        public static final int MAX_SIZE = 125;
        public static final int SIZE_STEP = 5;
        private static final int RESERVE_COUNT = 5;

        private final List<Member> members = new ArrayList<>();
        private final List<Member> reserves = new ArrayList<>();
        private final List<RacePrototype> races;
        private final Map<RacePrototype, List<SexPrototype>> sexesByRace = new HashMap<>();

        private SquadDraft(int size) {
            if (size < 1) {
                throw new IllegalArgumentException("Squad size must be positive");
            }
            races = RacePrototype.loadAll();
            var sexes = new HashMap<String, SexPrototype>();
            for (var sex : SexPrototype.loadAll()) {
                sexes.put(sex.id(), sex);
            }
            for (var race : races) {
                if (race.sexes().isEmpty()) {
                    throw new IllegalArgumentException("No sex prototypes available for race: " + race.id());
                }
                var available = new ArrayList<SexPrototype>();
                for (String id : race.sexes()) {
                    var sex = sexes.get(id);
                    if (sex == null || available.contains(sex)) {
                        throw new IllegalArgumentException("Unknown or duplicate sex for race " + race.id() + ": " + id);
                    }
                    available.add(sex);
                }
                sexesByRace.put(race, List.copyOf(available));
            }
            for (int index = 0; index < size; index++) {
                members.add(createMember(false));
            }
            for (int index = 0; index < RESERVE_COUNT; index++) {
                reserves.add(createMember(true));
            }
        }

        public List<Member> members() {
            return List.copyOf(members);
        }

        public List<RacePrototype> races() {
            return races;
        }

        public List<SexPrototype> sexes(RacePrototype race) {
            return sexesByRace.get(race);
        }

        public void changeRace(Member member, RacePrototype race) {
            if (!race.equals(member.race())) {
                member.race = race;
                member.skin = race.defaultSkin();
                member.eyes = race.defaultEyes();
            }
            var compatible = sexes(race);
            if (member.sex == null || !compatible.contains(member.sex)) {
                member.sex = compatible.getFirst();
            }
        }

        public void changeSex(Member member, SexPrototype sex) {
            if (sexes(member.race()).contains(sex)) {
                member.sex = sex;
            }
        }

        public List<Member> reserves() {
            return List.copyOf(reserves);
        }

        public Member member(int index) {
            return members.get(index);
        }

        public Member reserve(int index) {
            return reserves.get(index);
        }

        public void swap(int member, int reserve) {
            reserves.set(reserve, members.set(member, reserves.get(reserve)));
        }

        public void moveReserve(int from, int to) {
            reserves.add(to, reserves.remove(from));
        }

        public void reroll(Member member) {
            var previousSex = member.sex();
            var alternatives = races.stream().filter(race -> !race.equals(member.race())).toList();
            if (!alternatives.isEmpty()) {
                changeRace(member, pick(alternatives));
            }
            var otherSexes = sexes(member.race()).stream().filter(sex -> !sex.equals(previousSex)).toList();
            if (!otherSexes.isEmpty()) {
                member.sex = pick(otherSexes);
            }
            randomizeAppearanceAndNames(member);
        }

        private void randomizeAppearanceAndNames(Member member) {
            rerollName(member, true);
            rerollName(member, false);
            member.nickname = "";
            member.skin = pick(member.race().skinColors());
            member.eyes = pick(member.race().eyeColors());
            member.height = 100;
            member.width = 100;
        }

        public void rerollName(Member member, boolean first) {
            var names = first ? member.race().firstNames() : member.race().lastNames();
            if (first) {
                member.firstName = pickName(names, true, member.firstName);
            } else {
                member.lastName = pickName(names, false, member.lastName);
            }
        }

        private Member createMember(boolean randomAppearance) {
            var member = new Member();
            changeRace(member, randomAppearance ? pick(races) : races.getFirst());
            if (randomAppearance) {
                member.sex = pick(sexes(member.race()));
                randomizeAppearanceAndNames(member);
            } else {
                rerollName(member, true);
                rerollName(member, false);
            }
            return member;
        }

        private String pickName(List<String> keys, boolean first, String current) {
            var localization = Localization.getInstance();
            var available = new ArrayList<>(keys.stream().map(localization::get).distinct().toList());
            for (var roster : List.of(members, reserves)) {
                for (var member : roster) {
                    available.remove(first ? member.firstName : member.lastName);
                }
            }
            available.remove(current);
            return available.isEmpty() ? current : pick(available);
        }

        private static <T> T pick(List<T> values) {
            return values.get(ThreadLocalRandom.current().nextInt(values.size()));
        }

        public static final class Member {
            public String firstName = "";
            public String lastName = "";
            public String nickname = "";
            public String skin;
            public String eyes;
            public int height = 100;
            public int width = 100;
            private SexPrototype sex;
            private RacePrototype race;

            private Member() {}

            public RacePrototype race() {
                return race;
            }

            public SexPrototype sex() {
                return sex;
            }

            public String displayName() {
                return nickname.isBlank() ? (firstName.strip() + " " + lastName.strip()).strip() : nickname.strip();
            }
        }
    }
}
