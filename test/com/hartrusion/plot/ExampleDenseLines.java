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

import java.util.Random;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Shows live signals with more data points than pixels, which are updated ten
 * times per second like the diagrams of a simulator. The slowly changing
 * signals have to appear as smooth lines without steps, while the noisy signal
 * has to fill a band with its full amplitude, in which the single peaks remain
 * visible while they move through the plot.
 * <p>
 * LLM code generated with Claude Opus 5.6
 */
public class ExampleDenseLines {

    private static final int POINTS = 6000;

    /**
     * Number of new points for each update.
     */
    private static final int POINTS_PER_UPDATE = 10;

    private final float[] time = new float[POINTS];
    private final float[] temperature = new float[POINTS];
    private final float[] level = new float[POINTS];
    private final float[] setpoint = new float[POINTS];
    private final float[] measurement = new float[POINTS];

    private final Random random = new Random(1);

    /**
     * Number of points generated so far, from which the signals are derived.
     */
    private int generatedPoints = 0;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ExampleDenseLines example = new ExampleDenseLines();
            FigureJPane figure = example.createFigure();
            JFrame frame = new JFrame("Dense lines");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(figure);
            frame.setSize(900, 600);
            frame.setVisible(true);
            new Timer(100, e -> {
                example.addPoints(POINTS_PER_UPDATE);
                figure.notifyDataChanged();
            }).start();
        });
    }

    FigureJPane createFigure() {
        for (int idx = 0; idx < POINTS; idx++) {
            time[idx] = 0.01F * (float) (idx - POINTS + 1);
        }
        addPoints(POINTS);

        FigureJPane figure = new FigureJPane();
        figure.setYRulers(0);
        figure.setSubplotLayout(new int[]{2, 2});
        SubPlot subPlot = figure.getSubPlot();
        configureAxes(subPlot.getAxes(1), "Temperature (°C)", 200F, 300F);
        configureAxes(subPlot.getAxes(2), "Level (cm)", -20F, 20F);
        configureAxes(subPlot.getAxes(3), "Measurement", -10F, 10F);
        configureAxes(subPlot.getAxes(4), "Level and measurement",
                -20F, 20F);
        subPlot.getAxes(1).addLine(createLine(temperature));
        subPlot.getAxes(2).addLine(createLine(level));
        subPlot.getAxes(2).addLine(createLine(setpoint));
        subPlot.getAxes(3).addLine(createLine(measurement));
        subPlot.getAxes(4).addLine(createLine(measurement));
        subPlot.getAxes(4).addLine(createLine(level));
        return figure;
    }

    private void configureAxes(Axes axes, String label,
            float lower, float upper) {
        axes.setHold(true);
        axes.ylabel(label);
        axes.xLim(time[0], 0F);
        axes.yLim(lower, upper);
    }

    private Line createLine(float[] signal) {
        Line line = new Line();
        line.setDataSource(time, signal);
        return line;
    }

    /**
     * Moves the signals to the left and appends new points at the end.
     */
    private void addPoints(int number) {
        for (float[] signal : new float[][]{
            temperature, level, setpoint, measurement}) {
            System.arraycopy(signal, number, signal, 0, POINTS - number);
        }
        for (int idx = POINTS - number; idx < POINTS; idx++) {
            double seconds = 0.01 * (double) generatedPoints;
            temperature[idx] = 250F + 8F * (float) Math.sin(0.08 * seconds);
            level[idx] = 5F * (float) Math.sin(0.3 * seconds);
            setpoint[idx] = 7.3F;
            measurement[idx] = (float) random.nextGaussian();
            if (generatedPoints % 1500 == 700) {
                measurement[idx] = 8F; // single peak
            }
            generatedPoints++;
        }
    }
}
