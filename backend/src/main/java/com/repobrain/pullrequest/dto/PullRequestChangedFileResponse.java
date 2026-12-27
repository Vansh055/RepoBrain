package com.repobrain.pullrequest.dto;

import java.util.UUID;

public record PullRequestChangedFileResponse(
        UUID id,
        String filename,
        String previousFilename,
        String status,
        int additions,
        int deletions,
        int changes,
        String blobSha,
        String patch,
        boolean patchTruncated) {
}
