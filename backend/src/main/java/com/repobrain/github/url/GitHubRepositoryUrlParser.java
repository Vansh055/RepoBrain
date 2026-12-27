package com.repobrain.github.url;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

@Component
public class GitHubRepositoryUrlParser {

    private static final String OWNER_PATTERN = "(?i)[a-z0-9](?:[a-z0-9]|-(?=[a-z0-9])){0,38}";
    private static final String REPOSITORY_PATTERN = "(?i)[a-z0-9_.-]{1,100}";

    public ParsedGitHubRepository parse(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidGitHubRepositoryUrlException();
        }

        URI uri;
        try {
            uri = new URI(value.trim());
        } catch (URISyntaxException exception) {
            throw new InvalidGitHubRepositoryUrlException();
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || !"github.com".equalsIgnoreCase(uri.getHost())
                || uri.getUserInfo() != null
                || uri.getPort() != -1
                || uri.getQuery() != null
                || uri.getFragment() != null) {
            throw new InvalidGitHubRepositoryUrlException();
        }

        String path = uri.getRawPath();
        if (path == null || path.contains("%") || path.contains("\\")) {
            throw new InvalidGitHubRepositoryUrlException();
        }
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        String[] segments = path.startsWith("/") ? path.substring(1).split("/", -1) : new String[0];
        if (segments.length != 2) {
            throw new InvalidGitHubRepositoryUrlException();
        }

        String owner = segments[0];
        String repositoryName = segments[1];
        if (repositoryName.toLowerCase(Locale.ROOT).endsWith(".git")) {
            repositoryName = repositoryName.substring(0, repositoryName.length() - 4);
        }
        if (!owner.matches(OWNER_PATTERN)
                || !repositoryName.matches(REPOSITORY_PATTERN)
                || repositoryName.equals(".")
                || repositoryName.equals("..")) {
            throw new InvalidGitHubRepositoryUrlException();
        }

        return new ParsedGitHubRepository(owner, repositoryName,
                "https://github.com/" + owner + "/" + repositoryName);
    }
}
