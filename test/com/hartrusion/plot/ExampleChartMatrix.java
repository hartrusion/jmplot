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

/**
 * Arranges four ChartRecorder objects with one, two and three x axes in a
 * ChartMatrix with two columns and two rows.
 *
 * <p>
 * LLM code generated with Claude Opus 5.6
 *
 * @author Viktor Alexander Hartung
 */
public class ExampleChartMatrix {

    public static void main(String[] args) {
        float[] time = new float[200];
        for (int idx = 0; idx < time.length; idx++) {
            time[idx] = 0.3F * (float) idx;
        }

        ChartMatrix matrix = new ChartMatrix();
        matrix.initAxes(2, 2);
        int[] numberOfXAxes = {1, 2, 2, 3};
        for (int number = 1; number <= numberOfXAxes.length; number++) {
            ChartRecorder recorder = matrix.getAxes(number);
            recorder.setHold(true);
            for (int axis = 1; axis <= numberOfXAxes[number - 1]; axis++) {
                float[] signal = new float[time.length];
                for (int idx = 0; idx < signal.length; idx++) {
                    signal[idx] = 10F * (float) axis * (float) Math.sin(
                            0.05 * (double) (number + axis)
                            * (double) time[idx]);
                }
                Line line = new Line();
                line.setData(signal, time);
                recorder.addLine(axis, line);
                recorder.xlabel(axis, "Chart " + number + " Signal " + axis);
            }
            recorder.ylabel("Time (s)");
            recorder.autoX();
            recorder.autoY();
        }

        // Only the swing figure supports the chart matrix. The default axes
        // of the new figure is removed by clear.
        FigureJPane figure = (FigureJPane) VisualizeData.figure();
        figure.clear();
        figure.addChartMatrix(matrix);
    }
}
