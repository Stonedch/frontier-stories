package com.stonedch.frontierstories.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.SerializationException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class SaveStore {
    private final Path directory;

    public SaveStore(Path directory) {
        this.directory = directory;
    }

    public JsonValue read(String name) throws IOException {
        Path file = resolve(name);
        try {
            JsonValue document = new JsonReader().parse(Files.readString(file));
            if (document == null || !document.isObject()) {
                throw new IOException("Expected a JSON object in " + file);
            }
            return document;
        } catch (NoSuchFileException exception) {
            return null;
        } catch (SerializationException exception) {
            throw new IOException("Invalid JSON in " + file, exception);
        }
    }

    public void write(String name, JsonValue document) throws IOException {
        Path file = resolve(name);
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, name + "-", ".tmp");
        try {
            Files.writeString(temporary, document.prettyPrint(JsonWriter.OutputType.json, 100) + "\n");
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path resolve(String name) {
        if (!name.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid save name: " + name);
        }
        return directory.resolve(name + ".json");
    }
}
