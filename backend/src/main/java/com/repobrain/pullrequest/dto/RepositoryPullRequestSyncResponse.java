package com.repobrain.pullrequest.dto;

import java.util.UUID;

public record RepositoryPullRequestSyncResponse(UUID repositoryId, int syncedCount, boolean limitReached) {
}
