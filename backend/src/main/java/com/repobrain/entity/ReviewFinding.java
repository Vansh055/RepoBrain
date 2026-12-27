package com.repobrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "review_findings", uniqueConstraints = @UniqueConstraint(
        name = "uq_review_findings_review_fingerprint", columnNames = {"code_review_id", "fingerprint"}))
public class ReviewFinding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "code_review_id", nullable = false, updatable = false)
    private CodeReview codeReview;

    @Column(name = "fingerprint", nullable = false, length = 64)
    private String fingerprint;

    @Column(name = "file_path", nullable = false, length = 1024)
    private String filePath;

    @Column(name = "start_line")
    private Integer startLine;

    @Column(name = "end_line")
    private Integer endLine;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 16)
    private FindingSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 32)
    private FindingCategory category;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "suggested_change", columnDefinition = "text")
    private String suggestedChange;

    protected ReviewFinding() {
    }

    private ReviewFinding(CodeReview codeReview, String fingerprint, String filePath, Integer startLine, Integer endLine,
                          FindingSeverity severity, FindingCategory category, String title, String description,
                          String suggestedChange) {
        this.codeReview = Objects.requireNonNull(codeReview);
        this.fingerprint = text(fingerprint, "fingerprint", 64);
        this.filePath = text(filePath, "filePath", 1024);
        if ((startLine == null && endLine != null)
                || (startLine != null && (startLine < 1 || (endLine != null && endLine < startLine)))) {
            throw new IllegalArgumentException("line range must be absent or positive and ordered");
        }
        this.startLine = startLine;
        this.endLine = endLine;
        this.severity = Objects.requireNonNull(severity);
        this.category = Objects.requireNonNull(category);
        this.title = text(title, "title", 255);
        this.description = text(description, "description", Integer.MAX_VALUE);
        this.suggestedChange = suggestedChange == null || suggestedChange.isBlank()
                ? null : text(suggestedChange, "suggestedChange", Integer.MAX_VALUE);
    }

    public static ReviewFinding create(CodeReview review, String fingerprint, String filePath,
                                       Integer startLine, Integer endLine, FindingSeverity severity,
                                       FindingCategory category, String title, String description,
                                       String suggestedChange) {
        return new ReviewFinding(review, fingerprint, filePath, startLine, endLine, severity, category,
                title, description, suggestedChange);
    }

    private static String text(String value, String name, int maxLength) {
        String normalized = Objects.requireNonNull(value, name).trim();
        if (normalized.isEmpty() || normalized.length() > maxLength) {
            throw new IllegalArgumentException(name + " must not be blank or exceed its limit");
        }
        return normalized;
    }

    public UUID getId() { return id; }
    public CodeReview getCodeReview() { return codeReview; }
    public String getFingerprint() { return fingerprint; }
    public String getFilePath() { return filePath; }
    public Integer getStartLine() { return startLine; }
    public Integer getEndLine() { return endLine; }
    public FindingSeverity getSeverity() { return severity; }
    public FindingCategory getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getSuggestedChange() { return suggestedChange; }
}
