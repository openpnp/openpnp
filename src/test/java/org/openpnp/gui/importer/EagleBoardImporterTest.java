package org.openpnp.gui.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

public class EagleBoardImporterTest {
    @Test
    public void creamFrameUsesMillimetersForBothUnitSpellings() {
        assertEquals(0.127, EagleBoardImporter.parseCreamFrame("0.127mm"), 1e-10);
        assertEquals(0.127, EagleBoardImporter.parseCreamFrame("5mil"), 1e-10);
        assertEquals(0.254, EagleBoardImporter.parseCreamFrame("10 MIL"), 1e-10);
        assertEquals(0, EagleBoardImporter.parseCreamFrame("0mm"), 1e-10);
    }

    @Test
    public void creamFrameRequiresEagleUnits() {
        assertThrows(IllegalArgumentException.class, () -> EagleBoardImporter.parseCreamFrame("5"));
        assertThrows(IllegalArgumentException.class, () -> EagleBoardImporter.parseCreamFrame("5cm"));
    }
}
