package com.recipefinder.frameworks_drivers.persistence.json;

import java.io.IOException;
import java.nio.file.Path;

/** Writes JSON text to a target file. Implementations can provide alternate storage behavior. */
@FunctionalInterface
public interface JsonFileWriter {
    void write(Path target, String json) throws IOException;
}
