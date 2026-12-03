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

import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds multiple y-axes (more than 2) with the first axes on the right, second
 * on the left and more axes, beginning with 3, on the left side left of the
 * first y axes.
 */
public class MYAxes extends YYAxes {

    /**
     * Holds the third axes on index 0 and more additional axes, gets
     * initialized by the constructor with one additional axes
     */
    private final List<YAxisRuler> myaxes = new ArrayList<>();

    /**
     * Width of the parent in pixels for which addYSpacing is defined. The
     * share is converted into the maximum spacing in pixels with this width,
     * which is the width of the example figure of the tests.
     */
    private static final float REFERENCE_PARENT_WIDTH = 548F;

    /**
     * Additional space between added Y Axes rulers on the left side, given as
     * share of the reference parent width. The resulting spacing in pixels
     * is the upper limit, so that the axes are moved together in a parent
     * which is smaller than the reference width but keep their spacing in a
     * larger one.
     */
    private float addYSpacing = 0.12F;

    /**
     * Width of the parent in pixels from the latest painting, which is needed
     * to calculate the spacing share outside of the painting. It starts with
     * the reference width.
     */
    private float lastParentWidth = REFERENCE_PARENT_WIDTH;

    /**
     * Describes the position of the axes construct as if the outer left axes
     * would be the outside of the box. The visible box will be smaller but
     * aligned to the right.
     */
    private final float[] outerPosition = DEFAULT_POSITION.clone();

    public MYAxes() {
        // at least one additional axes will be added when creating the
        // instance, more will be added later if needed.
        YAxisRuler thirdAxis = new YAxisRuler();
        thirdAxis.setColor(new Color(255, 0, 0));
        myaxes.add(thirdAxis);
    }

    /**
     * Each time a target axes nr is called it will be checked if it is existing
     * and if not it will be created.
     *
     * @param target
     */
    private void checkAndCreateAxes(int target) {
        if (target > myaxes.size() + 2) {
            for (int idx = myaxes.size(); idx <= target - 3; idx++) {
                YAxisRuler addAxes = new YAxisRuler();
                // assign default colors
                switch (idx) {
                    case 1: // 4th axes (3rd on the left) dark yellow
                        addAxes.setColor(new Color(128, 128, 0));
                        break;
                    case 2: // 5th axes, violet
                        addAxes.setColor(new Color(128, 0, 128));
                        break;
                    default: // no identity color, use the theme color
                        addAxes.setColor(xaxis.getColor());
                        break;
                }
                myaxes.add(addAxes);
            }
        }
    }

    @Override
    public void addLine(int target, Line l) {
        if (target <= 2) {
            super.addLine(target, l);
            return;
        }
        // Check if the axes nr does exist, if not, create all of them
        checkAndCreateAxes(target);
        lines.add(l);
        if (l.getLineColor() == null) {
            switch (target) {
                case 3:
                    l.setLineColor(new Color(255, 0, 0));
                    break;
                case 4: // 4th axes (3rd on the left) dark yellow
                    l.setLineColor(new Color(128, 128, 0));
                    break;
                case 5: // 5th axes, violet
                    l.setLineColor(new Color(128, 0, 128));
                    break;
                default:
                    break;
            }
        }
        l.initComponent(xaxis, myaxes.get(target - 3));
        VisualizeData.setCurrentAxes(this);
    }

    @Override
    public void yLim(int target, float y1, float y2) {
        if (target <= 2) {
            super.yLim(target, y1, y2);
            return;
        }
        checkAndCreateAxes(target);
        myaxes.get(target - 3).setLim(y1, y2);
        myaxes.get(target - 3).setTicks(AxisRuler.DEFAULT_TICK_NUMBER);
    }

    @Override
    public void ylabel(int target, String s) {
        if (target <= 2) {
            super.ylabel(target, s);
            return;
        }
        checkAndCreateAxes(target);
        myaxes.get(target - 3).setLabel(s);
    }

    /**
     * Applies the dark theme like the parent class does and additionally
     * updates the additional y axes which have no identity color assigned.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    @Override
    public void setThemeDark() {
        super.setThemeDark();
        updateNeutralAxesColor();
    }

    /**
     * Applies the light theme like the parent class does and additionally
     * updates the additional y axes which have no identity color assigned.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    @Override
    public void setThemeLight() {
        super.setThemeLight();
        updateNeutralAxesColor();
    }

    /**
     * Sets the color of all additional y axes beyond the fifth axis to the
     * color of the x axis. Only the third to fifth axes have a fixed identity
     * color that matches their lines, whereas all further axes are drawn in
     * the neutral ruler color of the current theme. The x axis is used as the
     * reference because it always holds the ruler color of the applied theme.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    private void updateNeutralAxesColor() {
        for (int idx = 3; idx < myaxes.size(); idx++) {
            myaxes.get(idx).setColor(xaxis.getColor());
        }
    }

    /**
     * Autoscales all y axes, which are the primary and the secondary axis of
     * the parent class and all additional axes on the left side.
     */
    @Override
    public void autoY() {
        super.autoY();
        for (int idx = 0; idx < myaxes.size(); idx++) {
            autoY(idx + 3);
        }
    }

    /**
     * Autoscales the given y axis. The primary and the secondary axis are
     * handled by the parent class, and an additional axis which does not
     * exist yet is not created by this call.
     *
     * @param target Axes nr (1: primary left, 2: secondary right, 3 and more
     * are additional axes on the left).
     */
    @Override
    public void autoY(int target) {
        if (target <= 2) {
            super.autoY(target);
            return;
        }
        if (target - 3 >= myaxes.size()) {
            return;
        }
        float[] limits = calculateAutoYLimits(myaxes.get(target - 3));
        if (limits != null) {
            yLim(target, limits[0], limits[1]);
        }
    }

    @Override
    public void setPosition(float[] position) {
        // Redirect this to other variable:
        System.arraycopy(position, 0, this.outerPosition, 0, position.length);
        setSuperPosition(lastParentWidth);
    }

    @Override
    public void setPosition(float x, float y, float width, float height) {
        // Redirect this to other variable
        outerPosition[0] = x;
        outerPosition[1] = y;
        outerPosition[2] = width;
        outerPosition[3] = height;

        setSuperPosition(lastParentWidth);
    }

    /**
     * Returns the spacing between the additional y axes as share of the given
     * parent width. It is limited so that the spacing in pixels never exceeds
     * the spacing which results for the reference parent width.
     *
     * @param parentWidth width of the parent in pixels
     * @return share of the parent width between 0 and 1
     */
    private float getYSpacingShare(float parentWidth) {
        if (parentWidth <= REFERENCE_PARENT_WIDTH) {
            return addYSpacing;
        }
        return addYSpacing * REFERENCE_PARENT_WIDTH / parentWidth;
    }

    /**
     * Updates the parent position variable accordingly depending on how many y
     * axes are being added to the left and how they are spaced.
     *
     * @param parentWidth width of the parent in pixels, which defines the
     * spacing of the additional axes
     */
    private void setSuperPosition(float parentWidth) {
        float xDiff = getYSpacingShare(parentWidth) * (float) myaxes.size();
        super.setPosition(outerPosition[0] + xDiff,
                outerPosition[1],
                outerPosition[2] - xDiff,
                outerPosition[3]);
    }

    @Override
    public void paintContent(Graphics g,
            float parentWidth, float parentHeight) {
        if (parentWidth > 0F) {
            lastParentWidth = parentWidth;
        }
        setSuperPosition(lastParentWidth); // Manipulate the box coordinates
        // first, and paint all the super stuff afterwards.
        super.paintContent(g, parentWidth, parentHeight);
        float ySpacingPixels = getYSpacingShare(lastParentWidth)
                * lastParentWidth;
        // Prepare the additional Y axes by supplying the coordinates.
        for (int idx = 0; idx < myaxes.size(); idx++) {
            // This has to be known to get the correct scaling of the lines
            // that are assigned to the axes.
            myaxes.get(idx).setCoordinates(
                    boxCoordinates[3], boxCoordinates[1]);
            // Calculate the X position (pixels) where this axes will be 
            // placed, can only be done after X axes has been drawn.
            myaxes.get(idx).setPlacement(xaxis.getCoordinateLineStart()
                    - (int) (ySpacingPixels * (float) (idx + 1)));
            if (myaxes.get(idx).isVisible()) {
                myaxes.get(idx).paintContent(g);
            }
        }
        // Plot all lines assigned to the additional axes
        for (Line l : lines) {
            if (!myaxes.contains(l.getYAxis())) {
                continue; // skip lines from other axes
            }
            l.paintContent(g);
        }
    }

    /**
     * Returns the share of the parent width which is occupied by the
     * additional y axes left of the box, which is the spacing of these axes
     * multiplied by their number. The spacing depends on the parent width of
     * the latest painting, because it is limited in pixels.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     *
     * @return share of the parent width between 0 and 1
     */
    @Override
    public float getAdditionalYAxesShare() {
        return getAdditionalYAxesShare(lastParentWidth);
    }

    @Override
    public float getAdditionalYAxesShare(float parentWidth) {
        return getYSpacingShare(parentWidth) * (float) myaxes.size();
    }

    @Override
    protected void markRulersPainted() {
        super.markRulersPainted();
        for (YAxisRuler ruler : myaxes) {
            ruler.markPainted();
        }
    }

    @Override
    protected boolean isRulerModifiedSincePaint() {
        if (super.isRulerModifiedSincePaint()) {
            return true;
        }
        for (YAxisRuler ruler : myaxes) {
            if (ruler.isModifiedSincePaint()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void applyZoomBox(int startX, int startY, int endX, int endY) {
        super.applyZoomBox(startX, startY, endX, endY);
        float y1, y2, minY, maxY;
        float[] origY;
        for (int idx = 0; idx < myaxes.size(); idx++) {
            y1 = myaxes.get(idx).getValueForCoordinate(startY);
            y2 = myaxes.get(idx).getValueForCoordinate(endY);
            minY = Math.min(y1, y2);
            maxY = Math.max(y1, y2);
            if (minY < maxY) {
                yLim(idx + 3, minY, maxY);
            }
        }

    }

    @Override
    public void applyZoomPoint(int x, int y, float factor) {
        super.applyZoomPoint(x, y, factor);
        float valY, rangeY, ratioY, minY, maxY;
        float[] origY;
        for (int idx = 0; idx < myaxes.size(); idx++) {
            valY = myaxes.get(idx).getValueForCoordinate(y);
            rangeY = (myaxes.get(idx).lim[1] - myaxes.get(idx).lim[0])
                    * factor;
            ratioY = (valY - myaxes.get(idx).lim[0])
                    / (myaxes.get(idx).lim[1] - myaxes.get(idx).lim[0]);
            minY = valY - rangeY * ratioY;
            maxY = valY + rangeY * (1 - ratioY);
            if (minY < maxY) {
                yLim(idx + 3, minY, maxY);
            }
        }

    }

    @Override
    public void applyPan(int dx, int dy) {
        super.applyPan(dx, dy);
        float valY1, valY2, valDy, minY, maxY;
        float[] origY;
        for (int idx = 0; idx < myaxes.size(); idx++) {
            valY1 = myaxes.get(idx)
                    .getValueForCoordinate(boxCoordinates[1]);
            valY2 = myaxes.get(idx)
                    .getValueForCoordinate(boxCoordinates[1] + dy);
            valDy = valY2 - valY1;
            minY = myaxes.get(idx).lim[0] - valDy;
            maxY = myaxes.get(idx).lim[1] - valDy;
            if (minY < maxY) {
                yLim(idx + 3, minY, maxY);
            }
        }

    }
}
