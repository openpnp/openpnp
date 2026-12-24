package org.openpnp.gui.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openpnp.model.Configuration;
import org.openpnp.model.Placement;

public class CsvImporterTest {
    private List<Placement> read(Path dir, String csv) throws Exception {
        Configuration.initialize(dir.resolve(".openpnp").toFile());
        Configuration.get().load();
        Path file = Files.writeString(dir.resolve("placements.csv"), csv);
        return new ReferenceCsvImporter().parseFile(file.toFile(), true, false);
    }

    @Test
    public void testMixedCaseHeadersAndReferences(@TempDir Path dir) throws Exception {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            List<Placement> placements = read(dir,
                    "Designator,Value,Footprint,Ref-X(mil),Ref-Y(mil),Rotation\n"
                    + "fid1,Mark,SMD,100,200,0\n");
            assertEquals(1, placements.size());
            Placement placement = placements.get(0);
            assertEquals("fid1", placement.getId());
            assertEquals(Placement.Type.Fiducial, placement.getType());
            assertEquals(2.54, placement.getLocation().getX(), 0.0001);
            assertEquals(5.08, placement.getLocation().getY(), 0.0001);
        }
        finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void testFiducialRequiresADigitAfterThePrefix(@TempDir Path dir) throws Exception {
        List<Placement> placements = read(dir, "REF,VALUE,PACKAGE,X,Y,ROT\n"
                + "FID,Mark,SMD,1,2,0\nREF,Mark,SMD,3,4,0\nREF1,Mark,SMD,5,6,0\n");
        assertEquals(3, placements.size());
        assertEquals(Placement.Type.Placement, placements.get(0).getType());
        assertEquals(Placement.Type.Placement, placements.get(1).getType());
        assertEquals(Placement.Type.Fiducial, placements.get(2).getType());
    }
}
