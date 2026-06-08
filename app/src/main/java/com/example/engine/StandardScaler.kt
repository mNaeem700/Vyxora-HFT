package com.example.engine

import kotlin.math.sqrt

class StandardScaler {
    var mean: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0) // 3 components: OBI, ZScore, VolDeltaAcc
    var varState: DoubleArray = doubleArrayOf(1.0, 1.0, 1.0)
    var isFitted: Boolean = false

    /**
     * Fit the scaler states on historical features to calculate mean and variance.
     */
    fun fit(dataset: List<DoubleArray>) {
        if (dataset.isEmpty()) return
        val numFeatures = dataset[0].size
        val m = DoubleArray(numFeatures)
        val v = DoubleArray(numFeatures)

        for (i in 0 until numFeatures) {
            val values = dataset.map { it[i] }
            val avg = values.average()
            val tempVar = values.sumOf { (it - avg) * (it - avg) } / values.size
            m[i] = avg
            // Prevent division by zero
            v[i] = if (tempVar <= 0.0) 1.0 else tempVar
        }
        this.mean = m
        this.varState = v
        this.isFitted = true
    }

    /**
     * Transform live features using stored states without lookahead bias.
     */
    fun transform(features: DoubleArray): DoubleArray {
        val numFeatures = features.size
        val scaled = DoubleArray(numFeatures)
        for (i in 0 until numFeatures) {
            val m = if (i < mean.size) mean[i] else 0.0
            val v = if (i < varState.size) varState[i] else 1.0
            val stdVal = sqrt(v)
            scaled[i] = (features[i] - m) / stdVal
        }
        return scaled
    }

    /**
     * Update the scaling parameters incrementally online (safe Welford's algorithm).
     * This avoids lookahead bias because it only updates with historical points.
     */
    fun updateOnline(features: DoubleArray, count: Long) {
        if (count <= 1) {
            mean = features.clone()
            varState = DoubleArray(features.size) { 1.0 }
            isFitted = true
            return
        }
        for (i in features.indices) {
            val oldMean = mean[i]
            val value = features[i]
            mean[i] = oldMean + (value - oldMean) / count
            val delta = value - oldMean
            val delta2 = value - mean[i]
            val m2 = varState[i] * (count - 1) + delta * delta2
            varState[i] = if (count > 1) m2 / count else 1.0
        }
    }
}
