package org.openpnp.vision.pipeline.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.prefs.Preferences;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTextPane;
import javax.swing.JToolBar;
import javax.swing.SwingConstants;

import org.opencv.core.KeyPoint;
import org.opencv.core.Mat;
import org.opencv.core.RotatedRect;
import org.openpnp.Translations;
import org.openpnp.gui.components.CameraView;
import org.openpnp.gui.components.CameraView.RenderingQuality;
import org.openpnp.gui.components.CameraView.ZoomSensitivity;
import org.openpnp.gui.support.Icons;
import org.openpnp.model.LengthUnit;
import org.openpnp.model.Location;
import org.openpnp.spi.Camera;
import org.openpnp.util.OpenCvUtils;
import org.openpnp.vision.pipeline.CvStage;
import org.openpnp.vision.pipeline.CvStage.Result;
import org.openpnp.vision.pipeline.CvStage.Result.Circle;
import org.pmw.tinylog.Logger;

public class ResultsPanel extends JPanel {
    private static final String PREF_ZOOM_INCREMENT = "CamerView.zoomIncrement";
    private static final String PREF_RENDERING_QUALITY = "CamerView.renderingQuality";
    private static final double DEFAULT_ZOOM_INCREMENT = CameraView.zoomIncrements.get(ZoomSensitivity.Medium);
    private Preferences cameraViewPrefs = Preferences.userNodeForPackage(CameraView.class);
    private static final double MIN_ZOOM = 1.0d;
    private static final double MAX_ZOOM = 64d;
    private static final double ZOOM_EPSILON = 0.00001d;

    private final CvPipelineEditor editor;

    private CvStage selectedStage;
    private CvStage pinnedStage;

    private Robot robot;
    
    private boolean displayTrueColors = true;
    
    public ResultsPanel(CvPipelineEditor editor) {
        this.editor = editor;
        
        try {
            robot = new Robot();
        }
        catch (Exception e) {
            
        }

        JSplitPane splitPane = new JSplitPane();
        splitPane.setContinuousLayout(true);
        splitPane.setOrientation(JSplitPane.VERTICAL_SPLIT);

        setLayout(new BorderLayout(0, 0));

        JPanel headerPanel = new JPanel();
        add(headerPanel, BorderLayout.NORTH);
        headerPanel.setLayout(new BorderLayout(0, 0));

        resultStageNameLabel = new JLabel("New label");
        headerPanel.add(resultStageNameLabel, BorderLayout.NORTH);
        resultStageNameLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel panel = new JPanel();
        headerPanel.add(panel, BorderLayout.SOUTH);

        JToolBar toolBar = new JToolBar();
        panel.add(toolBar);

        JButton firstResultButton = new JButton(firstResultAction);
        firstResultButton.setHideActionText(true);
        toolBar.add(firstResultButton);

        JButton previousResultButton = new JButton(previousResultAction);
        previousResultButton.setHideActionText(true);
        toolBar.add(previousResultButton);

        JButton nextResultButton = new JButton(nextResultAction);
        toolBar.add(nextResultButton);

        JButton lastResultButton = new JButton(lastResultAction);
        lastResultButton.setHideActionText(true);
        toolBar.add(lastResultButton);

        toolBar.addSeparator();

        JButton pinResultButton = new JButton(pinResultAction);
        pinResultButton.setHideActionText(true);
        toolBar.add(pinResultButton);
        
        JSeparator separator = new JSeparator();
        separator.setOrientation(SwingConstants.VERTICAL);
        toolBar.add(separator);
        
        JButton colorResultButton = new JButton(colorResultAction);
        colorResultButton.setHideActionText(true);
        toolBar.add(colorResultButton);
        
        toolBar.addSeparator();
        
        JButton zoomOutButton = new JButton(zoomOutAction);
        zoomOutButton.setHideActionText(true);
        toolBar.add(zoomOutButton);

        JButton zoomInButton = new JButton(zoomInAction);
        zoomInButton.setHideActionText(true);
        toolBar.add(zoomInButton);

        JPanel modelPanel = new JPanel();
        modelPanel.setLayout(new BorderLayout(0, 0));

        modelTextPane = new JTextPane();
        modelPanel.add(new JScrollPane(modelTextPane));

        add(splitPane, BorderLayout.CENTER);
        splitPane.setRightComponent(modelPanel);
        splitPane.setDividerLocation(200);

        JPanel panel_1 = new JPanel();
        panel_1.setLayout(new BorderLayout(0, 0));

        matView = new MatView();
        panel_1.add(matView, BorderLayout.CENTER);
        splitPane.setLeftComponent(panel_1);

        JLabel matStatusLabel = new JLabel(" ");
        panel_1.add(matStatusLabel, BorderLayout.SOUTH);
        
        matView.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Color color = robot.getPixelColor(e.getXOnScreen(), e.getYOnScreen());
                float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
                Point p = matView.scalePoint(e.getPoint());
                Object model = getModelAtPoint(p);
                if (model != null) {
                    matStatusLabel.setText(model.toString());
                }
                else {
                    LengthUnit lengthUnit = selectedStage != null ? selectedStage.getLengthUnit() : null;
                    String auxCoords = "";
                    if (lengthUnit != null) {
                        // the stage defines its proper LengthUnit 
                        BufferedImage image = matView.getImage();
                        if (image != null) {
                            Camera camera = (Camera) editor.getPipeline().getProperty("camera");
                            if (camera != null) {
                                // convert camera (pixels) to stage units 
                                Location unitsPerPixel = camera.getUnitsPerPixelAtZ()
                                        .convertToUnits(lengthUnit);
                                Location mouseLocation = unitsPerPixel.multiply(p.x-image.getWidth()/2, -p.y+image.getHeight()/2, 0, 0);
                                auxCoords = String.format(" (%f, %f %s)", mouseLocation.getX(), mouseLocation.getY(), lengthUnit.getShortName()); 
                            }
                        }
                    }
                    
                    matStatusLabel.setText(String.format(
                            Translations.getString("CvPipelineEditor.Status.PixelInfo"), //$NON-NLS-1$
                            color.getRed(),
                            color.getGreen(),
                            color.getBlue(),
                            (int) (255.999 * hsb[0]),
                            (int) (255.999 * hsb[1]),
                            (int) (255.999 * hsb[2]),
                            p.x, 
                            p.y,
                            auxCoords));
                }
            }
        });

        matView.addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                int modifiers = e.getModifiersEx();
                boolean ctrlDown = (modifiers & InputEvent.CTRL_DOWN_MASK) != 0;
                if (!ctrlDown) { // Scroll wheel without Ctrl changes the zoom factor
                    zoomPreviewImage(-1.0 * e.getPreciseWheelRotation());
                }
            }
        });
        
        addHierarchyListener(new HierarchyListener() {
            @Override
            public void hierarchyChanged(HierarchyEvent e) {
                splitPane.setDividerLocation(0.8);
            }
        });
        
        updateZoomActions();
    }

    private void zoomPreviewImage(double zoomClicks) {
        BufferedImage image = matView.getImage();
        if (image != null) {
            Camera camera = (Camera) editor.getPipeline().getProperty("camera");
            if (camera != null) {
                // Get the zoom increment and rendering quality settings for the source camera
                String zoomIncrementPrefKey = PREF_ZOOM_INCREMENT + "." + camera.getId();
                String qualityRenderingPrefKey = PREF_RENDERING_QUALITY + "." + camera.getId();
                RenderingQuality renderingQuality = RenderingQuality.Low;
                try {
                    renderingQuality = RenderingQuality.valueOf(cameraViewPrefs.get(qualityRenderingPrefKey, RenderingQuality.Low.toString()));
                }
                catch (Exception ex) {
                    // ignore errors
                }
                
                double zoomIncPerMouseWheelTick = cameraViewPrefs.getDouble(zoomIncrementPrefKey, DEFAULT_ZOOM_INCREMENT);
                double zoomInc = Math.max(zoomIncPerMouseWheelTick,
                        // When best-scale is selected, we can only zoom by integers
                        renderingQuality == RenderingQuality.BestScale ? 2.0 : 0);

                double zoom = matView.getZoom();
                
                // When best-scale is selected, make sure we start from an integer
                if (renderingQuality == RenderingQuality.BestScale) {
                    zoom = Math.round(zoom);
                }
                
                zoom = zoom * Math.pow(zoomInc, zoomClicks);
                if (zoom <= MIN_ZOOM + ZOOM_EPSILON) {
                    zoom = MIN_ZOOM;
                }
                else if (zoom >= MAX_ZOOM - ZOOM_EPSILON) {
                    zoom = MAX_ZOOM;
                }
                matView.setZoom(zoom);
                matView.repaint();
                updateZoomActions();
            }
        }
    }
    
    private void updateZoomActions() {
        double zoom = matView.getZoom();
        zoomOutAction.setEnabled(Math.abs(zoom - MIN_ZOOM) > ZOOM_EPSILON);
        zoomInAction.setEnabled(Math.abs(zoom - MAX_ZOOM) > ZOOM_EPSILON);
    }
    
    public void refresh() {
        List<CvStage> stages = editor.getPipeline().getStages();
        // If there are no stages we can't have anything selected, so clear it.
        if (stages.isEmpty()) {
            selectedStage = null;
            pinnedStage = null;
        }
        // Otherwise if nothing is selected or if the previously selected stage is no longer in the
        // pipeline replace the selection with the first stage.
        else if (selectedStage == null || !stages.contains(selectedStage)) {
            selectedStage = stages.get(0);
            pinnedStage = null;
        }
        else if (!stages.contains(pinnedStage)) {
            pinnedStage = null;
        }
        updateAllEverything();
    }

    public void setSelectedStage(CvStage stage) {
        this.selectedStage = stage;
        updateAllEverything();
    }

    private void updateAllEverything() {
        List<CvStage> stages = editor.getPipeline().getStages();

        CvStage displayStage = (pinnedStage != null) ? pinnedStage : selectedStage;

        Result result = null;
        Mat image = null;
        Object model = null;
        if (displayStage != null) {
            result = editor.getPipeline().getResult(displayStage);
            if (result != null) {
                try {
                    if (result.image != null) {
                        image = result.image.clone();
                        if (displayTrueColors) {
                            image = OpenCvUtils.toRGB(image, result.colorSpace);
                        }
                    }
                }
                catch (Exception e) {
                    Logger.error(e);
                    Logger.error("The offending pipeline is:");
                    String pipelineStr;
                    try {
                        pipelineStr = "\n" + editor.getPipeline().toXmlString();
                    }
                    catch (Exception ex) {
                        pipelineStr = "Unavailable due to " + ex.toString();
                    }
                    Logger.error(pipelineStr);
                }
                model = result.model;
            }
        }

        if (model instanceof List) {
            String s = "";
            for (Object o : ((List) model)) {
                if (o != null) {
                    s += o.toString();
                }
                s += "\n";
            }
            modelTextPane.setText(s);
        }
        else {
            modelTextPane.setText(model == null ? "" : model.toString());
        }
        matView.setMat(image);
        if (image != null) {
            image.release();
        }
        resultStageNameLabel.setText(result == null || displayStage == null ? ""
                : (displayStage.getName() + " ( " + (result.processingTimeNs / 1000000.0)
                        + " ms / " + (editor.getPipeline().getTotalProcessingTimeNs() / 1000000.0) + " ms)"));

        if (selectedStage == null) {
            firstResultAction.setEnabled(false);
            previousResultAction.setEnabled(false);
            nextResultAction.setEnabled(false);
            lastResultAction.setEnabled(false);
        }
        else {
            int index = stages.indexOf(displayStage);
            firstResultAction.setEnabled(index > 0);
            previousResultAction.setEnabled(index > 0);
            nextResultAction.setEnabled(index < stages.size() - 1);
            lastResultAction.setEnabled(index < stages.size() - 1);
        }
    }

    /**
     * Determine if there is a model at the given point in the image and if one can be found,
     * return it. 
     * @param p
     * @return
     */
    private Object getModelAtPoint(Point p) {
        List<CvStage> stages = editor.getPipeline().getStages();

        CvStage displayStage = (pinnedStage != null) ? pinnedStage : selectedStage;

        Result result = null;
        Mat image = null;
        Object model = null;
        if (displayStage != null) {
            result = editor.getPipeline().getResult(displayStage);
            if (result != null) {
                image = result.image;
                model = result.model;
            }
        }

        if (model instanceof List) {
            for (Object o : (List) model) {
                if (isModelAtPoint(o, p)) {
                    return o;
                }
            }
        }
        else {
            if (isModelAtPoint(model, p)) {
                return model;
            }
        }
        return null;
    }
    
    private boolean isModelAtPoint(Object model, Point p) {
        if (model instanceof RotatedRect) {
            RotatedRect r = (RotatedRect) model;
            if (Math.abs(p.x - r.center.x) < 5 && Math.abs(p.y - r.center.y) < 5) {
                return true;
            }
        }
        else if (model instanceof KeyPoint) {
            KeyPoint kp = (KeyPoint) model;
            if (Math.abs(p.x - kp.pt.x) < 5 && Math.abs(p.y - kp.pt.y) < 5) {
                return true;
            }
        }
        else if (model instanceof Circle) {
            Circle c = (Circle) model;
            if (Math.abs(p.x - c.x) < 5 && Math.abs(p.y - c.y) < 5) {
                return true;
            }
        }
        return false;
    }

    public final Action firstResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.navigateFirst);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.FirstStage.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            List<CvStage> stages = editor.getPipeline().getStages();
            CvStage newStage = stages.get(0);
            if (pinnedStage != null) {
                pinnedStage = newStage;
            }
            else {
                selectedStage = newStage;
            }
            updateAllEverything();
        }
    };

    public final Action previousResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.navigatePrevious);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.PreviousStage.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            List<CvStage> stages = editor.getPipeline().getStages();
            CvStage oldStage = (pinnedStage != null) ? pinnedStage : selectedStage;
            int index = stages.indexOf(oldStage);
            CvStage newStage = stages.get(index - 1);
            if (pinnedStage != null) {
                pinnedStage = newStage;
            }
            else {
                selectedStage = newStage;
            }
            updateAllEverything();
        }
    };

    public final Action nextResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.navigateNext);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.NextStage.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            List<CvStage> stages = editor.getPipeline().getStages();
            CvStage oldStage = (pinnedStage != null) ? pinnedStage : selectedStage;
            int index = stages.indexOf(oldStage);
            CvStage newStage = stages.get(index + 1);
            if (pinnedStage != null) {
                pinnedStage = newStage;
            }
            else {
                selectedStage = newStage;
            }
            updateAllEverything();
        }
    };

    public final Action lastResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.navigateLast);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.LastStage.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            List<CvStage> stages = editor.getPipeline().getStages();
            CvStage newStage = stages.get(stages.size() - 1);
            if (pinnedStage != null) {
                pinnedStage = newStage;
            }
            else {
                selectedStage = newStage;
            }
            updateAllEverything();
        }
    };

    public final Action pinResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.pinDisabled);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.PinStage.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            if (pinnedStage == null) {
                pinnedStage = selectedStage;
                putValue(SMALL_ICON, Icons.pinEnabled);
            }
            else {
                pinnedStage = null;
                putValue(SMALL_ICON, Icons.pinDisabled);

                updateAllEverything();
            }
        }
    };

    public final Action colorResultAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.colorTrue);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.TrueColor.Description")); //$NON-NLS-1$
        }

        @Override
        public void actionPerformed(ActionEvent arg0) {
            if (displayTrueColors) {
                displayTrueColors = false;
                putValue(SMALL_ICON, Icons.colorFalse);
                putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.BgrColor.Description")); //$NON-NLS-1$
            }
            else {
                displayTrueColors = true;
                putValue(SMALL_ICON, Icons.colorTrue);
                putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.TrueColor.Description")); //$NON-NLS-1$
            }
            updateAllEverything();
        }
    };

    public final Action zoomOutAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.magnifyMinus);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.ZoomOut.Description")); //$NON-NLS-1$
        }

        public void actionPerformed(ActionEvent arg0) {
            zoomPreviewImage(-1.0);
        };
    };

    public final Action zoomInAction = new AbstractAction() {
        {
            putValue(SMALL_ICON, Icons.magnifyPlus);
            putValue(NAME, "");
            putValue(SHORT_DESCRIPTION, Translations.getString("CvPipelineEditor.Action.ZoomIn.Description")); //$NON-NLS-1$
        }

        public void actionPerformed(ActionEvent arg0) {
            zoomPreviewImage(1.0);
        };
    };

    private JTextPane modelTextPane;
    private JLabel resultStageNameLabel;
    private MatView matView;
}
