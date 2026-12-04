package frontierstories.client.audio.background;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.List;

public class MusicPlaylist {
    private static final String PLAYLIST_PATH = "/data/audio/playlist.json";

    private MusicPlaylist() {
    }

    public static List<Track> load() {
        var input = MusicPlaylist.class.getResourceAsStream(PLAYLIST_PATH);
        if (input == null) {
            throw new IllegalArgumentException("Playlist resource not found: " + PLAYLIST_PATH);
        }
        var playlist = new JsonReader().parse(input);
        if (!playlist.isArray()) {
            throw new IllegalArgumentException(PLAYLIST_PATH + " must contain an array of tracks");
        }
        var tracks = new ArrayList<Track>(playlist.size);
        for (var entry : playlist) {
            tracks.add(new Track(readTrackField(entry, "title"), readTrackField(entry, "path")));
        }
        return List.copyOf(tracks);
    }

    private static String readTrackField(JsonValue entry, String field) {
        var value = entry.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw new IllegalArgumentException("Expected a non-empty track " + field + " in " + PLAYLIST_PATH);
        }
        return value.asString();
    }

    public record Track(String title, String path) {
    }
}
