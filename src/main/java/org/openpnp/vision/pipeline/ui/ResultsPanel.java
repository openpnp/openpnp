package org.openpnp.vision.pipeline.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.JToolBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.opencv.core.KeyPoint;
import org.opencv.core.Mat;
import org.opencv.core.RotatedRect;
import org.openpnp.Translations;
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

        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BorderLayout(0, 0));
        panel_1.add(statusPanel, BorderLayout.SOUTH);

        JLabel matStatusLabel = new JLabel(" ");
        statusPanel.add(matStatusLabel, BorderLayout.NORTH);

        JPanel clickedPixelPanel = new JPanel();
        clickedPixelPanel.setLayout(new BorderLayout(4, 0));
        statusPanel.add(clickedPixelPanel, BorderLayout.SOUTH);

        clickedPixelPanel.add(new JLabel(Translations.getString("CvPipelineEditor.Status.ClickedPixel")), //$NON-NLS-1$
                BorderLayout.WEST);

        JTextField clickedPixelTextField = new JTextField();
        clickedPixelTextField.setEditable(false);
        clickedPixelTextField.setToolTipText(
                Translations.getString("CvPipelineEditor.Status.ClickedPixel.ToolTip")); //$NON-NLS-1$
        clickedPixelPanel.add(clickedPixelTextField, BorderLayout.CENTER);

        matView.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Point p = matView.scalePoint(e.getPoint());
                Object model = getModelAtPoint(p);
                if (model != null) {
                    matStatusLabel.setText(model.toString());
                }
                else {
                    matStatusLabel.setText(describePixel(e));
                }
            }
        });

        matView.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    clickedPixelTextField.setText(describePixel(e));
                    clickedPixelTextField.setCaretPosition(0);
                }
            }
        });

        addHierarchyListener(new HierarchyListener() {
            @Override
            public void hierarchyChanged(HierarchyEvent e) {
                splitPane.setDividerLocation(0.8);
            }
        });
    }

    /**
     * Describe the color and position of the pixel under the mouse, as shown in the status line.
     */
    private String describePixel(MouseEvent e) {
        Color color = robot.getPixelColor(e.getXOnScreen(), e.getYOnScreen());
        float[] hsb = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        Point p = matView.scalePoint(e.getPoint());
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

        return String.format(
                Translations.getString("CvPipelineEditor.Status.PixelInfo"), //$NON-NLS-1$
                color.getRed(),
                color.getGreen(),
                color.getBlue(),
                (int) (255.999 * hsb[0]),
                (int) (255.999 * hsb[1]),
                (int) (255.999 * hsb[2]),
                p.x, 
                p.y,
                auxCoords);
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

    private JTextPane modelTextPane;
    private JLabel resultStageNameLabel;
    private MatView matView;
}
