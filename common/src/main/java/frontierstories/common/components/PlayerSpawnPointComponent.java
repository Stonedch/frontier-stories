package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;
import frontierstories.common.simulation.Scenario;

import java.util.function.Consumer;

public record PlayerSpawnPointComponent(String scenario) implements Component {
    static Consumer<Entity> define(ComponentForm form, PlayerSpawnPointComponent initial) {
        var choices = Scenario.load().stream().map(Scenario::name).toList();
        var scenario = form.select("scenario", initial == null ? choices.getFirst() : initial.scenario(), choices, name -> name);
        return entity -> entity.add(new PlayerSpawnPointComponent(scenario.value()));
    }
}
