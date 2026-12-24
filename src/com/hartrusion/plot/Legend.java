/*
 * The MIT License
 *
 * Copyright 2026 Viktor Alexander Hartung.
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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * Defines and manages a legend box that can be drawn. It has a context to an
 * Axes object to be able to be drawn in context to that Axes but the legend is
 * not part of the axes, making it possible to draw it basically anywhere.
 *
 * @author Viktor Alexander Hartung
 */
public class Legend {

    /**
     * Background color of the legend box in the light theme, which is also
     * the default background color of the legend box.
     */
    public static final Color THEME_LIGHT_BACKGROUND_COLOR = Color.WHITE;

    /**
     * Border color of the legend box in the light theme, which is also the
     * default border color of the legend box.
     */
    public static final Color THEME_LIGHT_BORDER_COLOR = Color.BLACK;

    /**
     * Color of the label text in the light theme, which is also the default
     * color of the label text.
     */
    public static final Color THEME_LIGHT_TEXT_COLOR = Color.BLACK;

    /**
     * Background color of the legend box in the dark theme, which equals the
     * box background of the dark axes theme so that the legend blends into
     * the axes it is usually placed in.
     */
    public static final Color THEME_DARK_BACKGROUND_COLOR
            = AbstractAxes.THEME_DARK_BOX_BACKGROUND_COLOR;

    /**
     * Border color of the legend box in the dark theme, which equals the
     * axis ruler color of the dark axes theme because the border is drawn in
     * the same color as the text, just as it is in the light theme.
     */
    public static final Color THEME_DARK_BORDER_COLOR
            = AbstractAxes.THEME_DARK_AXIS_RULER_COLOR;

    /**
     * Color of the label text in the dark theme, which equals the axis ruler
     * color of the dark axes theme so that legend labels and axis labels look
     * alike.
     */
    public static final Color THEME_DARK_TEXT_COLOR
            = AbstractAxes.THEME_DARK_AXIS_RULER_COLOR;

    /**
     * Background color of the legend box which is used for drawing. It is
     * changed by the theme methods.
     */
    private Color backgroundColor = THEME_LIGHT_BACKGROUND_COLOR;

    /**
     * Border color of the legend box which is used for drawing. It is changed
     * by the theme methods.
     */
    private Color borderColor = THEME_LIGHT_BORDER_COLOR;

    /**
     * Color of the label text which is passed to each line when it draws its
     * legend entry. It is changed by the theme methods.
     */
    private Color textColor = THEME_LIGHT_TEXT_COLOR;

    /**
     * Font used for legend label text.
     */
    // public static final Font LEGEND_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    /**
     * Padding in pixels between the legend box edge and its content.
     */
    public static final int PADDING = 2;

    /**
     * Vertical spacing in pixels between two legend entries.
     */
    public static final int ENTRY_SPACING = 1;

    /**
     * Horizontal spacing in pixels between the longest label of a column and
     * the sample lines of the next column.
     */
    public static final int COLUMN_SPACING = 10;

    /**
     * Length of the exemplary sample line in pixels.
     */
    public static final int SAMPLE_LINE_LENGTH = 20;

    /**
     * Horizontal gap between the end of the sample line and the label text.
     */
    public static final int TEXT_OFFSET = 5;

    /**
     * List of line elements that shall be referenced in this legend display.
     */
    private final List<Line> lines = new ArrayList<>();

    private int xPosition, yPosition;

    /**
     * Optional reference to an Axes object. If set, the legend will be
     * positioned relative to the axes box as described by the placement.
     */
    private AbstractAxes axes = null;

    /**
     * Side or corner of the axes box at which the legend is displayed. It has
     * no meaning as long as the legend is not bound to an Axes.
     */
    private Placement placement = Placement.NorthWest;

    /**
     * Highest number of columns into which the entries are arranged.
     */
    private int columns = 1;

    /**
     * Inset in pixels from the axes box edge when bound to an Axes.
     */
    public static final int AXES_INSET = 8;

    /**
     * Adds a line object that shall be displayed in this Legend
     *
     * @param line Line object
     */
    public void addLine(Line line) {
        lines.add(line);
    }

    /**
     * Binds this legend to an Axes object. When bound, the legend will
     * automatically position itself inside the axes box according to its
     * placement and ignore the manually set xPosition/yPosition.
     *
     * @param axes Axes to bind to, or null to unbind.
     */
    public void setLocationInsideAxes(AbstractAxes axes) {
        this.axes = axes;
    }

    /**
     * Sets where the legend is displayed inside the box of the Axes that it is
     * bound to with setLocationInsideAxes. The default is NorthWest.
     *
     * <p>
     * LLM code generated with Claude Opus 5.6
     *
     * @param placement side or corner of the axes box
     */
    public void setPlacement(Placement placement) {
        this.placement = placement;
    }

    /**
     * Sets the number of columns into which the entries are arranged. The
     * entries fill a column from top to bottom before the next column begins,
     * and all columns except the last one have the same number of entries. If
     * the entries already fit into fewer columns with this number of rows, the
     * remaining columns are omitted, for example 4 entries only need 2 of 3
     * columns. The default is one column.
     *
     * <p>
     * LLM code generated with Claude Opus 5.6
     *
     * @param columns number of columns, at least 1
     */
    public void setColumns(int columns) {
        if (columns < 1) {
            throw new IllegalArgumentException(
                    "Number of columns must be >= 1");
        }
        this.columns = columns;
    }

    /**
     * Applies the dark theme to this legend by setting a black box background
     * with a light gray border and light gray label text, which matches the
     * colors of the dark axes theme. The sample lines keep the colors of
     * their lines. The change becomes visible with the next rendering of the
     * figure.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    public void setThemeDark() {
        backgroundColor = THEME_DARK_BACKGROUND_COLOR;
        borderColor = THEME_DARK_BORDER_COLOR;
        textColor = THEME_DARK_TEXT_COLOR;
    }

    /**
     * Applies the light theme to this legend, which restores the default
     * colors of the box and the label text. This is used to revert a
     * previously applied dark theme.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    public void setThemeLight() {
        backgroundColor = THEME_LIGHT_BACKGROUND_COLOR;
        borderColor = THEME_LIGHT_BORDER_COLOR;
        textColor = THEME_LIGHT_TEXT_COLOR;
    }

    /**
     * Draws the complete legend box with all entries onto the given Graphics
     * context. Call this from {@code FigureJPane.paintComponent}.
     *
     * <p>
     * The method computes the required box size dynamically based on the number
     * of rows and the width of the longest label text of each column.</p>
     *
     * @param g Graphics object from the paint method
     */
    public void awtPaintComponents(Graphics g) {
        if (lines.isEmpty()) {
            return; // nothing to draw
        }

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        // Figure out how big the box will be, this depends on the text that
        // will be drawn afterwards-
        // Font previousFont = g.getFont(); - use default so far
        //g.setFont(LEGEND_FONT);
        FontMetrics fm = g.getFontMetrics();

        int entryHeight = fm.getHeight(); // height of one text line

        // Integer division that rounds up. Fewer columns than requested are
        // used if the rows can already hold all entries.
        int n = lines.size();
        int rows = (n + columns - 1) / columns;
        int usedColumns = (n + rows - 1) / rows;

        // Each column is as wide as its own longest label requires.
        int[] columnWidth = new int[usedColumns];
        for (int i = 0; i < n; i++) {
            int width = SAMPLE_LINE_LENGTH + TEXT_OFFSET;
            String label = lines.get(i).getLabel();
            if (label != null) {
                width += fm.stringWidth(label);
            }
            columnWidth[i / rows] = Math.max(columnWidth[i / rows], width);
        }

        int boxWidth = 2 * PADDING + (usedColumns - 1) * COLUMN_SPACING;
        for (int width : columnWidth) {
            boxWidth += width;
        }

        int boxHeight = PADDING
                + rows * entryHeight
                + (rows - 1) * ENTRY_SPACING
                + PADDING;

        // After sizes are known, draw the legend box.
        Color previousColor = g.getColor();
        
        int drawX;
        int drawY;

        if (axes != null) {
            // boxCoordinates: [upper-left X, upper-left Y, lower-right X, lower-right Y]
            int left = axes.boxCoordinates[0] + AXES_INSET;
            int top = axes.boxCoordinates[1] + AXES_INSET;
            int right = axes.boxCoordinates[2] - AXES_INSET - boxWidth;
            int bottom = axes.boxCoordinates[3] - AXES_INSET - boxHeight;

            drawX = switch (placement) {
                case NorthWest, West, SouthWest -> left;
                case North, South -> (left + right) / 2;
                case NorthEast, East, SouthEast -> right;
            };
            drawY = switch (placement) {
                case NorthWest, North, NorthEast -> top;
                case West, East -> (top + bottom) / 2;
                case SouthWest, South, SouthEast -> bottom;
            };
        } else {
            drawX = xPosition;
            drawY = yPosition;
        }

        // Fill background
        g.setColor(backgroundColor);
        g.fillRect(drawX, drawY, boxWidth, boxHeight);

        // Draw border
        g.setColor(borderColor);
        g.drawRect(drawX, drawY, boxWidth, boxHeight);

        // Draw each entry of the legend, this is not done here but in the
        // Line object itself as the line object knows best how it looks like, 
        // this prevens unnecessary passing of data.
        int entryX = drawX + PADDING; // start of the sample line
        for (int i = 0; i < n; i++) {
            int row = i % rows;
            if (i > 0 && row == 0) {
                // The previous column is full, so the next one begins.
                entryX += columnWidth[i / rows - 1] + COLUMN_SPACING;
            }

            // Y center of this entry: top padding + half an entry height
            // for the first row, then offset by (entryHeight + spacing)
            // for each subsequent row.
            int entryYCenter = drawY + PADDING
                    + row * (entryHeight + ENTRY_SPACING)
                    + entryHeight / 2;

            lines.get(i).drawToLegend(g, entryX, entryYCenter,
                    SAMPLE_LINE_LENGTH, textColor);
        }

        // g.setFont(previousFont);
        g.setColor(previousColor);
    }

}
