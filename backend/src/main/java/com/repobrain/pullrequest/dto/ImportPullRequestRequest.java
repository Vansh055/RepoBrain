package com.repobrain.pullrequest.dto;

import jakarta.validation.constraints.Min;

public record ImportPullRequestRequest(
        @Min(value = 1, message = "Pull request number must be positive") int number) {
}
