package com.newgen.tsqlanalyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "analyzer")
public class AnalyzerProperties {

    private int maxFileSizeBytes = 1_048_576;
    private final QualityGate qualityGate = new QualityGate();

    public int getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public void setMaxFileSizeBytes(int maxFileSizeBytes) {
        if (maxFileSizeBytes < 1) {
            throw new IllegalArgumentException("analyzer.max-file-size-bytes must be positive");
        }
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public QualityGate getQualityGate() {
        return qualityGate;
    }

    public static class QualityGate {
        private int maxCritical = 0;
        private int maxMajor = 5;
        private int maxComplexityScore = 35;

        public int getMaxCritical() {
            return maxCritical;
        }

        public void setMaxCritical(int maxCritical) {
            this.maxCritical = maxCritical;
        }

        public int getMaxMajor() {
            return maxMajor;
        }

        public void setMaxMajor(int maxMajor) {
            this.maxMajor = maxMajor;
        }

        public int getMaxComplexityScore() {
            return maxComplexityScore;
        }

        public void setMaxComplexityScore(int maxComplexityScore) {
            this.maxComplexityScore = maxComplexityScore;
        }
    }
}
