package com.personaljournal;

import java.util.UUID;

/** One journal entry. Plain fields so Gson can read/write it directly. */
public final class Note {
    public String id = UUID.randomUUID().toString();
    public String title = "";
    public String body = "";
    public long created = System.currentTimeMillis();
    public long modified = created;
}
