package org.openpnp.gui.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openpnp.model.Abstract2DLocatable.Side;
import org.openpnp.model.Configuration;
import org.openpnp.model.Placement;

public class KicadPosImporterTest {
    private List<Placement> read(Path dir, String text) throws Exception {
        Configuration.initialize(dir.resolve(".openpnp").toFile());
        Configuration.get().load();
        Path file = Files.writeString(dir.resolve("parts.pos"), text);
        return KicadPosImporter.parseFile(file.toFile(), Side.Top, false, false, false);
    }

    @Test
    public void readsHeaderAfterByteOrderMark(@TempDir Path dir) throws Exception {
        List<Placement> placements = read(dir, "\uFEFF# Ref Val Package PosX PosY Rot Side\r\n"
                + "C1 100u SMD 128.9050 -52.0700 0.0 top\r\n");
        assertEquals(1, placements.size());
        assertEquals("C1", placements.get(0).getId());
        assertEquals(128.905, placements.get(0).getLocation().getX(), 0.0001);
    }

    @Test
    public void readsFirstReferenceWithoutHeader(@TempDir Path dir) throws Exception {
        List<Placement> placements = read(dir, "\uFEFFC2 100u SMD 1.0 2.0 90.0 top\n");
        assertEquals("C2", placements.get(0).getId());
    }

    @Test
    public void reportsMalformedRowWithFileAndLine(@TempDir Path dir) throws Exception {
        IOException error = assertThrows(IOException.class,
                () -> read(dir, "# Header\n\nC1 100u SMD 1.0 2.0 0.0 top\nbad row\n"));
        assertTrue(error.getMessage().contains("parts.pos"));
        assertTrue(error.getMessage().contains("4"));
        Files.delete(dir.resolve("parts.pos"));
    }
}
