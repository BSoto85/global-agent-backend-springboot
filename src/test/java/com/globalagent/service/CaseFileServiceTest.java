package com.globalagent.service;

import com.globalagent.exception.ResourceNotFoundException;
import com.globalagent.model.dto.CaseFileDto;
import com.globalagent.model.entity.CaseFile;
import com.globalagent.model.entity.Country;
import com.globalagent.repository.CaseFileRepository;
import com.globalagent.repository.CountryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseFileServiceTest {

    @Mock
    private CaseFileRepository caseFileRepository;

    @Mock
    private CountryRepository countryRepository;

    @InjectMocks
    private CaseFileService caseFileService;

    @Test
    void getCaseFilesByCountryMapsDtos() {
        CaseFile caseFile = CaseFile.builder().id(1L).articleId(10).build();
        when(caseFileRepository.findByCountryId(5L)).thenReturn(List.of(caseFile));

        List<CaseFileDto> dtos = caseFileService.getCaseFilesByCountry(5L);

        assertThat(dtos).hasSize(1);
        assertThat(dtos.get(0).getArticleId()).isEqualTo(10);
    }

    @Test
    void getCaseFilesByCountrySortsNewestFirstWithNullsLast() {
        CaseFile oldest = CaseFile.builder().id(1L).articleId(1).publishDate("2024-01-01").build();
        CaseFile undated = CaseFile.builder().id(2L).articleId(2).build();
        CaseFile sameDayFirstInserted = CaseFile.builder().id(3L).articleId(3).publishDate("2026-12-19").build();
        CaseFile sameDayLastInserted = CaseFile.builder().id(4L).articleId(4).publishDate("2026-12-19").build();
        when(caseFileRepository.findByCountryId(5L))
                .thenReturn(List.of(oldest, undated, sameDayFirstInserted, sameDayLastInserted));

        List<CaseFileDto> dtos = caseFileService.getCaseFilesByCountry(5L);

        // Same publish date: newest-inserted row first; undated rows last.
        assertThat(dtos).extracting(CaseFileDto::getId)
                .containsExactly(4L, 3L, 1L, 2L);
    }

    @Test
    void getCaseFileByIdReturnsDto() {
        CaseFile caseFile = CaseFile.builder().id(2L).articleId(11).build();
        when(caseFileRepository.findById(2L)).thenReturn(Optional.of(caseFile));

        CaseFileDto dto = caseFileService.getCaseFileById(2L);

        assertThat(dto.getId()).isEqualTo(2L);
    }

    @Test
    void getCaseFileByIdThrowsWhenMissing() {
        when(caseFileRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> caseFileService.getCaseFileById(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void saveCaseFileThrowsWhenCountryMissing() {
        when(countryRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> caseFileService.saveCaseFile(9L, 1, "c", "t", "d", "p"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("9");
    }

    @Test
    void saveCaseFileReturnsExistingWhenArticleAlreadyStored() {
        Country country = Country.builder().id(1L).build();
        CaseFile existing = CaseFile.builder().id(3L).articleId(20).build();
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(caseFileRepository.findByArticleId(20)).thenReturn(Optional.of(existing));

        CaseFile result = caseFileService.saveCaseFile(1L, 20, "c", "t", "d", "p");

        assertThat(result).isSameAs(existing);
        verify(caseFileRepository, never()).save(any(CaseFile.class));
    }

    @Test
    void saveCaseFileCreatesNewWhenArticleUnknown() {
        Country country = Country.builder().id(1L).build();
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(caseFileRepository.findByArticleId(21)).thenReturn(Optional.empty());
        when(caseFileRepository.save(any(CaseFile.class))).thenAnswer(inv -> inv.getArgument(0));

        CaseFile result = caseFileService.saveCaseFile(1L, 21, "content", "title", "2024-01-01", "pic.jpg");

        ArgumentCaptor<CaseFile> captor = ArgumentCaptor.forClass(CaseFile.class);
        verify(caseFileRepository).save(captor.capture());
        assertThat(captor.getValue().getArticleId()).isEqualTo(21);
        assertThat(captor.getValue().getCountry()).isSameAs(country);
        assertThat(result).isSameAs(captor.getValue());
    }

    @Test
    void getAllCaseFilesRawReturnsRepositoryList() {
        List<CaseFile> all = List.of(CaseFile.builder().id(1L).build());
        when(caseFileRepository.findAll()).thenReturn(all);

        assertThat(caseFileService.getAllCaseFilesRaw()).isSameAs(all);
    }
}