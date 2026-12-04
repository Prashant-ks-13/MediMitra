package com.medimitra.providerdirectory.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.PageResponse;
import com.medimitra.providerdirectory.application.port.DoctorCard;
import com.medimitra.providerdirectory.application.port.DoctorSearchQuery;
import com.medimitra.providerdirectory.application.port.LabCard;
import com.medimitra.providerdirectory.application.port.LabSearchQuery;
import com.medimitra.providerdirectory.application.port.SearchIndexPort;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProviderSearchServiceTest {

    @Test
    void searchDoctorsDelegatesToTheIndexPort() {
        SearchIndexPort index = mock(SearchIndexPort.class);
        DoctorCard card = new DoctorCard(UUID.randomUUID(), Set.of("CARDIOLOGY"), Set.of("en"));
        DoctorSearchQuery query = new DoctorSearchQuery("CARDIOLOGY", null, 0, 20);
        when(index.searchDoctors(query)).thenReturn(PageResponse.of(List.of(card), 0, 20, 1));
        ProviderSearchService service = new ProviderSearchService(index);

        PageResponse<DoctorCard> result = service.searchDoctors(query);

        assertEquals(List.of(card), result.content());
    }

    @Test
    void searchLabsDelegatesToTheIndexPort() {
        SearchIndexPort index = mock(SearchIndexPort.class);
        LabCard card = new LabCard(UUID.randomUUID(), "Metropolis Labs", "Mumbai", true);
        LabSearchQuery query = new LabSearchQuery("Mumbai", 0, 20);
        when(index.searchLabs(query)).thenReturn(PageResponse.of(List.of(card), 0, 20, 1));
        ProviderSearchService service = new ProviderSearchService(index);

        PageResponse<LabCard> result = service.searchLabs(query);

        assertEquals(List.of(card), result.content());
    }
}
