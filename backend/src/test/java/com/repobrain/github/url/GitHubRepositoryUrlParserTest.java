package com.repobrain.github.url;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubRepositoryUrlParserTest {

    private final GitHubRepositoryUrlParser parser = new GitHubRepositoryUrlParser();

    @Test
    void parsesCanonicalHttpsRepositoryUrl() {
        ParsedGitHubRepository repository = parser.parse("https://github.com/acme/Widget.git/");

        assertThat(repository.owner()).isEqualTo("acme");
        assertThat(repository.name()).isEqualTo("Widget");
        assertThat(repository.canonicalUrl()).isEqualTo("https://github.com/acme/Widget");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "http://github.com/acme/widget",
            "https://github.com.attacker.example/acme/widget",
            "https://attacker@github.com/acme/widget",
            "https://github.com:8443/acme/widget",
            "https://github.com/acme/widget/pulls",
            "https://github.com/acme/widget?redirect=attacker",
            "https://github.com/acme/widget#readme",
            "https://github.com/acme/%2e%2e",
            "https://github.com/acme\\widget",
            "https://github.com/-invalid/widget",
            "https://github.com/acme/../widget"
    })
    void rejectsUrlsOutsideTheGitHubRepositoryShape(String url) {
        assertThatThrownBy(() -> parser.parse(url))
                .isInstanceOf(InvalidGitHubRepositoryUrlException.class);
    }
}
