package com.globalagent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorldNewsServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private TranslationService translationService;

    @Mock
    private CaseFileService caseFileService;

    private WorldNewsService service;

    @BeforeEach
    void setUp() {
        service = new WorldNewsService();
        ReflectionTestUtils.setField(service, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(service, "baseUrl", "https://news.test/top-news");
        ReflectionTestUtils.setField(service, "apiKey", "news-key");
    }

    private Map<String, Object> article(int id, int textLength) {
        return Map.of(
                "id", id,
                "text", "x".repeat(textLength),
                "title", "title-" + id,
                "publish_date", "2026-12-19",
                "image", "img-" + id);
    }

    private Map<String, Object> responseWithArticles(List<Map<String, Object>> articles) {
        return Map.of("top_news", List.of(Map.of("news", articles)));
    }

    private void stubExchange(ResponseEntity<Map> response) {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(response);
    }

    private WorldNewsService.CountryRecord canada() {
        return new WorldNewsService.CountryRecord(1L, "ca", "en", "Canada");
    }

    @Test
    void selectsFirstMiddleLastUsableArticlesForEnglish() {
        List<Map<String, Object>> articles = List.of(
                article(1, 500), article(2, 10), article(3, 500),
                article(4, 500), article(5, 10), article(6, 500));
        stubExchange(new ResponseEntity<>(responseWithArticles(articles), HttpStatus.OK));

        List<WorldNewsService.ArticleResult> results =
                service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService);

        assertThat(results).hasSize(3);
        ArgumentCaptor<Integer> ids = ArgumentCaptor.forClass(Integer.class);
        verify(caseFileService, org.mockito.Mockito.times(3))
                .saveCaseFile(eq(1L), ids.capture(), anyString(), anyString(), anyString(), anyString());
        assertThat(ids.getAllValues()).containsExactly(1, 4, 6);
        verify(translationService, never()).translate(anyString(), anyString());
    }

    @Test
    void deduplicatesSelectionWhenOnlyTwoUsableArticles() {
        List<Map<String, Object>> articles = List.of(
                article(1, 10), article(2, 500), article(3, 500));
        stubExchange(new ResponseEntity<>(responseWithArticles(articles), HttpStatus.OK));

        List<WorldNewsService.ArticleResult> results =
                service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService);

        assertThat(results).hasSize(2);
        ArgumentCaptor<Integer> ids = ArgumentCaptor.forClass(Integer.class);
        verify(caseFileService, org.mockito.Mockito.times(2))
                .saveCaseFile(eq(1L), ids.capture(), anyString(), anyString(), anyString(), anyString());
        assertThat(ids.getAllValues()).containsExactly(2, 3);
    }

    @Test
    void translatesContentAndTitleForNonEnglishCountries() {
        List<Map<String, Object>> articles = List.of(article(1, 500), article(2, 500), article(3, 500));
        stubExchange(new ResponseEntity<>(responseWithArticles(articles), HttpStatus.OK));
        when(translationService.translate(anyString(), eq("en"))).thenReturn("translated");

        WorldNewsService.CountryRecord mexico = new WorldNewsService.CountryRecord(2L, "mx", "es", "Mexico");
        List<WorldNewsService.ArticleResult> results =
                service.fetchAndStoreArticles(List.of(mexico), translationService, caseFileService);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).content()).isEqualTo("translated");
        verify(caseFileService).saveCaseFile(2L, 1, "translated", "translated", "2026-12-19", "img-1");
    }

    @Test
    void skipsCountryWhenBodyNull() {
        stubExchange(new ResponseEntity<>(null, HttpStatus.OK));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
        verify(caseFileService, never()).saveCaseFile(any(), any(), any(), any(), any(), any());
    }

    @Test
    void skipsCountryWithoutTopNewsKey() {
        stubExchange(new ResponseEntity<>(Map.of("something_else", 1), HttpStatus.OK));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
    }

    @Test
    void skipsCountryWithEmptyTopNews() {
        stubExchange(new ResponseEntity<>(Map.of("top_news", List.of()), HttpStatus.OK));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
    }

    @Test
    void skipsCountryWithEmptyNewsList() {
        stubExchange(new ResponseEntity<>(responseWithArticles(List.of()), HttpStatus.OK));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
    }

    @Test
    void skipsCountryWhenNoArticleHasUsableText() {
        List<Map<String, Object>> articles = List.of(article(1, 5), article(2, 50));
        stubExchange(new ResponseEntity<>(responseWithArticles(articles), HttpStatus.OK));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
        verify(caseFileService, never()).saveCaseFile(any(), any(), any(), any(), any(), any());
    }

    @Test
    void swallowsHttpFailureAndContinues() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RestClientException("news api down"));

        assertThat(service.fetchAndStoreArticles(List.of(canada()), translationService, caseFileService)).isEmpty();
    }

    @Test
    void continuesWithRemainingCountriesAfterFailure() {
        WorldNewsService.CountryRecord germany = new WorldNewsService.CountryRecord(3L, "de", "de", "Germany");
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RestClientException("first country fails"))
                .thenReturn(new ResponseEntity<>(
                        responseWithArticles(List.of(article(9, 500), article(10, 500), article(11, 500))),
                        HttpStatus.OK));

        List<WorldNewsService.ArticleResult> results =
                service.fetchAndStoreArticles(List.of(canada(), germany), translationService, caseFileService);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).articleId()).isEqualTo(9);
    }

    @Test
    void skipsCountriesWithNullStructuresOrTextlessArticles() {
        // Country 1: top_news present but null
        Map<String, Object> nullTopNews = new java.util.HashMap<>();
        nullTopNews.put("top_news", null);
        // Country 2: top_news[0] present but news null
        Map<String, Object> nullNewsHolder = new java.util.HashMap<>();
        nullNewsHolder.put("news", null);
        Map<String, Object> nullNewsBody = Map.of("top_news", List.of(nullNewsHolder));
        // Country 3: article without any text field
        Map<String, Object> textless = new java.util.HashMap<>();
        textless.put("id", 1);
        textless.put("title", "no text");
        Map<String, Object> textlessBody = Map.of("top_news", List.of(Map.of("news", List.of(textless))));

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(new ResponseEntity<>(nullTopNews, HttpStatus.OK))
                .thenReturn(new ResponseEntity<>(nullNewsBody, HttpStatus.OK))
                .thenReturn(new ResponseEntity<>(textlessBody, HttpStatus.OK));

        List<WorldNewsService.CountryRecord> countries = List.of(
                canada(),
                new WorldNewsService.CountryRecord(2L, "mx", "es", "Mexico"),
                new WorldNewsService.CountryRecord(3L, "de", "de", "Germany"));

        assertThat(service.fetchAndStoreArticles(countries, translationService, caseFileService)).isEmpty();
        verify(caseFileService, never()).saveCaseFile(any(), any(), any(), any(), any(), any());
    }

    @Test
    void articleResultRecordCarriesValues() {
        WorldNewsService.ArticleResult result = new WorldNewsService.ArticleResult(42, "content", "title");

        assertThat(result.articleId()).isEqualTo(42);
        assertThat(result.content()).isEqualTo("content");
        assertThat(result.title()).isEqualTo("title");
    }

    @Test
    void countryRecordCarriesValues() {
        WorldNewsService.CountryRecord record = canada();

        assertThat(record.id()).isEqualTo(1L);
        assertThat(record.countryCode()).isEqualTo("ca");
        assertThat(record.languageCode()).isEqualTo("en");
        assertThat(record.name()).isEqualTo("Canada");
    }
}