package com.repobrain.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewEntityTest {

    @Test
    void findingAllowsMissingLinesWhenPatchDoesNotProvideAStableLocation() {
        PullRequest pullRequest = pullRequest();
        CodeReview review = CodeReview.start(pullRequest, pullRequest.getHeadCommitSha(), ReviewTriggerSource.MANUAL);

        ReviewFinding finding = ReviewFinding.create(review, "fingerprint", "src/Main.java", null, null,
                FindingSeverity.MEDIUM, FindingCategory.BUG, "Possible defect", "Evidence-backed explanation", null);

        assertThat(finding.getStartLine()).isNull();
        assertThat(finding.getSeverity()).isEqualTo(FindingSeverity.MEDIUM);
        assertThat(review.getStatus()).isEqualTo(CodeReviewStatus.RUNNING);
    }

    @Test
    void findingAllowsAnOpenEndedLineRange() {
        CodeReview review = CodeReview.start(pullRequest(), "abc123", ReviewTriggerSource.MANUAL);

        ReviewFinding finding = ReviewFinding.create(review, "fingerprint", "src/Main.java", 4, null,
                FindingSeverity.HIGH, FindingCategory.SECURITY, "Title", "Explanation", null);

        assertThat(finding.getStartLine()).isEqualTo(4);
        assertThat(finding.getEndLine()).isNull();
    }

    @Test
    void findingRejectsInvalidLineRangesAndBlankEvidence() {
        CodeReview review = CodeReview.start(pullRequest(), "abc123", ReviewTriggerSource.MANUAL);

        assertThatThrownBy(() -> ReviewFinding.create(review, "fingerprint", "src/Main.java", 0, 1,
                FindingSeverity.HIGH, FindingCategory.SECURITY, "Title", "Explanation", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReviewFinding.create(review, "fingerprint", "src/Main.java", null, 2,
                FindingSeverity.HIGH, FindingCategory.SECURITY, "Title", "Explanation", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReviewFinding.create(review, "fingerprint", "src/Main.java", 4, 3,
                FindingSeverity.HIGH, FindingCategory.SECURITY, "Title", "Explanation", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReviewFinding.create(review, "fingerprint", "src/Main.java", null, null,
                FindingSeverity.HIGH, FindingCategory.SECURITY, "Title", " ", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private PullRequest pullRequest() {
        Repository repository = Repository.create(123L, "acme", "repo", null, "main",
                "https://github.com/acme/repo", RepositoryVisibility.PUBLIC, false);
        return PullRequest.create(repository, 456L, 1, PullRequestState.OPEN, false, "Change", null, "author",
                "main", "feature", "abc123", java.time.Instant.now(), java.time.Instant.now(), null, null);
    }
}
