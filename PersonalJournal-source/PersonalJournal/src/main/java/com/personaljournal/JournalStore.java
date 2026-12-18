package com.personaljournal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Local-only JSON storage: <minecraft>/config/personal_journal/notes.json
 * Writes are atomic (temp file + move) and the previous file is kept as notes.json.bak.
 * Nothing in this class touches the network.
 */
public final class JournalStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static JournalStore instance;

    private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("personal_journal");
    private final Path file = dir.resolve("notes.json");
    private final List<Note> notes = new ArrayList<>();
    private final AtomicInteger inFlight = new AtomicInteger();
    private volatile boolean failed;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PersonalJournal-IO");
        t.setDaemon(true);
        return t;
    });

    public static synchronized JournalStore get() {
        if (instance == null) {
            instance = new JournalStore();
            instance.load();
        }
        return instance;
    }

    public List<Note> notes() { return notes; }
    public boolean isSaving() { return inFlight.get() > 0; }
    public boolean hasFailed() { return failed; }

    public Note create() {
        Note n = new Note();
        notes.add(0, n);
        return n;
    }

    public void remove(Note n) { notes.remove(n); }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            JsonElement root = JsonParser.parseString(text);
            JsonArray arr = root.isJsonObject() ? root.getAsJsonObject().getAsJsonArray("notes") : root.getAsJsonArray();
            for (JsonElement e : arr) {
                Note n = GSON.fromJson(e, Note.class);
                if (n == null) continue;
                if (n.id == null) n.id = java.util.UUID.randomUUID().toString();
                if (n.title == null) n.title = "";
                if (n.body == null) n.body = "";
                notes.add(n);
            }
        } catch (Exception ex) {
            // Never overwrite a file we could not read: move it aside first.
            try {
                Files.move(file, dir.resolve("notes.corrupt-" + System.currentTimeMillis() + ".json"));
            } catch (IOException ignored) { }
            notes.clear();
        }
    }

    /** Snapshot now (on the caller's thread), write on the IO thread. */
    public void save() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        JsonArray arr = new JsonArray();
        for (Note n : notes) arr.add(GSON.toJsonTree(n));
        root.add("notes", arr);
        final String json = GSON.toJson(root);
        inFlight.incrementAndGet();
        io.execute(() -> {
            try {
                Files.createDirectories(dir);
                Path tmp = dir.resolve("notes.json.tmp");
                Files.writeString(tmp, json, StandardCharsets.UTF_8);
                if (Files.exists(file)) {
                    Files.copy(file, dir.resolve("notes.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                }
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
                failed = false;
            } catch (Exception e) {
                failed = true;
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    /** Called when the game closes so the last write finishes. */
    public void shutdown() {
        io.shutdown();
        try { io.awaitTermination(5, TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
    }
}
