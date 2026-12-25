/*
 * Copyright (C) 2011 Jason von Nieda <jason@vonnieda.org>
 * 
 * This file is part of OpenPnP.
 * 
 * OpenPnP is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 * 
 * OpenPnP is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License along with OpenPnP. If not, see
 * <http://www.gnu.org/licenses/>.
 * 
 * For more information about OpenPnP visit http://openpnp.org
 */

package org.openpnp.gui.importer;

import java.awt.Frame;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.openpnp.Translations;
import org.openpnp.model.Board;
import org.openpnp.model.Abstract2DLocatable.Side;
import org.openpnp.model.Configuration;
import org.openpnp.model.LengthUnit;
import org.openpnp.model.Location;
import org.openpnp.model.Package;
import org.openpnp.model.Part;
import org.openpnp.model.Placement;

@SuppressWarnings("serial")
public class KicadPosImporter implements BoardImporter {
    private final static String NAME = "KiCAD .pos"; //$NON-NLS-1$
    final static String DESCRIPTION = Translations.getString("KicadPosImporter.Importer.Description"); //$NON-NLS-1$

    Board board;
    File topFile;
    File bottomFile;

    @Override
    public String getImporterName() {
        return NAME;
    }

    @Override
    public String getImporterDescription() {
        return DESCRIPTION;
    }

    /**
     * @wbp.parser.entryPoint
     */
    @Override
    public Board importBoard(Frame parent) throws Exception {
        KicadPosImporterDialog dlg = new KicadPosImporterDialog(this, parent);
        dlg.setVisible(true);
        return board;
    }

    static List<Placement> parseFile(File file, Side side, boolean assignParts,  boolean createMissingParts, 
    		boolean useOnlyValueAsPartId)
            throws Exception {
        try (LineNumberReader reader = new LineNumberReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            return readPlacements(reader, file.getName(), side, assignParts, createMissingParts,
                    useOnlyValueAsPartId);
        }
    }

    private static List<Placement> readPlacements(LineNumberReader reader, String filename, Side side,
            boolean assignParts, boolean createMissingParts, boolean useOnlyValueAsPartId) throws Exception {
        ArrayList<Placement> placements = new ArrayList<>();
        String line;

        // See:
        // http://bazaar.launchpad.net/~kicad-product-committers/kicad/product/view/head:/pcbnew/exporters/gen_modules_placefile.cpp
        // ### Module positions - created on Tue 25 Mar 2014 03:42:43 PM PDT ###
        // ### Printed by Pcbnew version pcbnew (2014-01-24 BZR 4632)-product
        // ## Unit = mm, Angle = deg.
        // ## Side : F.Cu
        // # Ref Val Package PosX PosY Rot Side
        // C1 100u Capacitors_SMD:c 128.9050 -52.0700 0.0 F.Cu
        // C2 100u Capacitors_SMD:c 93.3450 -77.4700 180.0 F.Cu
        // C3 100u Capacitors_SMD:c 67.9450 -77.4700 180.0 F.Cu

        Pattern pattern = Pattern.compile(
                "(\\S+)\\s+(.*?)\\s+(.*?)\\s+(-?\\d+\\.\\d+)\\s+(-?\\d+\\.\\d+)\\s+(-?\\d+\\.\\d+)\\s(.*?)"); //$NON-NLS-1$

        while ((line = reader.readLine()) != null) {
            // An optional UTF-8 BOM can precede the header or the first reference.
            if (reader.getLineNumber() == 1 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            line = line.trim();
            if (line.length() == 0 || line.charAt(0) == '#') {
                continue;
            }

            Matcher matcher = pattern.matcher(line);
            if (!matcher.matches()) {
                throw new IOException(String.format("Invalid KiCad placement in %s at line %d", //$NON-NLS-1$
                        filename, reader.getLineNumber()));
            }

            String placementId = matcher.group(1);
            String partValue = matcher.group(2);
            String pkgName = matcher.group(3);
            double placementX = Double.parseDouble(matcher.group(4));
            double placementY = Double.parseDouble(matcher.group(5));
            double placementRotation = Double.parseDouble(matcher.group(6));
            String placementLayer = matcher.group(7);

            if (placementLayer.contains("bottom")) { //$NON-NLS-1$
            	/* With the board origin set to the lower left, KiCad exports the position
            	 * for the bottom parts with negative X position. The negative number is the distance from the
            	 * 'right border' if the board is turned around with the original origin now on the right lower side.
            	 * In order to work with the 'new' bottom coordinate and origin system, the X value has to be inverted.
            	 * See https://github.com/openpnp/openpnp/wiki/Board-Locations
            	 * */
            	placementX = -placementX;
            	/* Bottom parts need to be rotated, KiCad exports the rotation of the part as 'looking through the board' 
            	 * If the part is at 45 degrees, it needs to be mirrored for the bottom side on the 90 degree axis
            	 */
            	placementRotation = 180-placementRotation;
            }
            if (placementRotation==-0.0) { /* KiCad might report the rotation as -0.0 which does not make much sense, fixing this */
            	placementRotation = 0.0;
            }

            Placement placement = new Placement(placementId);
            placement.setLocation(new Location(LengthUnit.Millimeters, placementX, placementY, 0,
                    placementRotation));
            Configuration cfg = Configuration.get();
            if (cfg != null && assignParts) {
                String partId;
                if(useOnlyValueAsPartId == true) {
                	partId = partValue;
                }else {
                	partId = pkgName + "-" + partValue; //$NON-NLS-1$
                }
                Part part = cfg.getPart(partId);
                if (part != null) {
                    placement.setPart(part);
                } else if (createMissingParts) {
                    part = new Part(partId);
                    Package pkg = cfg.getPackage(pkgName);
                    if (pkg == null) {
                        pkg = new Package(pkgName);
                        cfg.addPackage(pkg);
                    }
                    part.setPackage(pkg);
                    cfg.addPart(part);
                    placement.setPart(part);
                }
            }

            placement.setSide(side);
            placements.add(placement);
        }
        return placements;
    }
}
