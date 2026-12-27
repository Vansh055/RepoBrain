package com.repobrain.pullrequest.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PullRequestPageResponse(
        List<PullRequestResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public PullRequestPageResponse {
        content = List.copyOf(content);
    }

    public static PullRequestPageResponse from(Page<PullRequestResponse> results) {
        return new PullRequestPageResponse(results.getContent(), results.getNumber(), results.getSize(),
                results.getTotalElements(), results.getTotalPages());
    }
}
