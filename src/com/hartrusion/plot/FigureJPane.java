/*
 * The MIT License
 *
 * Copyright 2025 Viktor Alexander Hartung.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package com.hartrusion.plot;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.beans.BeanProperty;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/**
 * A Swing JPanel class that is used to hold multiple axes objects. It can hold
 * manually added axes (the simplest version is one axes here) or a set of axes
 * for a subplot or a chart matrix arrangement.
 * <p>
 * Contrary to the matlab figure, this extends a panel and can therefore be used
 * as a drawing area on any GUI. If you use NetBeans GUI builder, just drag and
 * drop the class onto your GUI.
 *
 * @author Viktor Alexander Hartung
 */
public class FigureJPane extends JComponent implements Figure {

    /**
     * A list containing all axes that are included in this figure panel.
     */
    private final List<AbstractAxes> axes = new ArrayList<>();

    /**
     * A list containing all legends that are included in this figure panel.
     */
    private final List<Legend> legends = new ArrayList<>();

    /**
     * Reference to a subplot manager, holding some information about the axes
     * placements and so on.
     */
    private SubPlot subPlot;

    /**
     * Arrangement of several ChartRecorder objects in a grid, which is null if
     * none is used. It is the counterpart of the subplot, which only arranges
     * Axes objects.
     */
    private ChartMatrix chartMatrix;

    /**
     * Theme of the figure, or null as long as none was applied.
     */
    private Theme theme = null;

    private int yRulers = 1;

    private int[] subplotLayout = {0, 0};

    private int[] chartMatrixLayout = {0, 0};

    private Rectangle selectionRect = null;
    private Point leftDragStart = null;
    private Point rightDragStart = null;

    private AbstractAxes activeAxes = null;

    /**
     * X cursor whose handle is dragged with the left mouse button, or null if
     * no cursor is dragged. While it is set, a left drag moves the cursor
     * instead of drawing a zoom rectangle.
     */
    private XCursor draggedXCursor = null;

    /**
     * Maximum distance in pixels between the press and the release of the
     * left mouse button in both directions which still counts as a click,
     * so that a slightly shaking hand does not prevent a click.
     */
    private static final int CLICK_TOLERANCE = 3;

    /**
     * The background renderer, null when in classic mode.
     */
    private PaintThreadManager renderer = null;
    private boolean threadedRendering = false;

    private boolean forcePaint = false;

    public FigureJPane() {
        axes.add(new Axes()); // construct the default axes

        // Add a mouse adapter for interacting with the mouse.
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                activeAxes = getAxes(e.getX(), e.getY());
                if (activeAxes == null) {
                    return;
                }

                // left mouse button: zoom rectangle start
                // right mouse button: start dragging from this point
                if (e.getButton() == MouseEvent.BUTTON1) {
                    // A press on the handle of an x cursor starts dragging
                    // the cursor instead of a zoom rectangle.
                    draggedXCursor = activeAxes.findXCursorHandle(
                            e.getX(), e.getY());
                    if (draggedXCursor != null) {
                        return;
                    }
                    // Linke Taste => Zoom-Rechteck Start
                    leftDragStart = e.getPoint();
                    selectionRect = new Rectangle(e.getX(), e.getY(), 0, 0);
                } else if (e.getButton() == MouseEvent.BUTTON3) {
                    rightDragStart = e.getPoint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (activeAxes == null) {
                    leftDragStart = null;
                    rightDragStart = null;
                    selectionRect = null;
                    return;
                }

                if (e.getButton() == MouseEvent.BUTTON1) {
                    if (draggedXCursor != null) {
                        draggedXCursor = null;
                        return;
                    }
                    // A release near the press position is a click, which
                    // is passed to the cursor mode of the axes. Only the
                    // overlay changes, so the rendered image is reused.
                    if (leftDragStart != null
                            && Math.abs(e.getX() - leftDragStart.x)
                            <= CLICK_TOLERANCE
                            && Math.abs(e.getY() - leftDragStart.y)
                            <= CLICK_TOLERANCE) {
                        activeAxes.handleCursorClick(
                                leftDragStart.x, leftDragStart.y);
                        selectionRect = null;
                        leftDragStart = null;
                        repaint();
                        return;
                    }
                    // Apply the zoom for the selected rectange on mouse release
                    if (selectionRect != null
                            && selectionRect.width > 5
                            && selectionRect.height > 5) {
                        activeAxes.applyZoomBox(
                                selectionRect.x,
                                selectionRect.y,
                                selectionRect.x + selectionRect.width,
                                selectionRect.y + selectionRect.height
                        );
                    }
                    selectionRect = null;
                    leftDragStart = null;
                    forcePaint = true;
                    repaint();
                } else if (e.getButton() == MouseEvent.BUTTON3) {
                    // stop dragging
                    rightDragStart = null;
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (activeAxes == null) {
                    return;
                }

                // Move a grabbed x cursor. Only the overlay is painted
                // again, so the lines are not rendered while dragging.
                if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK)
                        != 0 && draggedXCursor != null) {
                    activeAxes.moveXCursor(draggedXCursor, e.getX());
                    repaint();
                    return;
                }

                // Linke Taste gedrückt? => Rechteck ziehen
                if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK)
                        != 0 && leftDragStart != null) {
                    // Limit the zoom rectange to the axes box so no zoom is 
                    // possible outside the axes object. This might be nice to 
                    // have but feels weird as it is not visible yet what is 
                    // there to zoom into. In such cases, the lines should
                    // be dragged first.
                    int x1 = Math.max(activeAxes.boxCoordinates[0],
                            Math.min(leftDragStart.x, e.getX()));
                    int y1 = Math.max(activeAxes.boxCoordinates[1],
                            Math.min(leftDragStart.y, e.getY()));
                    int x2 = Math.min(activeAxes.boxCoordinates[2],
                            Math.max(leftDragStart.x, e.getX()));
                    int y2 = Math.min(activeAxes.boxCoordinates[3],
                            Math.max(leftDragStart.y, e.getY()));

                    // The rectangle is painted on top of the rendered image,
                    // so the lines are not rendered while dragging.
                    selectionRect = new Rectangle(x1, y1, x2 - x1, y2 - y1);
                    repaint();
                    return;
                }

                // Pan with right mouse
                if ((e.getModifiersEx() & MouseEvent.BUTTON3_DOWN_MASK) != 0
                        && rightDragStart != null) {
                    int dx = e.getX() - rightDragStart.x;
                    int dy = e.getY() - rightDragStart.y;

                    activeAxes.applyPan(dx, dy);
                    rightDragStart = e.getPoint();
                    forcePaint = true;
                    repaint();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                // Show a resize pointer over the handle of an x cursor, so
                // that it is visible that the cursor can be dragged.
                AbstractAxes targetAxes = getAxes(e.getX(), e.getY());
                int pointerType = java.awt.Cursor.DEFAULT_CURSOR;
                if (targetAxes != null && targetAxes.findXCursorHandle(
                        e.getX(), e.getY()) != null) {
                    pointerType = java.awt.Cursor.E_RESIZE_CURSOR;
                }
                if (getCursor().getType() != pointerType) {
                    setCursor(java.awt.Cursor.getPredefinedCursor(
                            pointerType));
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                AbstractAxes targetAxes = getAxes(e.getX(), e.getY());
                if (targetAxes == null) {
                    return;
                }
                // Use mouse wheel to zoom, generate a factor depending 
                // on the rotation direction and apply it to a point zoom.
                float factor = e.getWheelRotation() < 0 ? 0.8f : 1.25f;
                targetAxes.applyZoomPoint(e.getX(), e.getY(), factor);
                forcePaint = true;
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);

        // Generate a render instance for not having the EDT calculate the whole
        // line plot.
        renderer = new PaintThreadManager(this);
    }

    /**
     * Signals that external data has changed and the plot needs re-rendering.
     * In threaded mode, submits a render task. In classic mode, calls
     * repaint().
     */
    public void notifyDataChanged() {
        if (renderer != null) {
            renderer.requestRender();
        } else {
            repaint();
        }
    }

    /**
     * Ends the background rendering when the figure is removed from a
     * displayable container, which Swing reports for example when the figure
     * is removed from its parent or when the window or internal frame that
     * contains it is disposed. Without this, the render thread would keep
     * the figure with all of its lines alive after the application dropped
     * it. The rendering starts again by itself when the figure is shown
     * again.
     */
    @Override
    public void removeNotify() {
        if (renderer != null) {
            renderer.release();
        }
        super.removeNotify();
    }

    /**
     * Checks if the current drawing (BufferedImage) is deprecated and needs to
     * be regenerated. This queries all contained axes and their lines.
     * <p>
     * Reasons for deprecation:
     * <ul>
     * <li>No plotImage exists yet (first paint)</li>
     * <li>Component was resized (image dimensions don't match)</li>
     * <li>Any Axes reports paintDeprecated()</li>
     * <li>Any Line reports isDrawingDeprecated()</li>
     * </ul>
     *F
     * @return true if the cached image is stale and must be re-rendered.
     */
    public boolean isDrawingDeprecated() {
        // No image yet → deprecated
        if (renderer == null) {
            return true;
        }
        if (!renderer.hasPlotImage()) {
            return true;
        }

        // Size changed → deprecated
        if (!renderer.isSizeMatching()) {
            return true;
        }

        for (AbstractAxes a : getAllAxes()) {
            if (a.isDrawingDeprecated()) {
                return true;
            }
        }

        return false;
    }

    /**
     * Collects all axes which are displayed in this figure, regardless of
     * whether they were added directly or belong to the subplot or to the
     * chart matrix.
     *
     * @return new list in the order in which the axes are painted
     */
    private List<AbstractAxes> getAllAxes() {
        List<AbstractAxes> allAxes = new ArrayList<>(axes);
        if (subPlot != null) {
            subPlot.getAxesIterator().forEachRemaining(allAxes::add);
        }
        if (chartMatrix != null) {
            chartMatrix.getAxesIterator().forEachRemaining(allAxes::add);
        }
        return allAxes;
    }

    @Override
    public void addAxes(AbstractAxes a) {
        axes.add(a);
        if (theme != null) {
            a.setTheme(theme);
        }
    }

    @Override
    public AbstractAxes getLastAxes() {
        if (axes.isEmpty()) {
            return null;
        }
        return axes.get(0);
    }

    @Override
    public void addLegend(Legend l) {
        legends.add(l);
        if (theme != null) {
            l.setTheme(theme);
        }
    }

    @Override
    public Legend getLastLegend() {
        if (legends.isEmpty()) {
            return null;
        }
        return legends.get(0);
    }

    @Override
    public void addSubPlot(SubPlot sp) {
        subPlot = sp;
        if (theme != null) {
            subPlot.getAxesIterator().forEachRemaining(a -> a.setTheme(theme));
        }
    }

    @Override
    public SubPlot getSubPlot() {
        return subPlot;
    }

    /**
     * Adds a chart matrix, which displays several ChartRecorder objects in a
     * grid layout. As with a subplot, the default axes of the figure is not
     * removed by this call, so that clear is usually called before.
     *
     * @param cm chart matrix to display
     */
    public void addChartMatrix(ChartMatrix cm) {
        chartMatrix = cm;
        if (theme != null) {
            chartMatrix.getAxesIterator().forEachRemaining(
                    a -> a.setTheme(theme));
        }
    }

    /**
     * Returns the chart matrix of this figure.
     *
     * @return instance or null.
     */
    public ChartMatrix getChartMatrix() {
        return chartMatrix;
    }

    @Override
    public void setTheme(Theme theme) {
        this.theme = theme;
        setBackground(theme.getFigureBackgroundColor());
        for (AbstractAxes a : getAllAxes()) {
            a.setTheme(theme);
        }
        for (Legend l : legends) {
            l.setTheme(theme);
        }
        repaint();
    }

    @Override
    public void clear() {
        subPlot = null;
        chartMatrix = null;
        axes.clear();
        legends.clear();
    }

    /**
     * The core of the off-EDT rendering strategy.
     * <p>
     * Flow:
     * <ol>
     * <li>If forcePaint is set (interactive zoom/pan), draw directly on
     * the EDT for immediate feedback.</li>
     * <li>If a valid (non-deprecated) BufferedImage exists, use it. This is
     * extremely fast (just a drawImage call).</li>
     * <li>If no valid image exists (deprecated or first paint), submit a render
     * task to the background executor and return immediately. The EDT is NOT
     * blocked. The render thread will call repaint() when done, triggering
     * another paintComponent where step 2 will succeed.</li>
     * </ol>
     * The selection rectangle is always drawn live on the EDT on top.
     * <p>
     * The image of the first case is rendered by the same method as the one
     * of the render thread, although it is rendered on the EDT. When the
     * contents were painted directly into the graphics of the EDT instead,
     * the texts of the axes jittered while dragging, because they changed
     * between the font and the antialiasing of the EDT and those of the
     * image with every replacement.
     */
    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        // A JComponent without UI delegate never paints its own background,
        // so an explicitly set background (for example by setTheme) is
        // filled here. Without an explicit background, the component stays
        // transparent and shows the background of its parent container. The
        // threaded rendering image is transparent outside of the axes, so
        // this fill is visible in all of the following cases.
        // LLM code generated with Claude Opus 5.5
        if (isBackgroundSet()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        // --- CASE 1: Interactive action needs immediate EDT rendering ---
        // When zooming or panning, we need instant visual feedback, so we
        // render directly and bypass the image of the render thread.
        if (forcePaint && renderer != null) {
            forcePaint = false;
            if (getWidth() > 0 && getHeight() > 0) {
                renderer.paintInteractive(g, getWidth(), getHeight());
            }

            // After a direct paint (zoom/pan changed data), the buffered
            // image is now stale → submit a fresh render for subsequent
            // non-interactive repaints.
            renderer.requestRender();

            // --- CASE 2: Threaded rendering with valid image → just blit ---
        } else if (renderer != null && !isDrawingDeprecated()) {
            renderer.paintPlotImage(g);

            // --- CASE 3: No valid image → kick off background render, return ---
        } else if (renderer != null) {
            // Draw the old image if available (better than blank screen)
            renderer.paintPlotImage(g);
            // Submit render task. The thread will build the image and
            // call repaint() when done → next paintComponent hits CASE 2.
            renderer.requestRender();

            // --- CASE 4: No renderer (classic mode) → direct paint ---
        } else {
            forcePaint = false;
            prepareGraphics((Graphics2D) g);
            paintFigureContent((Graphics2D) g,
                    (float) getWidth() - 1, (float) getHeight() - 1);
        }

        // Cursors of the cursor modes are drawn live on the EDT on top of the
        // figure, so that dragging them does not render the lines again.
        paintInteractiveCursors((Graphics2D) g);

        // Selection rectangle is always drawn live on the EDT for better
        // visuals sticking on the mouse.
        if (selectionRect != null) {
            g.setColor(new Color(0, 120, 215));
            g.drawRect(selectionRect.x, selectionRect.y,
                    selectionRect.width, selectionRect.height);
        }
    }

    /**
     * Paints the contents that shall be displayed in this figure into a
     * graphics object. Either called by the class itself or by an external
     * renderer that does the rendering.
     *
     * @param g2 Graphics2D context to paint into
     */
    public void paintFigureContent(Graphics2D g2,
            float parentWidth, float parentHeight) {
        for (AbstractAxes a : getAllAxes()) {
            a.paintContent(g2, parentWidth, parentHeight);
        }
        for (Legend legend : legends) {
            legend.awtPaintComponents(g2);
        }
    }

    /**
     * Sets the font and the rendering hints with which all contents of the
     * figure are painted, so that the image of the render thread, an image
     * rendered on the EDT and the cursors which are painted on top of the
     * image on the EDT use the same text appearance.
     */
    void prepareGraphics(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(AbstractAxes.getFigureFont());
    }

    /**
     * Paints the cursors of the cursor modes of all axes, including the axes
     * of a subplot or a chart matrix, so that their value boxes use the same font as the
     * tick labels below them.
     */
    private void paintInteractiveCursors(Graphics2D g2) {
        prepareGraphics(g2);
        for (AbstractAxes a : getAllAxes()) {
            a.paintInteractiveCursors(g2);
        }
    }

    public int getYRulers() {
        return yRulers;
    }

    @BeanProperty(preferred = true, visualUpdate = true, description
            = "Number of Y Rulers. 0 for no main plot.")
    public void setYRulers(int yRulers) {
        if (yRulers < 0) {
            throw new IllegalArgumentException("Illegal value.");
        }
        int old = this.yRulers;
        if (old != yRulers) {
            axes.clear();
            switch (yRulers) {
                case 0:
                    break; // nothing and no default
                case 1:
                    addAxes(new Axes());
                    break;
                case 2:
                    addAxes(new YYAxes());
                    break;
                default:
                    addAxes(new MYAxes());
                    break;
            }
            this.yRulers = yRulers;
            firePropertyChange("yRulers", old, yRulers);
        }
    }

    public int[] getSubplotLayout() {
        return subplotLayout;
    }

    @BeanProperty(preferred = true, visualUpdate = true, description
            = "Subplot Layout")
    public void setSubplotLayout(int[] subplotLayout) {
        if (subplotLayout.length != 2) {
            throw new IllegalArgumentException("Must be array with 2 values.");
        }
        if (subplotLayout[0] < 0 || subplotLayout[1] < 0) {
            throw new IllegalArgumentException("Values must not be negative.");
        }
        if (!java.util.Arrays.equals(this.subplotLayout, subplotLayout)) {

            int[] old = new int[2]; // remember previous
            System.arraycopy(this.subplotLayout, 0, old, 0, 2);
            this.subplotLayout = subplotLayout;

            // Apply: Create new subplot
            subPlot = null; // dump
            SubPlot sp = new SubPlot();
            sp.initAxes(subplotLayout[0], subplotLayout[1]);
            addSubPlot(sp);

            firePropertyChange("subplotLayout", old, subplotLayout);
        }
    }

    public float[] getSubplotPosition() {
        if (subPlot == null) {
            return null;
        }
        return subPlot.getAxesPositions();
    }

    @BeanProperty(preferred = true, visualUpdate = true, description
            = "Subplot position values")
    public void setSubplotPosition(float[] subplotPosition) {
        if (subplotPosition.length != 4) {
            throw new IllegalArgumentException("Must be array with 4 values.");
        }
        if (subplotPosition[2] < 0 || subplotPosition[3] < 0) {
            throw new IllegalArgumentException("Size values must be positive.");
        }
        if (subPlot != null) {
            float[] old = new float[4]; // remember previous
            System.arraycopy(subPlot.getAxesPositions(), 0, old, 0, 2);
            subPlot.setAxesPositions(subplotPosition);
            firePropertyChange("subplotPosition", old, subplotPosition);
        }
    }

    public int[] getChartMatrixLayout() {
        return chartMatrixLayout;
    }

    @BeanProperty(preferred = true, visualUpdate = true, description
            = "Chart Matrix Layout")
    public void setChartMatrixLayout(int[] chartMatrixLayout) {
        if (chartMatrixLayout.length != 2) {
            throw new IllegalArgumentException("Must be array with 2 values.");
        }
        if (chartMatrixLayout[0] < 0 || chartMatrixLayout[1] < 0) {
            throw new IllegalArgumentException("Values must not be negative.");
        }
        if (!java.util.Arrays.equals(
                this.chartMatrixLayout, chartMatrixLayout)) {
            int[] old = this.chartMatrixLayout;
            this.chartMatrixLayout = chartMatrixLayout.clone();

            ChartMatrix cm = new ChartMatrix();
            cm.initAxes(chartMatrixLayout[0], chartMatrixLayout[1]);
            addChartMatrix(cm);

            firePropertyChange("chartMatrixLayout", old, chartMatrixLayout);
        }
    }

    public float[] getChartMatrixPosition() {
        if (chartMatrix == null) {
            return null;
        }
        return chartMatrix.getAxesPositions();
    }

    @BeanProperty(preferred = true, visualUpdate = true, description
            = "Chart Matrix position values")
    public void setChartMatrixPosition(float[] chartMatrixPosition) {
        if (chartMatrixPosition.length != 4) {
            throw new IllegalArgumentException("Must be array with 4 values.");
        }
        if (chartMatrixPosition[2] < 0 || chartMatrixPosition[3] < 0) {
            throw new IllegalArgumentException("Size values must be positive.");
        }
        if (chartMatrix != null) {
            float[] old = chartMatrix.getAxesPositions();
            chartMatrix.setAxesPositions(chartMatrixPosition.clone());
            firePropertyChange("chartMatrixPosition", old,
                    chartMatrixPosition);
        }
    }

    /**
     * Get the axes at the specified coordinates.
     *
     * @param x
     * @param y
     * @return Axes object or null, if nothing exists at the given coodrinates.
     */
    private AbstractAxes getAxes(int x, int y) {
        for (AbstractAxes a : getAllAxes()) {
            if (a.containsPoint(x, y)) {
                return a;
            }
        }
        return null;
    }
}
