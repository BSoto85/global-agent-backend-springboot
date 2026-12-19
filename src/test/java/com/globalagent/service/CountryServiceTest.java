package com.globalagent.service;

import com.globalagent.model.dto.CountryDto;
import com.globalagent.model.entity.Country;
import com.globalagent.repository.CountryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CountryServiceTest {

    @Mock
    private CountryRepository countryRepository;

    @InjectMocks
    private CountryService countryService;

    @Test
    void getAllCountriesMapsDtos() {
        Country country = Country.builder()
                .id(1L)
                .countryCode("ca")
                .name("Canada")
                .languageCode("en")
                .flag("flag.gif")
                .silhouette("sil.png")
                .build();
        when(countryRepository.findAll()).thenReturn(List.of(country));

        List<CountryDto> dtos = countryService.getAllCountries();

        assertThat(dtos).hasSize(1);
        assertThat(dtos.get(0).getName()).isEqualTo("Canada");
        assertThat(dtos.get(0).getCountryCode()).isEqualTo("ca");
    }
}