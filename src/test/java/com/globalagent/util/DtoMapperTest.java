package com.globalagent.util;

import com.globalagent.model.dto.CaseFileDto;
import com.globalagent.model.dto.CountryDto;
import com.globalagent.model.dto.LeaderboardEntry;
import com.globalagent.model.dto.QuestionDto;
import com.globalagent.model.dto.StatsDto;
import com.globalagent.model.dto.UserDto;
import com.globalagent.model.entity.CaseFile;
import com.globalagent.model.entity.Country;
import com.globalagent.model.entity.QuestionOlder;
import com.globalagent.model.entity.QuestionYounger;
import com.globalagent.model.entity.Stats;
import com.globalagent.model.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

class DtoMapperTest {

    @Test
    void constructorIsInstantiable() {
        assertThat(new DtoMapper()).isNotNull();
    }

    @Test
    void mapsUserWithAllFields() {
        OffsetDateTime createdAt = OffsetDateTime.parse("2024-01-02T03:04:05Z");
        User user = User.builder()
                .id(1L)
                .uid("uid-1")
                .email("a@b.com")
                .firstName("Ada")
                .lastName("Lovelace")
                .dob(LocalDate.of(1815, 12, 10))
                .photo("photo.png")
                .createdAt(createdAt)
                .build();

        UserDto dto = DtoMapper.toUserDto(user);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getUid()).isEqualTo("uid-1");
        assertThat(dto.getEmail()).isEqualTo("a@b.com");
        assertThat(dto.getFirstName()).isEqualTo("Ada");
        assertThat(dto.getLastName()).isEqualTo("Lovelace");
        assertThat(dto.getDob()).isEqualTo("1815-12-10");
        assertThat(dto.getPhoto()).isEqualTo("photo.png");
        assertThat(dto.getCreatedAt()).isEqualTo(createdAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
    }

    @Test
    void mapsUserWithNullDobAndCreatedAt() {
        User user = User.builder().id(2L).uid("uid-2").email("c@d.com").build();

        UserDto dto = DtoMapper.toUserDto(user);

        assertThat(dto.getDob()).isNull();
        assertThat(dto.getCreatedAt()).isNull();
    }

    @Test
    void mapsStatsWithUser() {
        User user = User.builder().id(7L).build();
        Stats stats = Stats.builder()
                .id(3L)
                .xp(120)
                .gamesPlayed(4)
                .questionsCorrect(9)
                .questionsWrong(1)
                .user(user)
                .build();

        StatsDto dto = DtoMapper.toStatsDto(stats);

        assertThat(dto.getId()).isEqualTo(3L);
        assertThat(dto.getXp()).isEqualTo(120);
        assertThat(dto.getGamesPlayed()).isEqualTo(4);
        assertThat(dto.getQuestionsCorrect()).isEqualTo(9);
        assertThat(dto.getQuestionsWrong()).isEqualTo(1);
        assertThat(dto.getUserId()).isEqualTo(7L);
    }

    @Test
    void mapsStatsWithoutUser() {
        Stats stats = Stats.builder().id(4L).xp(0).build();

        StatsDto dto = DtoMapper.toStatsDto(stats);

        assertThat(dto.getUserId()).isNull();
    }

    @Test
    void mapsCountry() {
        Country country = Country.builder()
                .id(5L)
                .flag("flag.gif")
                .countryCode("ca")
                .name("Canada")
                .languageCode("en")
                .silhouette("sil.png")
                .build();

        CountryDto dto = DtoMapper.toCountryDto(country);

        assertThat(dto.getId()).isEqualTo(5L);
        assertThat(dto.getFlag()).isEqualTo("flag.gif");
        assertThat(dto.getCountryCode()).isEqualTo("ca");
        assertThat(dto.getName()).isEqualTo("Canada");
        assertThat(dto.getLanguageCode()).isEqualTo("en");
        assertThat(dto.getSilhouette()).isEqualTo("sil.png");
    }

    @Test
    void mapsCaseFileWithCountry() {
        Country country = Country.builder().id(6L).build();
        CaseFile caseFile = CaseFile.builder()
                .id(8L)
                .articleId(100)
                .articleContent("content")
                .articleTitle("title")
                .publishDate("2024-05-05")
                .summaryYoung("young")
                .summaryOld("old")
                .country(country)
                .photoUrl("pic.jpg")
                .build();

        CaseFileDto dto = DtoMapper.toCaseFileDto(caseFile);

        assertThat(dto.getId()).isEqualTo(8L);
        assertThat(dto.getArticleId()).isEqualTo(100);
        assertThat(dto.getArticleContent()).isEqualTo("content");
        assertThat(dto.getArticleTitle()).isEqualTo("title");
        assertThat(dto.getPublishDate()).isEqualTo("2024-05-05");
        assertThat(dto.getSummaryYoung()).isEqualTo("young");
        assertThat(dto.getSummaryOld()).isEqualTo("old");
        assertThat(dto.getCountryId()).isEqualTo(6L);
        assertThat(dto.getPhotoUrl()).isEqualTo("pic.jpg");
    }

    @Test
    void mapsCaseFileWithoutCountry() {
        CaseFile caseFile = CaseFile.builder().id(9L).articleId(101).build();

        CaseFileDto dto = DtoMapper.toCaseFileDto(caseFile);

        assertThat(dto.getCountryId()).isNull();
    }

    @Test
    void mapsYoungerQuestion() {
        QuestionYounger question = QuestionYounger.builder()
                .id(11L)
                .question("q?")
                .correctAnswer("yes")
                .incorrectAnswer1("no")
                .incorrectAnswer2("maybe")
                .incorrectAnswer3("soon")
                .build();

        QuestionDto dto = DtoMapper.toQuestionYoungerDto(question);

        assertThat(dto.getId()).isEqualTo(11L);
        assertThat(dto.getQuestion()).isEqualTo("q?");
        assertThat(dto.getCorrectAnswer()).isEqualTo("yes");
        assertThat(dto.getIncorrectAnswer1()).isEqualTo("no");
        assertThat(dto.getIncorrectAnswer2()).isEqualTo("maybe");
        assertThat(dto.getIncorrectAnswer3()).isEqualTo("soon");
    }

    @Test
    void mapsOlderQuestion() {
        QuestionOlder question = QuestionOlder.builder()
                .id(12L)
                .question("older q?")
                .correctAnswer("a")
                .incorrectAnswer1("b")
                .incorrectAnswer2("c")
                .incorrectAnswer3("d")
                .build();

        QuestionDto dto = DtoMapper.toQuestionOlderDto(question);

        assertThat(dto.getId()).isEqualTo(12L);
        assertThat(dto.getQuestion()).isEqualTo("older q?");
        assertThat(dto.getCorrectAnswer()).isEqualTo("a");
        assertThat(dto.getIncorrectAnswer1()).isEqualTo("b");
        assertThat(dto.getIncorrectAnswer2()).isEqualTo("c");
        assertThat(dto.getIncorrectAnswer3()).isEqualTo("d");
    }

    @Test
    void mapsLeaderboardEntry() {
        User user = User.builder()
                .id(13L)
                .firstName("Grace")
                .lastName("Hopper")
                .photo("g.png")
                .build();
        Stats stats = Stats.builder().id(14L).xp(999).user(user).build();

        LeaderboardEntry entry = DtoMapper.toLeaderboardEntry(stats);

        assertThat(entry.getUserId()).isEqualTo(13L);
        assertThat(entry.getFirstName()).isEqualTo("Grace");
        assertThat(entry.getLastName()).isEqualTo("Hopper");
        assertThat(entry.getPhoto()).isEqualTo("g.png");
        assertThat(entry.getXp()).isEqualTo(999);
    }
}